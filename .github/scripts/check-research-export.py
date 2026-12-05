"""Reject known research-only Inbox export code, resources and APK strings."""

import argparse
import re
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[2]
MARKERS = (
    "ConversationExport",
    "exportSelectedConversations",
    "onExportSelected",
    "qb_preview_export",
    "QUIETBOX_PREVIEW",
    "QuietBox-selected-chats",
    "quietbox-export-",
    "Export selected chats",
    "خروجی گفتگوهای انتخاب‌شده",
)


def find_markers(label, data):
    return [
        f"{label}: {marker}"
        for marker in MARKERS
        if marker.encode("utf-8") in data or marker.encode("utf-16le") in data
    ]


def scan_source():
    app = ROOT / "app"
    sources = sorted(
        path for path in (app / "src").rglob("*")
        if path.is_file() and path.suffix in {".java", ".kt", ".xml", ".json"}
    )
    failures = []
    for path in [app / "build.gradle.kts", *sources]:
        failures.extend(find_markers(path.relative_to(ROOT), path.name.encode()))
        failures.extend(find_markers(path.relative_to(ROOT), path.read_bytes()))
    return failures


def scan_apk(path):
    with ZipFile(path) as archive:
        members = [
            name for name in archive.namelist()
            if re.fullmatch(r"classes[0-9]*\.dex", name)
        ]
        if not members or "resources.arsc" not in archive.namelist():
            return [f"{path}: no DEX or compiled resources found"]
        return [
            failure
            for name in [*members, "resources.arsc"]
            for failure in find_markers(f"{path}!{name}", archive.read(name))
        ]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path, nargs="?")
    args = parser.parse_args()
    failures = scan_source()
    if args.apk is not None:
        failures.extend(scan_apk(args.apk))
    if failures:
        raise SystemExit("Research Inbox export markers found:\n" + "\n".join(failures))
    print("No known research Inbox export markers found in source" +
          (" or APK DEX/resources." if args.apk is not None else "."))


if __name__ == "__main__":
    main()
