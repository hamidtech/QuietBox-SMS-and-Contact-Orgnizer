#!/usr/bin/env python3
"""Render QuietBox's editable feature SVG paths into Android vectors and a preview board."""

from pathlib import Path
import xml.etree.ElementTree as ET

DOCS = Path(__file__).resolve().parents[1]
REPO = DOCS.parents[1]
MASTERS = DOCS / "Icons/Features"
DRAWABLE = REPO / "app/src/main/res/drawable"
ANDROID = "http://schemas.android.com/apk/res/android"
ET.register_namespace("android", ANDROID)

FEATURES = ('conversations', 'contacts', 'focus', 'insights', 'cleanup', 'smart_filters', 'spam', 'blocklist', 'categories', 'banking', 'operator', 'shopping', 'promotions', 'category_badge', 'archive', 'review')
NAV = {"conversations", "contacts", "focus", "insights"}


def write_android(name, source, selected=False):
    svg = ET.fromstring(source)
    spec = {f"{{{ANDROID}}}{key}": value for key, value in
            {"width": "24dp", "height": "24dp", "viewportWidth": "24", "viewportHeight": "24"}.items()}
    vector = ET.Element("vector", spec)
    for path in svg.findall("{http://www.w3.org/2000/svg}path"):
        ET.SubElement(vector, "path", {f"{{{ANDROID}}}{key}": value for key, value in {
            "pathData": path.attrib["d"], "strokeColor": "#FF000000",
            "strokeWidth": "2.4" if selected else svg.attrib["stroke-width"],
            "strokeLineCap": "round", "strokeLineJoin": "round"
        }.items()})
    ET.indent(vector)
    suffix = "_selected" if selected else ""
    (DRAWABLE / f"qb_feature_{name}{suffix}.xml").write_text(
        '<?xml version="1.0" encoding="utf-8"?>\n' + ET.tostring(vector, encoding="unicode") + "\n")


def rasterize(paths, strokes, source):
    from PIL import Image, ImageDraw
    from svgpathtools import parse_path

    scale = 256 / 24
    width = round(float(source.attrib["stroke-width"]) * scale)
    radius = width / 2
    glyph = Image.new("RGBA", (256, 256))
    pen = ImageDraw.Draw(glyph)
    for definition, ink in zip(paths, strokes):
        for subpath in parse_path(definition.attrib["d"]).continuous_subpaths():
            samples = []
            for segment in subpath:
                steps = max(2, int(segment.length() * 6))
                for index in range(steps + 1):
                    point = segment.point(index / steps)
                    samples.append((point.real * scale, point.imag * scale))
            if not samples:
                continue
            pen.line(samples, width=width, fill=ink, joint="curve")
            for x, y in (samples[0], samples[-1]):
                pen.ellipse((x - radius, y - radius, x + radius, y + radius), fill=ink)
    return glyph.resize((64, 64), Image.Resampling.LANCZOS)


def preview():
    from PIL import Image, ImageDraw, ImageFont

    regular = REPO / "app/src/main/res/font/plus_jakarta_sans.ttf"
    image = Image.new("RGB", (1280, 1110), "#F7F7F4")
    canvas = ImageDraw.Draw(image)
    title = ImageFont.truetype(str(regular), 51)
    subtitle = ImageFont.truetype(str(regular), 19)
    label = ImageFont.truetype(str(regular), 23)
    micro = ImageFont.truetype(str(regular), 14)
    canvas.text((60, 51), "QuietBox feature icons", font=title, fill="#0A2B24")
    canvas.text((62, 123), "A shared 24-unit grid for features, navigation and inbox categories.", font=subtitle, fill="#535E5A")
    dark_ink = {"#374285": "#9DA8FF", "#8B5500": "#FFBE5C", "#8F3523": "#FF8A70"}
    for index, name in enumerate(FEATURES):
        source = ET.fromstring((MASTERS / f"{name}.svg").read_text())
        display = source.find("{http://www.w3.org/2000/svg}title").text
        paths = source.findall("{http://www.w3.org/2000/svg}path")
        base = paths[0].get("stroke")
        x = 60 + index % 4 * 294
        y = 184 + index // 4 * 220
        canvas.rounded_rectangle((x, y, x + 278, y + 200), 24, fill="#FFFFFF", outline="#D5DAD4", width=1)
        canvas.rounded_rectangle((x + 23, y + 22, x + 129, y + 129), 24, fill="#E9F3ED")
        canvas.rounded_rectangle((x + 148, y + 22, x + 254, y + 129), 24, fill="#171E1C")
        layers = [(0, [path.get("stroke") for path in paths]), (125, [dark_ink.get(base, "#6ED6BE")] * len(paths))]
        for offset, strokes in layers:
            layer = rasterize(paths, strokes, source)
            image.paste(layer, (x + 44 + offset, y + 43), layer)
        canvas.text((x + 23, y + 150), display, font=label, fill="#0A2B24")
        canvas.text((x + 229, y + 157), f"F{index + 1:02}", font=micro, fill="#535E5A")
    (DOCS / "Previews").mkdir(exist_ok=True)
    image.save(DOCS / "Previews/Feature-Icons-Grid.png", optimize=True)


if __name__ == "__main__":
    import argparse

    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--preview", action="store_true", help="Also generate the PNG board (Pillow + svgpathtools)")
    args = parser.parse_args()
    for key in FEATURES:
        source = (MASTERS / f"{key}.svg").read_text()
        write_android(key, source)
        if key in NAV:
            write_android(key, source, selected=True)
    if args.preview:
        preview()
