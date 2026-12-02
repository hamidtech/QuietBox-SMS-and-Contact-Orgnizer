#!/usr/bin/env python3
"""Export QuietBox assets from the Q SVG master.

Requires Inkscape 1.2+, Pillow, and fontTools. Run from any directory.
"""
from pathlib import Path
import subprocess
import tempfile
import xml.etree.ElementTree as ET
from xml.sax.saxutils import escape

from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
DESIGN = ROOT / "Docs/DesignSystem"
BRAND = DESIGN / "Brand"
RES = ROOT / "app/src/main/res"
SVG_NS = "http://www.w3.org/2000/svg"
ANDROID_NS = "http://schemas.android.com/apk/res/android"
AAPT_NS = "http://schemas.android.com/aapt"
MASTER = BRAND / "SVG/quietbox-master.svg"


def write(path, content):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(content.rstrip() + "\n", encoding="utf-8")


def svg(width, height, content, name):
    return (
        f'<svg xmlns="{SVG_NS}" width="{width}" height="{height}" '
        f'viewBox="0 0 {width} {height}" role="img" aria-labelledby="title">\n'
        f'  <title id="title">{escape(name)}</title>\n{content}\n</svg>'
    )


def raster(source, target, width=None, opaque_palette=False):
    target.parent.mkdir(parents=True, exist_ok=True)
    arguments = ["inkscape", str(source), f"--export-filename={target}"]
    if width:
        arguments.append(f"--export-width={width}")
    subprocess.run(arguments, check=True, capture_output=True)
    with Image.open(target) as pixmap:
        optimized = pixmap.convert("RGB").quantize(colors=256) if opaque_palette else pixmap.copy()
    optimized.save(target, optimize=True)


def mark(paths, ink, transform=""):
    group_transform = f' transform="{transform}"' if transform else ""
    return (
        f'<g fill="{ink}"{group_transform}>'
        + "".join(
            f'<path fill-rule="{rule}" d="{path}"/>'
            for path, rule in paths
        ) + "</g>"
    )


def vector(paths, viewport=96, dp=48, scale=1, translate=(0, 0), ink="#164E43", backdrop="", gradient=None):
    lines = [
        f'<vector xmlns:android="{ANDROID_NS}" xmlns:aapt="{AAPT_NS}"',
        f'    android:width="{dp}dp" android:height="{dp}dp"',
        f'    android:viewportWidth="{viewport}" android:viewportHeight="{viewport}">',
    ]
    if backdrop:
        lines.append(f'    {backdrop}')
    lines.append(
        f'    <group android:scaleX="{scale}" android:scaleY="{scale}" '
        f'android:translateX="{translate[0]}" android:translateY="{translate[1]}">'
    )
    for path, rule in paths:
        fill_type = "evenOdd" if rule == "evenodd" else "nonZero"
        opening = f'        <path android:fillType="{fill_type}" android:pathData="{path}"'
        if gradient is not None:
            start_x, start_y, end_x, end_y = (gradient.attrib[key] for key in ("x1", "y1", "x2", "y2"))
            lines.extend([
                opening + ">",
                '            <aapt:attr name="android:fillColor">',
                f'                <gradient android:startX="{start_x}" android:startY="{start_y}" '
                f'android:endX="{end_x}" android:endY="{end_y}" android:type="linear">',
                *(
                    f'                    <item android:color="{stop.get("stop-color")}" '
                    f'android:offset="{float(stop.attrib["offset"]):g}" />'
                    for stop in gradient
                ),
                '                </gradient>',
                '            </aapt:attr>',
                '        </path>',
            ])
        else:
            lines.append(opening + f' android:fillColor="{ink}" />')
    lines += ["    </group>", "</vector>"]
    return "\n".join(lines)


def outlines(font_path, weight):
    font = TTFont(font_path)
    if "fvar" in font:
        font = instantiateVariableFont(font, {"wght": weight})
    return font


