"""Validate QuietBox's packaged visual assets and documentation exports."""
from collections import defaultdict
import json
from pathlib import Path
import re
import struct
import sys
from xml.etree import ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "app/src/main"
RES = SOURCE / "res"
DESIGN = ROOT / "Docs/DesignSystem"
ANDROID = "{http://schemas.android.com/apk/res/android}"
SVG = "{http://www.w3.org/2000/svg}"
NAME = r"[a-z][a-z0-9_]*"
RESOURCE = re.compile(rf"@(?P<kind>drawable|mipmap|raw|font)/(?P<name>{NAME})\b")
KOTLIN_RESOURCE = re.compile(rf"\bR\.(?P<kind>drawable|mipmap|raw|font)\.(?P<name>{NAME})\b")
WELCOME = ("conversations", "cleanup", "contacts")
ILLUSTRATIONS = {
    "conversations": "ic_welcome_conversations",
    "smart-cleanup": "ic_welcome_cleanup",
    "contacts": "ic_welcome_contacts",
    **{slug: "ill_" + slug.replace("-", "_") for slug in (
        "focus-shield", "empty-inbox", "empty-search", "cleanup-success", "sms-permission",
        "contacts-permission", "notification-permission",
    )},
}
FEATURES = {
    "conversations", "contacts", "focus", "insights", "cleanup", "smart_filters", "spam",
    "blocklist", "categories", "banking", "operator", "shopping", "promotions",
    "category_badge", "archive", "review",
}
PNG_SIGNATURE = b"\x89PNG\r\n\x1a\n"


def android(node, attribute):
    return node.get(ANDROID + attribute)


def rel(path):
    return path.relative_to(ROOT).as_posix()


def png_size(path):
    with path.open("rb") as image:
        header = image.read(24)
    if len(header) != 24 or header[:8] != PNG_SIGNATURE or header[12:16] != b"IHDR":
        raise ValueError("invalid PNG header")
    return struct.unpack(">II", header[16:24])


def read_xml(path, failures):
    try:
        return ET.parse(path).getroot()
    except (OSError, ET.ParseError) as error:
        failures.append(f"{rel(path)}: {error}")
        return None


def index_android_assets(failures):
    resources = defaultdict(set)
    parsed = {}
    for path in sorted(RES.glob("*/*")):
        if not path.is_file():
            continue
        kind = path.parent.name.split("-")[0]
        if kind in {"drawable", "mipmap", "raw", "font"}:
            if not re.fullmatch(NAME, path.stem):
                failures.append(f"{rel(path)}: invalid Android resource name")
            resources[kind].add(path.stem)
        if path.suffix == ".xml":
            node = read_xml(path, failures)
            if node is None:
                continue
            parsed[path] = node
            if kind == "values":
                for item in node:
                    if item.tag == "item" and item.get("type") in {"drawable", "mipmap", "raw", "font"}:
                        if item.get("name"):
                            resources[item.get("type")].add(item.get("name"))
            if node.tag == "vector":
                for property in ("width", "height", "viewportWidth", "viewportHeight"):
                    value = android(node, property) or ""
                    if not re.fullmatch(r"(?:[0-9]+(?:\.[0-9]+)?|\.[0-9]+)(?:dp)?", value) or float(value.removesuffix("dp")) <= 0:
                        failures.append(f"{rel(path)}: missing or invalid vector {property}")
    paths = list(parsed) + [SOURCE / "AndroidManifest.xml"] + list(SOURCE.rglob("*.kt"))
    for path in paths:
        pattern = KOTLIN_RESOURCE if path.suffix == ".kt" else RESOURCE
        for resource in pattern.finditer(path.read_text(encoding="utf-8")):
            kind, name = resource.group("kind", "name")
            if name not in resources[kind]:
                failures.append(f"{rel(path)}: unresolved {kind}/{name}")
    return resources, parsed


