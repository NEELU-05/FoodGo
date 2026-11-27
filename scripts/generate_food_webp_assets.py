#!/usr/bin/env python3
"""
Generate 26 compressed WebP culinary illustration drawables (480x320, < 50 KB)
in app/src/main/res/drawable-nodpi/ for FoodGo's offline-first FoodAssetRegistry.
"""

from __future__ import annotations

import math
from pathlib import Path
from PIL import Image, ImageDraw

OUT_DIR = Path("app/src/main/res/drawable-nodpi")
WIDTH = 480
HEIGHT = 320
WEBP_QUALITY = 80
MAX_BYTES = 51_200

# (filename, top_rgb, bottom_rgb, accent_rgb, motif_type)
CATEGORY_SPECS: list[tuple[str, tuple[int, int, int], tuple[int, int, int], tuple[int, int, int], str]] = [
    ("cat_biryani.webp", (230, 126, 34), (168, 67, 0), (255, 224, 130), "handi"),
    ("cat_bengali.webp", (211, 84, 0), (140, 45, 25), (255, 236, 179), "fish_thali"),
    ("cat_pizza.webp", (226, 55, 68), (165, 29, 42), (255, 213, 79), "pizza"),
    ("cat_chinese.webp", (198, 40, 40), (110, 20, 20), (255, 224, 130), "noodles"),
    ("cat_momos.webp", (245, 158, 11), (180, 83, 9), (255, 248, 225), "momos"),
    ("cat_north_indian.webp", (230, 81, 0), (156, 39, 6), (255, 224, 178), "curry_bowl"),
    ("cat_tandoor.webp", (191, 54, 12), (109, 25, 11), (255, 204, 128), "skewer"),
    ("cat_mughlai.webp", (142, 36, 170), (74, 20, 140), (255, 215, 64), "crown_bowl"),
    ("cat_south_indian.webp", (46, 125, 50), (27, 94, 32), (255, 241, 118), "dosa"),
    ("cat_burgers.webp", (239, 108, 0), (166, 62, 0), (255, 224, 130), "burger"),
    ("cat_fast_food.webp", (226, 55, 68), (194, 24, 91), (255, 235, 59), "fries"),
    ("cat_bakery.webp", (173, 20, 87), (106, 27, 77), (255, 228, 235), "cake"),
    ("cat_desserts.webp", (194, 24, 91), (123, 31, 162), (255, 240, 245), "cupcake"),
    ("cat_ice_cream.webp", (2, 136, 209), (1, 87, 155), (255, 243, 224), "cone"),
    ("cat_waffle.webp", (217, 119, 6), (146, 64, 14), (254, 243, 199), "waffle"),
    ("cat_beverages.webp", (0, 131, 143), (0, 77, 64), (224, 247, 250), "drink"),
    ("cat_thali.webp", (226, 55, 68), (183, 28, 28), (255, 248, 225), "thali"),
    ("cat_seafood.webp", (21, 101, 192), (13, 71, 161), (225, 245, 254), "fish"),
    ("cat_chaat.webp", (249, 168, 37), (230, 81, 0), (255, 253, 231), "chaat"),
    ("cat_snacks.webp", (244, 81, 30), (191, 54, 12), (255, 243, 224), "samosa"),
    ("cat_continental.webp", (55, 71, 79), (38, 50, 56), (255, 224, 130), "plate_fork"),
    ("cat_italian.webp", (56, 142, 60), (198, 40, 40), (255, 248, 225), "pasta"),
    ("cat_mexican.webp", (230, 81, 0), (46, 125, 50), (255, 235, 59), "taco"),
    ("cat_asian.webp", (216, 67, 21), (136, 14, 79), (255, 224, 178), "rice_bowl"),
    ("cat_combo.webp", (226, 55, 68), (230, 126, 34), (255, 255, 255), "combo"),
    ("food_placeholder.webp", (107, 101, 96), (62, 58, 55), (255, 243, 224), "placeholder"),
]


def lerp_color(c1: tuple[int, int, int], c2: tuple[int, int, int], t: float) -> tuple[int, int, int]:
    return (
        int(c1[0] + (c2[0] - c1[0]) * t),
        int(c1[1] + (c2[1] - c1[1]) * t),
        int(c1[2] + (c2[2] - c1[2]) * t),
    )