def lettering(font, value, x, baseline, size, color, tracking=0):
    scale = size / font["head"].unitsPerEm
    glyphs = font.getGlyphSet()
    result = [f'<g fill="{color}">']
    cursor = x
    for char in value:
        glyph = font.getBestCmap()[ord(char)]
        pen = SVGPathPen(glyphs)
        glyphs[glyph].draw(pen)
        commands = pen.getCommands()
        if commands:
            result.append(
                f'<path transform="translate({cursor:.2f} {baseline}) scale({scale:.6f} {-scale:.6f})" d="{commands}"/>'
            )
        cursor += glyphs[glyph].width * scale + tracking
    return "".join(result) + "</g>"


def export_distribution(paths, defs):
    svg_dir = BRAND / "SVG"
    svg_variants = {
        "quietbox-flat": mark(paths, "#164E43"),
        "quietbox-transparent": defs + mark(paths, "url(#quietbox-ink)"),
        "quietbox-light": '<rect x="1" y="1" width="94" height="94" rx="24" fill="#EAF6F1"/>' + defs + mark(paths, "url(#quietbox-ink)", "translate(11 10) scale(.78)"),
        "quietbox-dark": '<rect x="1" y="1" width="94" height="94" rx="24" fill="#0E1312"/>' + mark(paths, "#6ED6BE", "translate(11 10) scale(.78)"),
        "quietbox-mono-black": mark(paths, "#000000"),
        "quietbox-mono-white": mark(paths, "#FFFFFF"),
    }
    for name, content in svg_variants.items():
        write(svg_dir / f"{name}.svg", svg(96, 96, content, name))
    for source in sorted(svg_dir.glob("quietbox-*.svg")):
        raster(source, BRAND / "PNG" / source.with_suffix(".png").name, width=480)

    favicon = svg(96, 96, svg_variants["quietbox-light"], "QuietBox favicon")
    write(BRAND / "Favicon/quietbox.svg", favicon)
    for size in (16, 32, 48):
        raster(BRAND / "Favicon/quietbox.svg", BRAND / f"Favicon/quietbox-{size}.png", width=size)
    icons = [Image.open(BRAND / f"Favicon/quietbox-{size}.png") for size in (16, 32, 48)]
    icons[-1].save(BRAND / "Favicon/quietbox.ico", sizes=[(16, 16), (32, 32), (48, 48)], append_images=icons[:-1])
    for icon in icons:
        icon.close()