def check_launcher(resources, parsed, failures):
    base_resources = ("ic_launcher", "ic_launcher_round")
    for name in base_resources:
        if name not in resources["mipmap"]:
            failures.append(f"Missing manifest mipmap {name}")
        fallback = any(
            path.stem == name and path.parent.name == "mipmap-anydpi"
            for path in parsed
        )
        if not fallback:
            fallback = any(
                path.parent.name == "values" and any(
                    item.get("name") == name and item.get("type") == "mipmap" for item in root
                )
                for path, root in parsed.items()
            )
        if not fallback:
            failures.append(f"Missing pre-adaptive launcher fallback {name}")
    layers_by_qualifier = defaultdict(dict)
    for path, node in parsed.items():
        if path.stem in base_resources and node.tag == "adaptive-icon":
            layers = {item.tag: android(item, "drawable") for item in node}
            layers_by_qualifier[path.parent.name][path.stem] = layers
            if not layers.get("foreground") or not layers.get("background"):
                failures.append(f"{rel(path)}: adaptive icon needs foreground and background")
            for layer in ("foreground", "background", "monochrome"):
                if layer == "monochrome" and layer not in layers:
                    continue
                source = layers.get(layer) or ""
                if source.startswith("@drawable/"):
                    name = source.removeprefix("@drawable/")
                    vectors = [item for resource, item in parsed.items() if resource.parent.name == "drawable" and resource.stem == name and item.tag == "vector"]
                    for vector in vectors:
                        for axis in ("width", "height"):
                            if android(vector, axis) != "108dp":
                                failures.append(f"{rel(path)}: {layer} vector must be 108dp on both axes")
                                break
    v26 = layers_by_qualifier.get("mipmap-anydpi-v26", {})
    if set(v26) != set(base_resources):
        failures.append("API 26 needs both default and round adaptive launcher resources")
    any_monochrome = False
    for qualifier, versions in layers_by_qualifier.items():
        if set(versions) != set(base_resources):
            failures.append(f"{qualifier}: default and round should share qualifier coverage")
            continue
        normal, round_icon = (versions[name] for name in base_resources)
        if normal != round_icon:
            failures.append(f"{qualifier}: default and round adaptive icon layer references differ")
        any_monochrome |= bool(normal.get("monochrome"))
    if not any_monochrome:
        failures.append("No monochrome adaptive launcher layer found")

    notification = parsed.get(RES / "drawable/ic_stat_quietbox.xml")
    if notification is None or notification.tag != "vector":
        failures.append("Notification status icon must be an Android vector")
    else:
        values = [value.lower() for node in notification.iter() for attr in ("fillColor", "strokeColor", "tint") if (value := android(node, attr))]
        white = {"#fff", "#ffff", "#ffffff", "#ffffffff", "@android:color/white"}
        transparent = {"#0000", "#00000000", "@android:color/transparent"}
        if not any(value in white for value in values) or any(value not in white | transparent for value in values):
            failures.append("Notification status icon must use white and transparent paint only")
        if any(str(node.tag).endswith("gradient") for node in notification.iter()):
            failures.append("Notification status icon must have no gradient")
    notification_helper = (SOURCE / "java/com/example/util/LocalNotificationHelper.kt").read_text(encoding="utf-8")
    calls = re.findall(r"\.setSmallIcon\(([^)]+)\)", notification_helper)
    if not calls or any(call.strip() != "R.drawable.ic_stat_quietbox" for call in calls):
        failures.append("Notification small-icon call sites must use the shared QuietBox resource")

    native_splash = [node for path, node in parsed.items() if path.name == "themes.xml" and "v31" in path.parent.name]
    if not any(item.get("name") == "android:windowSplashScreenAnimatedIcon" and (item.text or "").strip() for root in native_splash for item in root.iter("item")):
        failures.append("API 31 native splash needs an animated-icon resource reference")


