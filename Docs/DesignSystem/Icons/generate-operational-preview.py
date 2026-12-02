#!/usr/bin/env python3
"""Render the operational inventory with Google's MaterialIcons-Regular font and codepoints."""

import argparse
from pathlib import Path
import runpy
import xml.etree.ElementTree as ET

from PIL import Image, ImageDraw, ImageFont


ROOT = Path(__file__).resolve().parent
DOCS = ROOT.parent
REPO = DOCS.parents[1]


def render(material_font, codepoints):
    codepoints = dict(line.split() for line in codepoints.read_text().splitlines())
    rows = []
    for line in (ROOT / "Operational/Inventory.md").read_text().splitlines():
        if line.startswith("| O"):
            code, title, glyph, _ = (piece.strip() for piece in line.strip("|").split("|", 3))
            rows.append((code, title, glyph))

    photo = Image.new("RGB", (1420, 962), "#F7F7F4")
    pen = ImageDraw.Draw(photo)
    brand_font = REPO / "app/src/main/res/font/plus_jakarta_sans.ttf"
    title = ImageFont.truetype(brand_font, 46)
    subtitle = ImageFont.truetype(brand_font, 19)
    caption = ImageFont.truetype(brand_font, 16)
    micro = ImageFont.truetype(brand_font, 12)
    icon = ImageFont.truetype(material_font, 35)
    parse = runpy.run_path(str(ROOT / "generate-features.py"))["rasterize"]
    pen.text((52, 45), "QuietBox operational icons", font=title, fill="#0A2B24")
    pen.text((54, 109), "44 action and state cases • Material symbols with two QuietBox destination glyphs", font=subtitle, fill="#535E5A")
    for index, (code, label, glyph) in enumerate(rows):
        x = 52 + index % 8 * 164
        y = 166 + index // 8 * 123
        pen.rounded_rectangle((x, y, x + 151, y + 108), 18, fill="#FFFFFF", outline="#D5DAD4", width=1)
        pen.text((x + 14, y + 13), code, font=micro, fill="#535E5A")
        if glyph.startswith("feature:"):
            name = glyph.split(":", 1)[1]
            source = ET.fromstring((ROOT / f"Features/{name}.svg").read_text())
            paths = source.findall("{http://www.w3.org/2000/svg}path")
            art = parse(paths, ["#164E43"] * len(paths), source).resize((37, 37), Image.Resampling.LANCZOS)
            photo.paste(art, (x + 57, y + 29), art)
        else:
            symbol = chr(int(codepoints[glyph], 16))
            pen.text((x + 75, y + 47), symbol, font=icon, fill="#164E43", anchor="mm")
        pen.text((x + 75, y + 85), label, font=caption, fill="#0A2B24", anchor="mm")
    photo.save(DOCS / "Previews/Operational-Icons-Grid.png", optimize=True)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("font", type=Path, help="MaterialIcons-Regular.ttf")
    parser.add_argument("codepoints", type=Path, help="MaterialIcons-Regular.codepoints")
    options = parser.parse_args()
    render(options.font, options.codepoints)
