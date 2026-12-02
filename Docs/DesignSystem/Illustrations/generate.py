#!/usr/bin/env python3
"""Export QuietBox illustration masters, Android vectors, Lottie and contact sheets.

SVG output uses absolute paths shared with native vectors and Lottie. Contact
sheets require Inkscape and Pillow. App builds consume checked-in exports.
"""
import json
from pathlib import Path
import subprocess
import tempfile
from xml.sax.saxutils import escape

ROOT = Path(__file__).resolve().parents[3]
HERE = Path(__file__).resolve().parent
WIDTH, HEIGHT = 256, 176
DRAWABLE_WIDTH_DP, DRAWABLE_HEIGHT_DP = 192, 132
FOREST = "#164E43"
INK = "#0A2B24"
MINT = "#6ED6BE"
PALE = "#CBECE3"
PAPER = "#F3FBF8"
OUTLINE = "#73A397"
INDIGO = "#374285"
LAVENDER = "#E0E4FF"
AMBER = "#FFBE5C"
AMBER_INK = "#472800"
NONE = "none"
KAPPA = 0.5522847498
DARK = {
    FOREST: ("forest", "#ADE5D4"),
    INK: ("ink", "#E3F7EF"),
    MINT: ("mint", "#286055"),
    PALE: ("pale", "#1E4036"),
    PAPER: ("paper", "#253C36"),
    OUTLINE: ("outline", "#6C9E91"),
    INDIGO: ("indigo", "#9DA8FF"),
    LAVENDER: ("lavender", "#232C61"),
}


def paint(color, dark):
    return DARK[color][1] if dark and color in DARK else color


class Shape:
    def __init__(self, path, fill, stroke=NONE, width=0):
        self.path = path
        self.fill = fill
        self.stroke = stroke
        self.width = width


def path(commands, fill, stroke=NONE, width=0):
    return Shape(commands, fill, stroke, width)


def rounded(x, y, w, h, r, fill, stroke=NONE, width=0):
    right, bottom = x + w, y + h
    k = r * (1 - KAPPA)
    commands = [
        ("M", x + r, y), ("L", right - r, y),
        ("C", right - k, y, right, y + k, right, y + r),
        ("L", right, bottom - r),
        ("C", right, bottom - k, right - k, bottom, right - r, bottom),
        ("L", x + r, bottom), ("C", x + k, bottom, x, bottom - k, x, bottom - r),
        ("L", x, y + r), ("C", x, y + k, x + k, y, x + r, y), ("Z",),
    ]
    return path(commands, fill, stroke, width)


def oval(x, y, rx, ry, fill, stroke=NONE, width=0):
    dx, dy = rx * KAPPA, ry * KAPPA
    return path([
        ("M", x + rx, y), ("C", x + rx, y + dy, x + dx, y + ry, x, y + ry),
        ("C", x - dx, y + ry, x - rx, y + dy, x - rx, y),
        ("C", x - rx, y - dy, x - dx, y - ry, x, y - ry),
        ("C", x + dx, y - ry, x + rx, y - dy, x + rx, y), ("Z",),
    ], fill, stroke, width)


def line(points, color, width):
    return path([("M", *points[0]), *(("L", *p) for p in points[1:])], NONE, color, width)


def bubble(x, y, w, h, fill, flipped=False):
    # Both tails project inward in a paired conversation scene.
    tail = x + w - 27 if flipped else x + 15
    return [
        path([("M", tail, y + h - 6), ("L", tail, y + h + 10),
              ("L", tail + 16, y + h - 4), ("Z",)], fill),
        rounded(x, y, w, h, 14, fill),
    ]


def dots(x, y, fill, radius=2.8, gap=11):
    return [oval(x + n * gap, y, radius, radius, fill) for n in range(3)]


def bars(x, y, lengths, fill, spacing=11, thickness=4):
    return [rounded(x, y + n * spacing, length, thickness, thickness / 2, fill)
            for n, length in enumerate(lengths)]