def export_android(paths, gradient):
    drawable = RES / "drawable"
    write(drawable / "ic_quietbox_brand.xml", vector(paths, dp=48, gradient=gradient))
    write(RES / "drawable-night/ic_quietbox_brand.xml", vector(paths, dp=48, ink="#6ED6BE"))
    # Center the Q ring and keep the diagonal tail inside the guaranteed 66dp mask diameter.
    launch = dict(viewport=108, dp=108, scale=.545, translate=(28.385, 27.295))
    write(drawable / "ic_launcher_foreground.xml", vector(paths, **launch, gradient=gradient))
    write(drawable / "ic_launcher_monochrome.xml", vector(paths, **launch, ink="#FFFFFFFF"))
    write(drawable / "ic_launcher_background.xml", (
        f'<shape xmlns:android="{ANDROID_NS}" android:shape="rectangle">\n'
        '    <solid android:color="#EAF6F1" />\n</shape>'
    ))
    adaptive_head = f'<adaptive-icon xmlns:android="{ANDROID_NS}">\n'
    adaptive_layers = (
        '    <background android:drawable="@drawable/ic_launcher_background" />\n'
        '    <foreground android:drawable="@drawable/ic_launcher_foreground" />\n'
    )
    for name in ("ic_launcher", "ic_launcher_round"):
        write(RES / f"mipmap-anydpi-v26/{name}.xml", adaptive_head + adaptive_layers + "</adaptive-icon>")
        write(RES / f"mipmap-anydpi-v33/{name}.xml", adaptive_head + adaptive_layers
              + '    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />\n</adaptive-icon>')
    backdrops = {
        "ic_launcher": "M27 4H81A23 23 0 0 1 104 27V81A23 23 0 0 1 81 104H27A23 23 0 0 1 4 81V27A23 23 0 0 1 27 4Z",
        "ic_launcher_round": "M104 54a50 50 0 1 1-100 0 50 50 0 1 1 100 0Z",
    }
    for name, path in backdrops.items():
        backdrop = f'<path android:fillColor="#EAF6F1" android:pathData="{path}" />'
        write(RES / f"mipmap-anydpi/{name}.xml", vector(paths, **launch, gradient=gradient, backdrop=backdrop))

    write(drawable / "ic_stat_quietbox.xml", vector(paths, dp=24, ink="#FFFFFFFF"))
    # Android's icon-only splash applies a circular mask. Use the same inset as adaptive.
    write(drawable / "ic_quietbox_splash.xml", vector(paths, **launch, gradient=gradient))
    write(RES / "drawable-night/ic_quietbox_splash.xml", vector(paths, **launch, ink="#6ED6BE"))
    for qualifier, color in (("values", "#EAF6F1"), ("values-night", "#102A23")):
        write(RES / f"{qualifier}/quietbox_startup.xml",
              f'<resources>\n    <color name="quietbox_splash_background">{color}</color>\n</resources>')
    write(RES / "values/themes.xml", (
        '<resources>\n'
        '    <style name="Theme.QuietBox.Base" parent="android:Theme.DeviceDefault.NoActionBar" />\n'
        '    <style name="Theme.QuietBox" parent="Theme.QuietBox.Base" />\n'
        '</resources>'
    ))
    write(RES / "values-v31/themes.xml", (
        '<resources>\n'
        '    <style name="Theme.QuietBox" parent="Theme.QuietBox.Base">\n'
        '        <item name="android:windowSplashScreenBackground">@color/quietbox_splash_background</item>\n'
        '        <item name="android:windowSplashScreenAnimatedIcon">@drawable/ic_quietbox_splash</item>\n'
        '    </style>\n'
        '</resources>'
    ))
    # The round resource now has concrete legacy and adaptive implementations.
    old_alias = RES / "values/launcher.xml"
    if old_alias.exists():
        old_alias.unlink()


