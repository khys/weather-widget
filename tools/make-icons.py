#!/usr/bin/env python3
"""傘と服装 launcher icons: blue open umbrella + navy shaft/J handle on white.

All ink stays inside the adaptive-icon safe circle (radius 33 of the 108
canvas, centre 54,54); the farthest point is the handle bottom, ~31 units
from centre. Generates adaptive foreground PNGs, legacy mipmap PNGs and a
masked preview under preview/.
Run: python3 tools/make-icons.py
"""
import math
import os
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
RES = os.path.join(ROOT, "app/src/main/res")
NAVY = (0x23, 0x2F, 0x3E, 255)
BLUE = (0x2E, 0x7F, 0xC2, 255)
WHITE = (255, 255, 255, 255)
SS = 8


def draw_umbrella(size):
    """Umbrella glyph on transparent ground, coordinates in a 108 canvas."""
    img = Image.new("RGBA", (size * SS, size * SS), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    s = size * SS / 108.0

    def pt(x, y):
        # scale 1.15 about centre: farthest ink ~31 of 33 safe radius
        return ((54 + (x - 54) * 1.15) * s, (54 + (y - 54) * 1.15) * s)

    # Canopy: half-disc-ish dome from (30,56) to (78,56), apex (54,30),
    # scalloped lower edge.
    pts = []
    for deg in range(180, -1, -4):
        rad = math.radians(deg)
        pts.append(pt(54 + 24 * math.cos(rad), 56 - 26 * math.sin(rad)))
    # scallops back along the bottom (3 arcs)
    for cx in (70, 54, 38):
        for deg in range(0, 181, 15):
            rad = math.radians(deg)
            pts.append(pt(cx + 8 * math.cos(rad), 56 - 4.5 * math.sin(rad)))
    d.polygon(pts, fill=BLUE)
    # Ribs
    for ex in (38, 70):
        d.line([pt(54, 36), pt(ex, 54)], fill=WHITE, width=max(1, round(2 * s)))
    # Tip, shaft, J handle
    d.line([pt(54, 26), pt(54, 32)], fill=NAVY, width=max(1, round(3.5 * s)))
    d.line([pt(54, 52), pt(54, 76)], fill=NAVY, width=max(1, round(4 * s)))
    # J hook: arc centred (48.5,76) r5.5 from angle 0..180 (lower half)
    hook = []
    for deg in range(0, 181, 10):
        rad = math.radians(deg)
        hook.append(pt(48.5 + 5.5 * math.cos(rad), 76 + 5.5 * math.sin(rad)))
    d.line(hook, fill=NAVY, width=max(1, round(4 * s)), joint="curve")
    for jx, jy in [(54, 76), (43, 76)]:
        r = 2 * s
        cx, cy = pt(jx, jy)
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=NAVY)
    return img.resize((size, size), Image.LANCZOS)


def main():
    # Adaptive foreground per density (108dp canvas)
    for name, px in [("mdpi", 108), ("hdpi", 162), ("xhdpi", 216),
                     ("xxhdpi", 324), ("xxxhdpi", 432)]:
        out = os.path.join(RES, f"drawable-{name}")
        os.makedirs(out, exist_ok=True)
        draw_umbrella(px).save(os.path.join(out, "ic_launcher_foreground.png"))
    # Legacy launcher icons (white ground, glyph scaled to fit)
    for name, px in [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96),
                     ("xxhdpi", 144), ("xxxhdpi", 192)]:
        out = os.path.join(RES, f"mipmap-{name}")
        os.makedirs(out, exist_ok=True)
        img = Image.new("RGBA", (px, px), WHITE)
        glyph = draw_umbrella(px)
        img.alpha_composite(glyph)
        img.save(os.path.join(out, "ic_launcher.png"))
        # round variant
        mask = Image.new("L", (px * SS, px * SS), 0)
        ImageDraw.Draw(mask).ellipse([0, 0, px * SS, px * SS], fill=255)
        mask = mask.resize((px, px), Image.LANCZOS)
        rnd = Image.new("RGBA", (px, px), (0, 0, 0, 0))
        rnd.paste(img, (0, 0), mask)
        rnd.save(os.path.join(out, "ic_launcher_round.png"))
    # Masked preview: circle + squircle over the 432 foreground on white
    fg = draw_umbrella(432)
    base = Image.new("RGBA", (432, 432), WHITE)
    base.alpha_composite(fg)
    preview = Image.new("RGBA", (432 * 2 + 24, 432), (0xF7, 0xF8, 0xFA, 255))
    for i, squircle in enumerate([False, True]):
        mask = Image.new("L", (432 * SS, 432 * SS), 0)
        md = ImageDraw.Draw(mask)
        if squircle:
            md.rounded_rectangle([0, 0, 432 * SS, 432 * SS],
                                 radius=432 * SS * 0.28, fill=255)
        else:
            md.ellipse([0, 0, 432 * SS, 432 * SS], fill=255)
        mask = mask.resize((432, 432), Image.LANCZOS)
        tile = Image.new("RGBA", (432, 432), (0, 0, 0, 0))
        tile.paste(base, (0, 0), mask)
        preview.alpha_composite(tile, (i * (432 + 24), 0))
    os.makedirs(os.path.join(ROOT, "preview"), exist_ok=True)
    preview.save(os.path.join(ROOT, "preview/icon-mask-preview.png"))
    print("icons done; farthest ink ~31/33 safe radius")


if __name__ == "__main__":
    main()