def sparkle(x, y, size, color):
    return path([
        ("M", x, y - size), ("C", x + 1, y - 2, x + 2, y - 1, x + size, y),
        ("C", x + 2, y + 1, x + 1, y + 2, x, y + size),
        ("C", x - 1, y + 2, x - 2, y + 1, x - size, y),
        ("C", x - 2, y - 1, x - 1, y - 2, x, y - size), ("Z",),
    ], color)


def check(x, y, color, size=1):
    return line([(x - 8 * size, y), (x - 2 * size, y + 6 * size),
                 (x + 9 * size, y - 7 * size)], color, 3.7 * size)


def backdrop(accent=PALE, orbit=OUTLINE):
    ring = arc_ring(128, 87, 76, orbit)
    return [rounded(50, 25, 156, 126, 61, accent), ring, oval(128, 154, 70, 4, orbit)]


def arc_ring(x, y, r, color):
    return path([("M", x - r - 5, y + 24), ("C", x - r - 10, y + 4, x - r - 6, y - 18, x - r + 6, y - 32),
                 ("M", x + r + 4, y - 19), ("C", x + r + 9, y + 1, x + r + 6, y + 17, x + r - 7, y + 35)],
                NONE, color, 1.5)


def person(x, y, color, size=1):
    return [oval(x, y - 6 * size, 7 * size, 7 * size, color),
            path([("M", x - 14 * size, y + 17 * size),
                  ("C", x - 14 * size, y + 1 * size, x + 14 * size, y + 1 * size, x + 14 * size, y + 17 * size),
                  ("Z",)], color)]


def phone(x, y, width=69, height=114):
    return [
        rounded(x + 3, y + 5, width, height, 13, OUTLINE),
        rounded(x, y, width, height, 13, FOREST),
        rounded(x + 5, y + 6, width - 10, height - 12, 9, PAPER),
        rounded(x + width / 2 - 8, y + 10, 16, 3, 1.5, OUTLINE),
        rounded(x + width / 2 - 7, y + height - 11, 14, 2.5, 1.2, OUTLINE),
    ]


def lock(x, y):
    return [oval(x, y, 20, 20, FOREST), rounded(x - 8, y - 1, 16, 11, 3, MINT),
            path([("M", x - 4, y - 1), ("L", x - 4, y - 5),
                  ("C", x - 4, y - 11, x + 4, y - 11, x + 4, y - 5),
                  ("L", x + 4, y - 1)], NONE, MINT, 2.4),
            oval(x, y + 4, 1.5, 1.5, FOREST)]


def bell(x, y):
    return [
        path([("M", x - 15, y + 8), ("C", x - 12, y + 4, x - 11, y, x - 11, y - 5),
              ("C", x - 11, y - 20, x + 11, y - 20, x + 11, y - 5),
              ("C", x + 11, y, x + 12, y + 4, x + 15, y + 8), ("Z",)], FOREST),
        oval(x, y + 12, 4, 3.2, OUTLINE), oval(x, y - 17, 2, 2, FOREST),
    ]


def tray(x, y, fill=FOREST):
    return [
        path([("M", x, y + 18), ("L", x + 12, y), ("L", x + 79, y),
              ("L", x + 91, y + 18), ("Z",)], OUTLINE),
        path([("M", x + 5, y + 18), ("L", x + 32, y + 18), ("L", x + 38, y + 26),
              ("L", x + 53, y + 26), ("L", x + 59, y + 18), ("L", x + 86, y + 18),
              ("C", x + 89, y + 18, x + 91, y + 21, x + 91, y + 24),
              ("L", x + 91, y + 42), ("C", x + 91, y + 48, x + 87, y + 52, x + 82, y + 52),
              ("L", x + 9, y + 52), ("C", x + 4, y + 52, x, y + 48, x, y + 42),
              ("L", x, y + 24), ("C", x, y + 21, x + 2, y + 18, x + 5, y + 18), ("Z",)], fill),
    ]