def draw_background(top: tuple[int, int, int], bottom: tuple[int, int, int]) -> Image.Image:
    img = Image.new("RGB", (WIDTH, HEIGHT))
    draw = ImageDraw.Draw(img)
    for y in range(HEIGHT):
        t = y / max(1, HEIGHT - 1)
        draw.line([(0, y), (WIDTH, y)], fill=lerp_color(top, bottom, t))
    # Decorative soft geometric arcs
    overlay = Image.new("RGBA", (WIDTH, HEIGHT), (0, 0, 0, 0))
    odraw = ImageDraw.Draw(overlay)
    odraw.ellipse((-60, -80, 220, 200), fill=(255, 255, 255, 24))
    odraw.ellipse((290, 130, 560, 400), fill=(255, 255, 255, 20))
    odraw.ellipse((140, 60, 340, 260), fill=(255, 255, 255, 36))
    return Image.alpha_composite(img.convert("RGBA"), overlay).convert("RGB")


def draw_motif(draw: ImageDraw.ImageDraw, motif: str, accent: tuple[int, int, int]) -> None:
    cx, cy = WIDTH // 2, HEIGHT // 2
    white = (255, 251, 247)
    dark = (44, 24, 16)
    warm_red = (226, 55, 68)
    gold = (255, 202, 40)
    green = (39, 174, 96)

    # Outer soft plate/badge ring
    draw.ellipse((cx - 98, cy - 98, cx + 98, cy + 98), outline=accent, width=4)

    if motif == "pizza":
        draw.polygon([(cx, cy - 72), (cx - 65, cy + 56), (cx + 65, cy + 56)], fill=gold, outline=white)
        draw.arc((cx - 72, cy + 32, cx + 72, cy + 72), 180, 360, fill=(211, 84, 0), width=14)
        for px, py in [(cx, cy - 18), (cx - 22, cy + 20), (cx + 22, cy + 22), (cx + 4, cy + 38)]:
            draw.ellipse((px - 10, py - 10, px + 10, py + 10), fill=warm_red)
    elif motif == "burger":
        draw.pieslice((cx - 64, cy - 64, cx + 64, cy + 4), 180, 360, fill=(245, 176, 65))
        draw.rounded_rectangle((cx - 68, cy - 16, cx + 68, cy - 4), radius=6, fill=green)
        draw.rounded_rectangle((cx - 66, cy - 2, cx + 66, cy + 18), radius=8, fill=(110, 44, 0))
        draw.rounded_rectangle((cx - 62, cy + 22, cx + 62, cy + 46), radius=12, fill=(245, 176, 65))
    elif motif == "momos":
        for ox, oy in [(-38, 12), (38, 12), (0, -24)]:
            draw.ellipse((cx + ox - 30, cy + oy - 24, cx + ox + 30, cy + oy + 24), fill=white, outline=accent, width=3)
            draw.arc((cx + ox - 16, cy + oy - 14, cx + ox + 16, cy + oy + 8), 200, 340, fill=(217, 119, 6), width=2)
    elif motif in ("handi", "curry_bowl", "crown_bowl", "rice_bowl"):
        draw.chord((cx - 68, cy - 22, cx + 68, cy + 68), 0, 180, fill=white, outline=accent, width=3)
        draw.rounded_rectangle((cx - 74, cy - 26, cx + 74, cy - 10), radius=8, fill=accent)
        for sx in (-26, 0, 26):
            draw.arc((cx + sx - 8, cy - 66, cx + sx + 8, cy - 32), 60, 300, fill=white, width=4)
    elif motif in ("thali", "fish_thali"):
        draw.ellipse((cx - 74, cy - 58, cx + 74, cy + 58), fill=white, outline=accent, width=4)
        for kx, ky, col in [(-34, -22, gold), (0, -28, warm_red), (34, -22, green), (-26, 18, accent), (26, 18, (230, 126, 34))]:
            draw.ellipse((cx + kx - 16, cy + ky - 16, cx + kx + 16, cy + ky + 16), fill=col)
    elif motif == "dosa":
        draw.polygon([(cx - 72, cy + 36), (cx + 72, cy - 36), (cx + 56, cy + 44)], fill=gold, outline=white)
        draw.ellipse((cx - 56, cy - 42, cx - 22, cy - 8), fill=white)
        draw.ellipse((cx - 14, cy - 52, cx + 20, cy - 18), fill=warm_red)
    elif motif in ("cake", "cupcake"):
        draw.rounded_rectangle((cx - 56, cy + 4, cx + 56, cy + 54), radius=8, fill=white)
        draw.rounded_rectangle((cx - 42, cy - 32, cx + 42, cy + 6), radius=8, fill=accent)
        draw.ellipse((cx - 10, cy - 54, cx + 10, cy - 34), fill=warm_red)
    elif motif == "cone":
        draw.polygon([(cx - 34, cy - 6), (cx + 34, cy - 6), (cx, cy + 72)], fill=(245, 176, 65))
        draw.ellipse((cx - 34, cy - 48, cx + 4, cy - 10), fill=white)
        draw.ellipse((cx - 4, cy - 48, cx + 34, cy - 10), fill=(255, 182, 193))
        draw.ellipse((cx - 20, cy - 72, cx + 20, cy - 32), fill=gold)
    elif motif == "waffle":
        draw.rounded_rectangle((cx - 54, cy - 54, cx + 54, cy + 54), radius=14, fill=gold, outline=white, width=3)
        for gx in range(cx - 36, cx + 37, 24):
            for gy in range(cy - 36, cy + 37, 24):
                draw.rounded_rectangle((gx - 8, gy - 8, gx + 8, gy + 8), radius=3, fill=(146, 64, 14))
    elif motif == "drink":
        draw.polygon([(cx - 34, cy - 34), (cx + 34, cy - 34), (cx + 24, cy + 58), (cx - 24, cy + 58)], fill=white)
        draw.line([(cx + 6, cy - 22), (cx + 32, cy - 68)], fill=gold, width=7)
        draw.ellipse((cx - 26, cy - 46, cx + 26, cy - 22), fill=accent)
    elif motif in ("noodles", "pasta"):
        draw.chord((cx - 64, cy - 12, cx + 64, cy + 64), 0, 180, fill=white)
        for sy in (-28, -18, -8):
            draw.arc((cx - 48, cy + sy - 20, cx + 48, cy + sy + 12), 180, 360, fill=gold, width=5)
        draw.line([(cx - 10, cy - 16), (cx + 58, cy - 64)], fill=accent, width=5)
        draw.line([(cx + 6, cy - 12), (cx + 68, cy - 50)], fill=accent, width=5)
    elif motif == "fries":
        for fx in (-32, -16, 0, 16, 32):
            draw.rounded_rectangle((cx + fx - 6, cy - 58, cx + fx + 6, cy + 12), radius=3, fill=gold)
        draw.polygon([(cx - 46, cy - 6), (cx + 46, cy - 6), (cx + 34, cy + 62), (cx - 34, cy + 62)], fill=white)
    elif motif == "fish":
        draw.ellipse((cx - 56, cy - 30, cx + 44, cy + 30), fill=white)
        draw.polygon([(cx + 36, cy), (cx + 74, cy - 28), (cx + 74, cy + 28)], fill=accent)
        draw.ellipse((cx - 36, cy - 10, cx - 24, cy + 2), fill=dark)
    elif motif == "skewer":
        draw.line([(cx - 66, cy + 52), (cx + 66, cy - 52)], fill=white, width=6)
        for t in (-32, 0, 32):
            draw.rounded_rectangle((cx + t - 16, cy - t - 16, cx + t + 16, cy - t + 16), radius=6, fill=accent)
    elif motif in ("chaat", "samosa", "taco"):
        draw.polygon([(cx, cy - 52), (cx - 56, cy + 44), (cx + 56, cy + 44)], fill=gold, outline=white)
        draw.ellipse((cx - 22, cy + 4, cx + 22, cy + 32), fill=green)
    elif motif == "combo":
        draw.rounded_rectangle((cx - 64, cy - 44, cx + 4, cy + 44), radius=12, fill=white)
        draw.ellipse((cx + 8, cy - 38, cx + 68, cy + 22), fill=gold)
        draw.rounded_rectangle((cx + 16, cy + 26, cx + 60, cy + 50), radius=8, fill=accent)
    else:
        # plate_fork / placeholder
        draw.ellipse((cx - 60, cy - 60, cx + 60, cy + 60), fill=white, outline=accent, width=4)
        draw.ellipse((cx - 36, cy - 36, cx + 36, cy + 36), outline=accent, width=3)


def main() -> None:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    generated = []
    for filename, top_rgb, bottom_rgb, accent_rgb, motif in CATEGORY_SPECS:
        img = draw_background(top_rgb, bottom_rgb)
        draw = ImageDraw.Draw(img)
        draw_motif(draw, motif, accent_rgb)
        out_file = OUT_DIR / filename
        img.save(out_file, format="WEBP", quality=WEBP_QUALITY, method=6)
        size = out_file.stat().st_size
        assert 0 < size < MAX_BYTES, f"{out_file} size {size} exceeds {MAX_BYTES}"
        generated.append((filename, size))

    max_size = max(s for _, s in generated)
    print(f"Generated {len(generated)} WebP drawables in {OUT_DIR} (max={max_size} bytes)")


if __name__ == "__main__":
    main()