def check_welcome(failures):
    for feature in WELCOME:
        path = RES / "raw" / f"welcome_{feature}.json"
        try:
            motion = json.loads(path.read_text(encoding="utf-8"))
            if not motion.get("layers") or motion["fr"] <= 0 or motion["op"] <= motion["ip"]:
                raise ValueError("empty layer list or invalid timing")
            if not (0 < motion["w"] <= 1080 and 0 < motion["h"] <= 1080):
                raise ValueError("invalid animation dimensions")
            if any(asset.get("p") or asset.get("u") for asset in motion.get("assets", [])):
                raise ValueError("animation must not require image files or network access")
        except (OSError, TypeError, KeyError, ValueError) as error:
            failures.append(f"{rel(path)}: {error}")


def check_vector_families(parsed, failures):
    families = (
        (DESIGN / "Icons/Features", {slug: f"qb_feature_{slug}" for slug in FEATURES}),
        (DESIGN / "Illustrations/SVG", ILLUSTRATIONS),
    )
    for directory, names in families:
        masters = {path.stem for path in directory.glob("*.svg")}
        if masters != set(names):
            failures.append(f"{rel(directory)}: SVG family mismatch (missing {sorted(set(names) - masters)}, extra {sorted(masters - set(names))})")
        for stem in names.values():
            path = RES / "drawable" / f"{stem}.xml"
            vector = parsed.get(path)
            if vector is None or vector.tag != "vector" or not list(vector.iter("path")):
                failures.append(f"{rel(path)}: missing usable Android vector")


def check_design_exports(failures):
    for path in sorted(DESIGN.rglob("*.svg")):
        svg = read_xml(path, failures)
        if svg is None:
            continue
        if svg.tag != SVG + "svg":
            failures.append(f"{rel(path)}: expected root SVG element in the SVG namespace")
        if not svg.get("viewBox"):
            failures.append(f"{rel(path)}: expected viewBox")
        ids = {node.get("id") for node in svg.iter() if node.get("id")}
        for node in svg.iter():
            for attribute, value in node.attrib.items():
                if attribute.split("}")[-1] == "href" and not value.startswith("#"):
                    failures.append(f"{rel(path)}: SVG must be self-contained")
                elif attribute.split("}")[-1] == "href" and value[1:] not in ids:
                    failures.append(f"{rel(path)}: unresolved SVG reference {value}")
                for target in re.findall(r"url\(#([^)]*)\)", value):
                    if target not in ids:
                        failures.append(f"{rel(path)}: unresolved SVG paint reference {target}")
    for name in ("Brand-Identity-Board", "Feature-Icons-Grid", "Illustrations-Grid", "Operational-Icons-Grid", "Light-Theme-Preview", "Dark-Theme-Preview"):
        path = DESIGN / "Previews" / f"{name}.png"
        try:
            if min(png_size(path)) < 400:
                failures.append(f"{rel(path)}: preview is too small to review")
        except (OSError, ValueError) as error:
            failures.append(f"{rel(path)}: {error}")
    social = sorted((DESIGN / "Brand" / "Social").glob("*.png"))
    if not social:
        failures.append("Missing GitHub social preview PNG")
    for path in social:
        try:
            if png_size(path) != (1280, 640) or path.stat().st_size >= 1_000_000:
                failures.append(f"{rel(path)}: social preview must be 1280×640 and under 1 MB")
        except (OSError, ValueError) as error:
            failures.append(f"{rel(path)}: {error}")
    favicon = DESIGN / "Brand" / "Favicon"
    try:
        sizes = {png_size(path) for path in favicon.glob("*.png")}
        if not {(16, 16), (32, 32), (48, 48)} <= sizes or not list(favicon.glob("*.ico")) or not list(favicon.glob("*.svg")):
            failures.append("Favicon pack needs ICO, SVG and 16, 32, and 48px PNGs")
    except (OSError, ValueError) as error:
        failures.append(f"Invalid favicon pack: {error}")


def main():
    failures = []
    resources, parsed = index_android_assets(failures)
    check_launcher(resources, parsed, failures)
    check_welcome(failures)
    check_vector_families(parsed, failures)
    check_design_exports(failures)
    if failures:
        print("\n".join(dict.fromkeys(failures)), file=sys.stderr)
        return 1
    print("QuietBox visual asset validation passed.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
