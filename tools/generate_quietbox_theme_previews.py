#!/usr/bin/env python3
"""Render documentation-only QuietBox theme specimens. Requires Inkscape and Pillow."""
from functools import cache
from pathlib import Path
import re
import subprocess
from tempfile import TemporaryDirectory

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
DESIGN = ROOT / "Docs/DesignSystem"
ANDROID = ROOT / "app/src/main"
COLORS = dict(re.findall(r"val (\w+) = Color\(0xFF([0-9A-F]{6})\)", (
    ANDROID / "java/com/example/ui/theme/Color.kt"
).read_text()))
SCALE = 2


def token(name):
    return "#" + COLORS[name]


@cache
def font(family, size):
    return ImageFont.truetype(ANDROID / "res/font" / (family + ".ttf"), int(size * SCALE))


def rasterize(source, target):
    subprocess.run(["inkscape", str(source), f"--export-filename={target}", "--export-width=256"],
                   check=True, capture_output=True)
    with Image.open(target) as image:
        return image.convert("RGBA")


class Specimen:
    def __init__(self, dark, icons):
        if dark:
            names = ("ObsidianBg", "CharcoalCardSurface", "SlateSurfaceVariant", "DarkOutline",
                     "CrispOffWhiteInk", "MutedSilverInk", "LuminousMintPrimary", "DarkMintContainer",
                     "SoftLavenderIndigo", "DarkIndigoContainer", "WarmGoldSpam", "DarkSpamContainer")
        else:
            names = ("AlabasterBg", "PureCardSurface", "SoftMistSurface", "SubtleOutline", "CharcoalInk",
                     "MutedSlateInk", "ForestSlatePrimary", "MintContainer", "IndigoFocusSecondary",
                     "IndigoContainer", "SpamAmber", "SpamAmberContainer")
        (self.bg, self.surface, self.variant, self.outline, self.ink, self.muted,
         self.primary, self.container, self.focus, self.focus_bg, self.spam, self.spam_bg) = map(token, names)
        self.spam_label = self.spam if dark else token("DeepAmberInk")
        self.dark = dark
        self.icons = icons
        self.image = Image.new("RGBA", (1280 * SCALE, 960 * SCALE), self.bg)
        self.draw = ImageDraw.Draw(self.image)

    def rounded(self, box, radius, fill, outline=None):
        self.draw.rounded_rectangle(tuple(v * SCALE for v in box), radius * SCALE, fill, outline,
                                    width=SCALE if outline else 1)

    def text(self, x, y, label, size, color=None, weight=400, family="plus_jakarta_sans", anchor="lt"):
        self.draw.text((x * SCALE, y * SCALE), label, font=font(family, size),
                       fill=color or self.ink, anchor=anchor, stroke_width=int(weight >= 600))

    def icon(self, key, x, y, size, color):
        alpha = self.icons[key].getchannel("A").resize((size * SCALE, size * SCALE), Image.Resampling.LANCZOS)
        tile = Image.new("RGBA", alpha.size, color)
        tile.putalpha(alpha)
        self.image.alpha_composite(tile, (x * SCALE, y * SCALE))

    def chip(self, x, y, width, label, fill, color, icon=None):
        self.rounded((x, y, x + width, y + 38), 19, fill)
        if icon:
            self.icon(icon, x + 11, y + 9, 20, color)
        offset = 38 if icon else 14
        self.text(x + offset, y + 19, label, 15, color, 600, anchor="lm")

    def line(self, box, color, width=1):
        self.draw.line(tuple(v * SCALE for v in box), fill=color, width=width * SCALE)

    def phone(self, left, heading):
        self.rounded((left, 204, left + 554, 822), 34, self.surface, self.outline)
        self.text(left + 32, 233, heading, 31, weight=650, family="outfit")
        self.line((left + 24, 298, left + 530, 298), self.outline)

    def inbox(self):
        left = 56
        self.phone(left, "QuietBox")
        self.chip(454, 229, 124, "Cleanup", self.container, self.primary, "cleanup")
        self.rounded((87, 319, 579, 373), 27, self.variant)
        self.draw.ellipse((101*SCALE, 335*SCALE, 115*SCALE, 349*SCALE), outline=self.muted, width=2*SCALE)
        self.line((113, 347, 121, 354), self.muted, 2)
        self.text(132, 346, "Search conversations", 17, self.muted, anchor="lm")
        self.chip(87, 390, 55, "All", self.container, self.primary)
        self.chip(151, 390, 118, "Banking", self.variant, self.muted, "banking")
        self.chip(278, 390, 127, "Shopping", self.variant, self.muted, "shopping")
        self.chip(414, 390, 95, "Spam", self.spam_bg, self.spam_label, "spam")
        for index, (initial, title, excerpt, time, fill, color) in enumerate((
            ("M", "Mina Rahimi", "I have the address for tomorrow.", "09:42", self.container, self.primary),
            ("N", "Noor Books", "Your pickup order is ready.", "09:08", self.variant, self.muted),
            ("S", "Studio Group", "The notes are in the shared folder.", "Yesterday", self.focus_bg, self.focus)
        )):
            y = 450 + index * 91
            self.rounded((88, y, 144, y + 56), 28, fill)
            self.text(116, y + 28, initial, 22, color, 650, "outfit", "mm")
            self.text(163, y + 2, title, 19, weight=650)
            self.text(163, y + 31, excerpt, 16, self.muted)
            self.text(575, y + 3, time, 13, self.muted, 400, "jetbrains_mono", "rt")
            self.line((163, y + 73, 577, y + 73), self.outline)
        self.line((80, 731, 586, 731), self.outline)
        for index, (icon, label) in enumerate((("conversations", "Inbox"), ("contacts", "Contacts"),
                                               ("focus", "Focus"), ("insights", "Insights"))):
            x = 142 + index * 126
            if index == 0:
                self.rounded((x - 35, 746, x + 35, 783), 19, self.container)
            self.icon(icon, x - 13, 750, 26, self.primary if index == 0 else self.muted)
            self.text(x, 800, label, 14, self.ink if index == 0 else self.muted, 550, anchor="mm")

    def thread(self):
        self.phone(670, "Mina Rahimi")
        self.text(704, 273, "Text SMS", 16, self.muted)
        self.text(947, 339, "Today", 15, self.muted, 550, anchor="mm")
        self.rounded((705, 380, 1025, 486), 22, self.variant)
        self.text(728, 404, "I have the address for tomorrow.", 17, weight=550)
        self.text(728, 435, "Meet at the north entrance?", 17, self.ink)
        self.text(728, 468, "09:38", 12, self.muted, family="jetbrains_mono")
        self.rounded((858, 506, 1189, 590), 22, self.container)
        self.text(881, 529, "Yes, I’ll see you there.", 17, self.ink, 550)
        self.text(1167, 557, "09:42   Sent", 12, self.primary, family="jetbrains_mono", anchor="rt")
        self.rounded((705, 627, 939, 697), 21, self.variant)
        self.text(729, 649, "Perfect. See you soon!", 17, weight=500)
        self.line((696, 731, 1198, 731), self.outline)
        self.rounded((703, 751, 754, 802), 25, self.variant)
        self.text(728, 775, "+", 27, self.muted, 500, "outfit", "mm")
        self.rounded((765, 751, 1112, 802), 25, self.variant)
        self.text(785, 777, "Message", 17, self.muted, anchor="lm")
        self.rounded((1136, 751, 1189, 802), 25, self.container)
        self.line((1154, 777, 1172, 777), self.primary, 2)
        self.line((1164, 770, 1172, 777, 1164, 784), self.primary, 2)

    def render(self, output):
        lockup_name = "quietbox-lockup-dark.png" if self.dark else "quietbox-lockup.png"
        with Image.open(DESIGN / "Brand/Wordmark" / lockup_name) as wordmark:
            lockup = wordmark.convert("RGBA")
        lockup.thumbnail((221 * SCALE, 70 * SCALE), Image.Resampling.LANCZOS)
        self.image.alpha_composite(lockup, (1003 * SCALE, 58 * SCALE))
        title = "Dark theme" if self.dark else "Light theme"
        self.text(56, 61, title, 53, weight=650, family="outfit")
        self.text(59, 128, "Design specimen · Inbox and conversation", 19, self.muted)
        self.inbox()
        self.thread()
        self.line((56, 863, 1224, 863), self.outline)
        for index, (name, swatch) in enumerate((
            ("Messaging", self.primary), ("Focus", self.focus),
            ("Review", self.spam), ("Surface", self.variant)
        )):
            x = 59 + index * 172
            self.rounded((x, 888, x + 21, 909), 10, swatch, self.outline)
            self.text(x + 31, 899, name, 15, self.muted, 500, anchor="lm")
        self.text(1224, 899, "Synthetic content · Artwork preview", 14, self.muted, anchor="rm")
        self.image.convert("RGB").resize((1280, 960), Image.Resampling.LANCZOS).save(output, optimize=True)


def main():
    glyphs = ("cleanup", "banking", "shopping", "spam", "conversations", "contacts", "focus", "insights")
    with TemporaryDirectory(prefix="quietbox-specimens-") as directory:
        icons = {key: rasterize(DESIGN / "Icons/Features" / (key + ".svg"), Path(directory) / (key + ".png"))
                 for key in glyphs}
    for dark, label in [(False, "Light"), (True, "Dark")]:
        Specimen(dark, icons).render(DESIGN / "Previews" / (label + "-Theme-Preview.png"))


if __name__ == "__main__":
    main()