def export_brand_layouts(paths, defs):
    heading = outlines(RES / "font/outfit.ttf", 690)
    reading = outlines(RES / "font/plus_jakarta_sans.ttf", 530)
    word = lettering(heading, "QuietBox", 5, 78, 89, "#12362E", -1.4)
    write(BRAND / "Wordmark/quietbox-wordmark.svg", svg(393, 104, word, "QuietBox wordmark"))
    for suffix, palette in (("", "#12362E"), ("-dark", "#EDF2F0")):
        ink = "url(#quietbox-ink)" if not suffix else "#6ED6BE"
        lockup = defs + mark(paths, ink, "translate(0 6) scale(.94)")
        lockup += lettering(heading, "QuietBox", 107, 77, 77, palette, -1.15)
        write(BRAND / f"Wordmark/quietbox-lockup{suffix}.svg", svg(437, 100, lockup, "QuietBox logo and wordmark"))
    for source in sorted((BRAND / "Wordmark").glob("*.svg")):
        raster(source, BRAND / "Wordmark" / source.with_suffix(".png").name, width=880)

    social_content = defs.rstrip() + """
      <defs>
        <linearGradient id="paper" x1="0" y1="0" x2="1280" y2="640" gradientUnits="userSpaceOnUse">
          <stop stop-color="#F7F7F4"/><stop offset="1" stop-color="#E3F3EC"/>
        </linearGradient>
        <linearGradient id="deep" x1="810" y1="86" x2="1164" y2="546" gradientUnits="userSpaceOnUse">
          <stop stop-color="#195C4B"/><stop offset="1" stop-color="#0A2B24"/>
        </linearGradient>
      </defs>
      <rect width="1280" height="640" fill="url(#paper)"/>
      <rect x="793" y="73" width="399" height="494" rx="62" fill="url(#deep)"/>
      <path d="M829 277c58-114 176-152 321-81m-321 114c58-114 176-152 321-81"
            fill="none" stroke="#B2E4D5" stroke-opacity=".15" stroke-width="2"/>
      <rect x="868" y="182" width="246" height="178" rx="26" fill="#81C5AE"/>
      <rect x="882" y="160" width="250" height="181" rx="26" fill="#E6F6EC"/>
      <circle cx="940" cy="217" r="27" fill="#C2EADD"/>
      <circle cx="940" cy="210" r="8" fill="#206857"/>
      <path d="M924 231a16 13 0 0 1 32 0Z" fill="#206857"/>
      <rect x="985" y="199" width="92" height="9" rx="4.5" fill="#1B6553"/>
      <rect x="985" y="220" width="68" height="7" rx="3.5" fill="#76A99B"/>
      <path d="M941 276h167a24 24 0 0 1 24 24v57a24 24 0 0 1-24 24h-59l-29 24v-24h-79a24 24 0 0 1-24-24v-57a24 24 0 0 1 24-24Z" fill="#79CCA9"/>
      <circle cx="985" cy="328" r="8" fill="#144E43"/>
      <circle cx="1024" cy="328" r="8" fill="#144E43"/>
      <circle cx="1063" cy="328" r="8" fill="#144E43"/>
      <path d="M855 426h152" stroke="#C9EBDD" stroke-opacity=".56" stroke-width="3"/>
      <path d="M855 447h109" stroke="#C9EBDD" stroke-opacity=".28" stroke-width="3"/>
      <circle cx="1126" cy="471" r="25" fill="#EABF70"/>
      <path d="m1115 470 8 8 14-17" fill="none" stroke="#0D3229" stroke-width="4" stroke-linecap="round" stroke-linejoin="round"/>
      <rect x="86" y="440" width="87" height="6" rx="3" fill="#27816A"/>
    """
    social_content += mark(paths, "url(#quietbox-ink)", "translate(81 113) scale(1.6)")
    social_content += lettering(heading, "QuietBox", 83, 360, 111, "#12362E", -2.0)
    social_content += lettering(reading, "SMS & Contact Organizer", 87, 410, 35, "#3D6158", -0.25)
    social = BRAND / "Social/quietbox-social-preview.svg"
    write(social, svg(1280, 640, social_content, "QuietBox — SMS & Contact Organizer"))
    social_png = social.with_suffix(".png")
    raster(social, social_png)
    if social_png.stat().st_size >= 1_000_000:
        raise ValueError("GitHub Social Preview must be under 1 MB")

    board = ['<rect width="1280" height="800" fill="#F6F7F3"/>', defs]
    board += [lettering(heading, "QuietBox", 63, 115, 62, "#12362E", -1.1),
              lettering(reading, "Identity system", 64, 155, 25, "#4A675E")]
    tiles = (
        (64, 205, "Master mark", "#EAF6F1", "url(#quietbox-ink)", "#12362E"),
        (362, 205, "Flat color", "#FFFFFF", "#164E43", "#12362E"),
        (660, 205, "Dark field", "#141F1C", "#6ED6BE", "#EDF2F0"),
        (958, 205, "Monochrome", "#FFFFFF", "#000000", "#12362E"),
    )
    for x, y, name, surface, ink, label in tiles:
        board += [
            f'<rect x="{x}" y="{y}" width="256" height="256" rx="32" fill="{surface}" stroke="#D5E0D9"/>',
            mark(paths, ink, f"translate({x + 48} {y + 34}) scale(1.65)"),
            lettering(reading, name, x + 21, y + 229, 19, label),
        ]
    for x, label, surface in ((64, "Square", "#EAF6F1"), (189, "Circle", "#EAF6F1"), (314, "Squircle", "#EAF6F1"), (439, "Themed", "#CBDFD6")):
        radius = (49 if label == "Circle" else 26 if label == "Squircle" else 12)
        board += [
            f'<rect x="{x}" y="516" width="98" height="98" rx="{radius}" fill="{surface}" stroke="#D5E0D9"/>',
            mark(paths, "#164E43" if label == "Themed" else "url(#quietbox-ink)", f"translate({x + 18} 534) scale(.65)"),
            lettering(reading, label, x, 648, 17, "#4A675E"),
        ]
    board += [
        '<rect x="612" y="516" width="602" height="182" rx="32" fill="#EAF6F1" stroke="#D5E0D9"/>',
        mark(paths, "url(#quietbox-ink)", "translate(667 557) scale(1.04)"),
        lettering(heading, "QuietBox", 792, 630, 69, "#12362E", -1.1),
    ]
    with tempfile.TemporaryDirectory() as temp:
        board_svg = Path(temp) / "brand-board.svg"
        write(board_svg, svg(1280, 800, "".join(board), "QuietBox logo, colors, and launcher treatments"))
        raster(board_svg, DESIGN / "Previews/Brand-Identity-Board.png", opaque_palette=True)
        compare_svg = Path(temp) / "brand-comparison.svg"
        write(compare_svg, svg(1280, 780, comparison_board(paths, defs, heading, reading),
                               "QuietBox before and after vector asset comparison"))
        raster(compare_svg, DESIGN / "Previews/Before-After-Brand-Assets.png", opaque_palette=True)