def conversations():
    other = bubble(60, 52, 91, 50, FOREST) + dots(81, 75, MINT)
    reply = bubble(122, 85, 79, 42, PAPER, flipped=True) + bars(136, 99, [42, 32], FOREST)
    return [
        ("Ambient", backdrop() + [sparkle(190, 60, 9, FOREST), sparkle(58, 118, 5, FOREST)], 0),
        ("Conversation", other, 4), ("Reply", reply, 12),
        ("Read", [oval(194, 133, 12, 12, MINT), check(194, 133, INK, .62)], 21),
    ]


def smart_cleanup():
    filter_shape = path([("M", 88, 79), ("L", 168, 79), ("C", 172, 79, 174, 83, 171, 87),
                         ("L", 142, 109), ("L", 142, 124), ("L", 129, 133), ("L", 129, 109),
                         ("L", 87, 87), ("C", 84, 83, 84, 79, 88, 79), ("Z",)], FOREST)
    return [
        ("Ambient", backdrop() + [sparkle(191, 83, 9, FOREST), oval(69, 108, 3, 3, OUTLINE)], 0),
        ("Unsorted", [rounded(68, 49, 48, 22, 7, PAPER), *bars(77, 58, [27], OUTLINE),
                      rounded(130, 44, 48, 22, 7, AMBER), *bars(139, 53, [24], AMBER_INK)], 3),
        ("Filter", [filter_shape, line([(99, 90), (152, 90)], MINT, 3)], 10),
        ("Sorted", [oval(151, 137, 13, 13, MINT), check(151, 137, INK, .60)], 21),
    ]


def contacts():
    return [
        ("Ambient", backdrop() + [sparkle(194, 102, 8, FOREST), oval(54, 118, 3, 3, FOREST)], 0),
        ("Directory", [rounded(66, 49, 98, 77, 14, FOREST), *person(91, 83, MINT, .75), *bars(112, 72, [33, 24], PALE)], 4),
        ("Contact", [rounded(102, 75, 94, 61, 12, PAPER, OUTLINE, 1.6),
                     *person(125, 102, FOREST, .67), *bars(146, 96, [32, 22], FOREST)], 12),
        ("Linked", [oval(193, 128, 13, 13, MINT), check(193, 128, INK, .60)], 20),
    ]


def focus_shield():
    shield = path([("M", 128, 42), ("C", 142, 54, 151, 56, 169, 62),
                   ("L", 169, 89), ("C", 169, 112, 154, 130, 128, 141),
                   ("C", 102, 130, 87, 112, 87, 89), ("L", 87, 62),
                   ("C", 105, 56, 114, 54, 128, 42), ("Z",)], INDIGO)
    crescent = path([("M", 131, 69), ("C", 109, 67, 101, 88, 113, 105),
                     ("C", 125, 119, 148, 113, 151, 98),
                     ("C", 131, 107, 119, 86, 131, 69), ("Z",)], PAPER)
    return [("Ambient", backdrop(LAVENDER, "#8A94D2") + [shield, crescent,
                 sparkle(144, 80, 6, MINT), sparkle(75, 58, 9, INDIGO),
                 sparkle(186, 111, 6, INDIGO), *dots(178, 80, INDIGO, 2, 9)], 0)]


def empty_inbox():
    return [("Tray", backdrop() + [*tray(83, 81), rounded(116, 119, 24, 3, 1.5, MINT),
                  *bubble(106, 52, 44, 28, PAPER), *dots(116, 65, FOREST, 1.7, 10),
                  sparkle(65, 82, 7, FOREST), sparkle(188, 120, 8, FOREST)], 0)]


def empty_search():
    lens = [line([(146, 108), (175, 137)], FOREST, 12),
            oval(118, 81, 40, 40, FOREST), oval(118, 81, 32, 32, PAPER),
            *bars(101, 72, [34, 25], OUTLINE, 13, 3.5)]
    return [("Search", backdrop() + [*lens, sparkle(183, 63, 8, FOREST),
                 oval(65, 112, 3, 3, FOREST), *dots(177, 103, OUTLINE, 2, 8)], 0)]


def cleanup_success():
    return [("Reviewed", backdrop() + [*tray(77, 83), rounded(109, 121, 24, 3, 1.5, MINT),
                 oval(153, 68, 26, 26, FOREST), oval(153, 68, 20, 20, MINT), check(153, 68, INK, 1.1),
                 sparkle(75, 70, 9, FOREST), sparkle(192, 117, 7, FOREST), oval(62, 120, 3, 3, FOREST)], 0)]


def sms_permission():
    return [("Message access", backdrop() + [*phone(89, 31), *bubble(66, 66, 72, 38, FOREST),
                  *dots(82, 84, MINT, 2.7, 14), *lock(163, 108),
                  sparkle(185, 65, 8, FOREST), oval(66, 123, 3, 3, FOREST)], 0)]


def contacts_permission():
    return [("Address book access", backdrop() + [
        rounded(78, 47, 86, 87, 13, FOREST), rounded(86, 53, 74, 75, 9, PAPER),
        *person(116, 86, FOREST, .82), rounded(105, 111, 23, 3, 1.5, OUTLINE),
        *[rounded(72, y, 17, 6, 3, MINT) for y in (65, 88, 111)],
        *lock(169, 110), sparkle(178, 61, 8, FOREST), oval(63, 117, 3, 3, FOREST)], 0)]


def notification_permission():
    return [("Alert access", backdrop() + [*phone(87, 29), *bell(121, 78),
                  rounded(104, 102, 33, 4, 2, OUTLINE), rounded(110, 111, 21, 3, 1.5, OUTLINE),
                  line([(160, 56), (172, 47)], FOREST, 3), line([(165, 70), (181, 67)], FOREST, 3),
                  *lock(163, 116), oval(64, 103, 3, 3, FOREST)], 0)]


SCENES = [
    ("conversations", "Conversations", conversations, "ic_welcome_conversations", "welcome_conversations"),
    ("smart-cleanup", "Smart Cleanup", smart_cleanup, "ic_welcome_cleanup", "welcome_cleanup"),
    ("contacts", "Contacts", contacts, "ic_welcome_contacts", "welcome_contacts"),
    ("focus-shield", "Focus Shield", focus_shield, "ill_focus_shield", None),
    ("empty-inbox", "Empty Inbox", empty_inbox, "ill_empty_inbox", None),
    ("empty-search", "Empty Search", empty_search, "ill_empty_search", None),
    ("cleanup-success", "Cleanup Success", cleanup_success, "ill_cleanup_success", None),
    ("sms-permission", "SMS Permission", sms_permission, "ill_sms_permission", None),
    ("contacts-permission", "Contacts Permission", contacts_permission, "ill_contacts_permission", None),
    ("notification-permission", "Notification Permission", notification_permission, "ill_notification_permission", None),
]


def path_text(commands):
    return " ".join(cmd + " ".join(f"{v:.2f}".rstrip("0").rstrip(".") for v in args)
                    for cmd, *args in commands)


def svg_shapes(layers, dark=False):
    return [f'<path d="{path_text(shape.path)}" fill="{paint(shape.fill, dark)}"'
            + (f' stroke="{paint(shape.stroke, dark)}" stroke-width="{shape.width}" stroke-linecap="round"'
               ' stroke-linejoin="round"' if shape.stroke != NONE else "") + "/>"
            for _, shapes, _ in layers for shape in shapes]


def android_paint(color, dark):
    if dark and color in DARK:
        name, _ = DARK[color]
        return f"@color/qb_art_dark_{name}"
    return color