def legacy_art(resource, transform):
    """Read the real pre-brand Android path geometry from the functional candidate."""
    source = subprocess.check_output(
        ["git", "-C", str(ROOT), "show", "a70b7eb2cdf3036f31949e55f758cc91dc1add38:app/src/main/res/" + resource],
        text=True,
    )
    android = "{" + ANDROID_NS + "}"
    return (
        f'<g transform="{transform}">'
        + "".join(
            f'<path fill="{path.attrib[android + "fillColor"]}" '
            f'fill-rule="{"evenodd" if path.get(android + "fillType") == "evenOdd" else "nonzero"}" '
            f'd="{path.attrib[android + "pathData"]}"/>'
            for path in ET.fromstring(source).findall("path")
        ) + "</g>"
    )


def comparison_board(paths, defs, heading, reading):
    board = ['<rect width="1280" height="780" fill="#F7F7F4"/>', defs]
    board += [
        lettering(heading, "QuietBox before and after", 66, 103, 59, "#12362E", -1.2),
        lettering(reading, "Launcher and notification assets", 67, 151, 25, "#4A675E"),
        '<rect x="65" y="193" width="546" height="516" rx="35" fill="#FFFFFF" stroke="#D5E0D9"/>',
        '<rect x="668" y="193" width="546" height="516" rx="35" fill="#EAF6F1" stroke="#D5E0D9"/>',
    ]
    for x, name in [(94, "Before"), (697, "After")]:
        board += [
            lettering(heading, name, x, 257, 34, "#12362E"),
            lettering(reading, "Launcher", x, 319, 21, "#4A675E"),
            lettering(reading, "Notification silhouette", x, 545, 21, "#4A675E"),
            f'<rect x="{x}" y="570" width="206" height="70" rx="16" fill="#12362E"/>',
        ]
    board += [
        legacy_art("mipmap-anydpi/ic_launcher.xml", "translate(92 339) scale(1.53)"),
        legacy_art("drawable/ic_stat_quietbox.xml", "translate(118 591) scale(1.2)"),
        '<rect x="697" y="342" width="160" height="160" rx="38" fill="#F6FFFB" stroke="#D5E0D9"/>',
        mark(paths, "url(#quietbox-ink)", "translate(723 366) scale(1.14)"),
        mark(paths, "#FFFFFF", "translate(721 591) scale(.3)"),
    ]
    return "".join(board)


def main():
    tree = ET.parse(MASTER).getroot()
    group = tree.find(f"{{{SVG_NS}}}g")
    paths = [(element.attrib["d"], element.attrib.get("fill-rule", "nonzero")) for element in group]
    source_defs = tree.find(f"{{{SVG_NS}}}defs")
    defs_raw = ET.tostring(source_defs, encoding="unicode")
    defs = defs_raw.replace("ns0:", "").replace(f' xmlns:ns0="{SVG_NS}"', "")
    export_distribution(paths, defs)
    export_android(paths, source_defs.find(f"{{{SVG_NS}}}linearGradient"))
    export_brand_layouts(paths, defs)


if __name__ == "__main__":
    main()