def vector_shapes(layers, dark=False):
    return [f'    <path android:pathData="{path_text(shape.path)}"'
            + (f' android:fillColor="{android_paint(shape.fill, dark)}"' if shape.fill != NONE else "")
            + (f' android:strokeColor="{android_paint(shape.stroke, dark)}" android:strokeWidth="{shape.width}"'
               ' android:strokeLineJoin="round" android:strokeLineCap="round"' if shape.stroke != NONE else "")
            + " />" for _, shapes, _ in layers for shape in shapes]


def bezier_paths(commands):
    """Convert absolute SVG commands to Lottie's relative Bezier tangents."""
    current = None
    zero = [0, 0]
    for command, *numbers in commands:
        if command == "M":
            if current:
                yield current
            current = {"v": [numbers], "i": [zero], "o": [zero], "c": False}
        elif command == "L":
            current["v"].append(numbers)
            current["i"].append(zero)
            current["o"].append(zero)
        elif command == "C":
            x1, y1, x2, y2, x, y = numbers
            last_x, last_y = current["v"][-1]
            current["o"][-1] = [x1 - last_x, y1 - last_y]
            current["v"].append([x, y])
            current["i"].append([x2 - x, y2 - y])
            current["o"].append(zero)
        elif command == "Z":
            current["c"] = True
            if current["v"][0] == current["v"][-1]:
                current["i"][0] = current["i"].pop()
                current["v"].pop()
                current["o"].pop()
    if current:
        yield current


def prop(value):
    return {"a": 0, "k": value}


def color_value(color):
    return [round(int(color[i:i + 2], 16) / 255, 5) for i in (1, 3, 5)] + [1]


def frame_animation(start, duration, initial, final):
    return {"a": 1, "k": [
        {"t": start, "s": initial, "e": final, "o": {"x": [.16], "y": [1]}, "i": {"x": [.38], "y": [1]}},
        {"t": start + duration, "s": final},
    ]}


def lottie_transform(start):
    return {
        "o": frame_animation(start, 21, [0], [100]) if start else prop(100),
        "p": frame_animation(start, 23, [0, 9, 0], [0, 0, 0]) if start else prop([0, 0, 0]),
        "a": prop([0, 0, 0]), "s": prop([100, 100, 100]), "r": prop(0),
    }


def lottie_shape_group(shape):
    items = [{"ty": "sh", "ks": prop(geometry), "d": 1} for geometry in bezier_paths(shape.path)]
    if shape.fill != NONE:
        items.append({"ty": "fl", "nm": "fill_" + DARK.get(shape.fill, ("accent",))[0],
                      "c": prop(color_value(shape.fill)), "o": prop(100), "r": 1})
    if shape.stroke != NONE:
        items.append({"ty": "st", "nm": "stroke_" + DARK.get(shape.stroke, ("accent",))[0],
                      "c": prop(color_value(shape.stroke)), "o": prop(100),
                      "w": prop(shape.width), "lc": 2, "lj": 2, "ml": 4})
    items.append({"ty": "tr", **lottie_transform(0), "sk": prop(0), "sa": prop(0)})
    return {"ty": "gr", "nm": "Illustration shape", "it": items}


def write_lottie(out, title, layers):
    lottie_layers = []
    for i, (name, shapes, start) in enumerate(reversed(layers), 1):
        lottie_layers.append({
            "ddd": 0, "ind": i, "ty": 4, "nm": name, "sr": 1, "ks": lottie_transform(start), "ao": 0,
            "shapes": [lottie_shape_group(s) for s in reversed(shapes)], "ip": 0, "op": 64, "st": 0, "bm": 0,
        })
    animation = {"v": "5.7.4", "fr": 60, "ip": 0, "op": 64, "w": WIDTH, "h": HEIGHT,
                 "nm": "QuietBox · " + title, "ddd": 0, "assets": [], "layers": lottie_layers}
    out.write_text(json.dumps(animation, ensure_ascii=False, separators=(",", ":")) + "\n", encoding="utf-8")


def export_sources():
    drawable = ROOT / "app/src/main/res/drawable"
    raw = ROOT / "app/src/main/res/raw"
    svg_dir = HERE / "SVG"
    svg_dir.mkdir(exist_ok=True)
    color_roles = "\n".join(f'    <color name="qb_art_dark_{name}">{color}</color>'
                            for name, color in DARK.values())
    (ROOT / "app/src/main/res/values/quietbox_artwork.xml").write_text(
        '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n' + color_roles + '\n</resources>\n', encoding="utf-8"
    )
    for slug, title, make, resource, animation in SCENES:
        layers = make()
        svg = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {WIDTH} {HEIGHT}" role="img">',
               f"<title>{escape(title)}</title>", *svg_shapes(layers), "</svg>"]
        (svg_dir / f"{slug}.svg").write_text("\n".join(svg) + "\n", encoding="utf-8")
        for dark in (False, True):
            vector = ['<?xml version="1.0" encoding="utf-8"?>',
                      f'<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="{DRAWABLE_WIDTH_DP}dp"',
                      f'    android:height="{DRAWABLE_HEIGHT_DP}dp" android:viewportWidth="{WIDTH}" android:viewportHeight="{HEIGHT}">',
                      *vector_shapes(layers, dark), "</vector>"]
            suffix = "_dark" if dark else ""
            (drawable / f"{resource}{suffix}.xml").write_text("\n".join(vector) + "\n", encoding="utf-8")
        if animation:
            write_lottie(raw / f"{animation}.json", title, layers)


def export_contact_sheets():
    from PIL import Image, ImageDraw, ImageFont

    out = HERE.parent / "Previews"
    out.mkdir(exist_ok=True)
    font_dir = Path("/usr/share/fonts/truetype/dejavu")
    title_font = ImageFont.truetype(str(font_dir / "DejaVuSans-Bold.ttf"), 35)
    name_font = ImageFont.truetype(str(font_dir / "DejaVuSans.ttf"), 17)
    roomy = (1440, 792)
    with tempfile.TemporaryDirectory() as tmp:
        staged = Path(tmp)
        for dark in (False, True):
            for slug, title, make, *_ in SCENES:
                svg_file = staged / f"{slug}.svg"
                svg_file.write_text(
                    f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {WIDTH} {HEIGHT}">'
                    + "\n".join(svg_shapes(make(), dark)) + "</svg>", encoding="utf-8"
                )
                subprocess.run(["inkscape", str(svg_file), "--export-width=492",
                                f"--export-filename={staged / f'{slug}.png'}"], check=True)

            colors = ("#0E1312", "#171E1C", "#36423F", "#EDF2F0") if dark else ("#F7F7F4", "#FFFFFF", "#D5DAD4", "#141A18")
            bg, pane, border, ink = colors
            image = Image.new("RGB", roomy, bg)
            draw = ImageDraw.Draw(image)
            draw.text((40, 32), "QuietBox illustrations", font=title_font, fill=ink)
            draw.text((42, 79), "Product scenarios  /  " + ("dark surfaces" if dark else "light surfaces"),
                      font=name_font, fill=ink)
            for number, (slug, title, *_rest) in enumerate(SCENES):
                col, row = number % 5, number // 5
                x, y = 40 + col * 274, 122 + row * 321
                draw.rounded_rectangle((x, y, x + 263, y + 286), radius=20, fill=pane, outline=border, width=1)
                with Image.open(staged / f"{slug}.png") as glyph:
                    fitted = glyph.convert("RGBA").resize((246, 169), Image.Resampling.LANCZOS)
                image.paste(fitted, (x + 8, y + 57), fitted)
                draw.text((x + 17, y + 252), f"{number + 1:02}   {title}", font=name_font, fill=ink)
            suffix = "-Dark" if dark else ""
            image.save(out / f"Illustrations-Grid{suffix}.png", optimize=True)


if __name__ == "__main__":
    export_sources()
    export_contact_sheets()
