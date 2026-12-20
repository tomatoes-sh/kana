"""Generates Kana v4.0.0 Safe-Zone Compliant Close-Up Sunny Yuzu-Amber Hachi App Icons (4x Lanczos).

Outputs:
- app/src/main/ic_launcher-playstore.png (512x512 opaque full-bleed square, zero pre-baked mask)
- app/src/main/res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher.png
- app/src/main/res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher_round.png
- app/src/main/res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher_foreground.png (r <= 31dp safe zone!)
"""
from __future__ import annotations

import math
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
RES_DIR = ROOT / "app" / "src" / "main" / "res"
PLAYSTORE_PATH = ROOT / "app" / "src" / "main" / "ic_launcher-playstore.png"

MIPMAP_SIZES = {
    "mdpi": (48, 108),
    "hdpi": (72, 162),
    "xhdpi": (96, 216),
    "xxhdpi": (144, 324),
    "xxxhdpi": (192, 432),
}


def hex_rgba(h: str, a: int = 255) -> tuple[int, int, int, int]:
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def rounded_polygon(pts: list[tuple[float, float]], radius: float, steps: int = 10) -> list[tuple[float, float]]:
    n = len(pts)
    out: list[tuple[float, float]] = []
    for i in range(n):
        p0 = pts[(i - 1) % n]
        p1 = pts[i]
        p2 = pts[(i + 1) % n]
        v1 = (p0[0] - p1[0], p0[1] - p1[1])
        v2 = (p2[0] - p1[0], p2[1] - p1[1])
        l1 = math.hypot(*v1) or 1.0
        l2 = math.hypot(*v2) or 1.0
        r = min(radius, l1 * 0.42, l2 * 0.42)
        a = (p1[0] + v1[0] / l1 * r, p1[1] + v1[1] / l1 * r)
        b = (p1[0] + v2[0] / l2 * r, p1[1] + v2[1] / l2 * r)
        for s in range(steps + 1):
            t = s / steps
            mt = 1.0 - t
            x = mt * mt * a[0] + 2 * mt * t * p1[0] + t * t * b[0]
            y = mt * mt * a[1] + 2 * mt * t * p1[1] + t * t * b[1]
            out.append((x, y))
    return out


def draw_hachi_canvas(size: int, include_bg: bool, face_scale: float = 0.70, y_offset: float = 1.5) -> Image.Image:
    """Render Hachi at 4x supersampling on an RGBA canvas (100% opaque fills)."""
    ss = size * 4
    img = Image.new("RGBA", (ss, ss), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)

    cx = ss * 0.5
    cy = ss * 0.5 + (y_offset / 108.0) * ss
    unit = (ss / 108.0) * face_scale

    def pt(x: float, y: float) -> tuple[float, float]:
        return (cx + (x - 54.0) * unit, cy + (y - 54.0) * unit)

    def box(x: float, y: float, w: float, h: float) -> list[float]:
        px, py = pt(x, y)
        return [px - w * 0.5 * unit, py - h * 0.5 * unit, px + w * 0.5 * unit, py + h * 0.5 * unit]

    if include_bg:
        draw.rectangle([0, 0, ss, ss], fill=hex_rgba("#EE9C00"))
        draw.ellipse([ss * 0.06, ss * 0.06, ss * 0.94, ss * 0.94], fill=hex_rgba("#F7AA00"))

    ear_l_lip = rounded_polygon([pt(28, 51), pt(23, 22), pt(48, 35)], 4.5 * unit)
    ear_r_lip = rounded_polygon([pt(80, 51), pt(85, 22), pt(60, 35)], 4.5 * unit)
    ear_l_outer = rounded_polygon([pt(28, 49), pt(23, 20), pt(48, 33)], 4.5 * unit)
    ear_l_inner = rounded_polygon([pt(31, 45), pt(28, 27), pt(43, 35)], 2.6 * unit)
    ear_r_outer = rounded_polygon([pt(80, 49), pt(85, 20), pt(60, 33)], 4.5 * unit)
    ear_r_inner = rounded_polygon([pt(77, 45), pt(80, 27), pt(65, 35)], 2.6 * unit)

    draw.polygon(ear_l_lip, fill=hex_rgba("#D48500"))
    draw.polygon(ear_r_lip, fill=hex_rgba("#D48500"))
    draw.polygon(ear_l_outer, fill=hex_rgba("#FFB800"))
    draw.polygon(ear_l_inner, fill=hex_rgba("#FF9E7D"))
    draw.polygon(ear_r_outer, fill=hex_rgba("#FFB800"))
    draw.polygon(ear_r_inner, fill=hex_rgba("#FF9E7D"))

    draw.ellipse(box(54, 59.5, 68, 58), fill=hex_rgba("#D48500"))
    draw.ellipse(box(54, 56.5, 68, 57), fill=hex_rgba("#FFB800"))
    draw.ellipse(box(54, 36.2, 34, 10.5), fill=hex_rgba("#FFD24D"))

    draw.ellipse(box(41.5, 67.5, 30, 22), fill=hex_rgba("#FFF6DC"))
    draw.ellipse(box(66.5, 67.5, 30, 22), fill=hex_rgba("#FFF6DC"))
    draw.ellipse(box(54.0, 68.5, 36, 23), fill=hex_rgba("#FFF6DC"))

    draw.ellipse(box(33.2, 64.2, 9.4, 5.8), fill=hex_rgba("#FFB09E"))
    draw.ellipse(box(74.8, 64.2, 9.4, 5.8), fill=hex_rgba("#FFB09E"))

    draw.ellipse(box(42.0, 42.5, 8.8, 5.0), fill=hex_rgba("#FFF6DC"))
    draw.ellipse(box(66.0, 42.5, 8.8, 5.0), fill=hex_rgba("#FFF6DC"))

    for ex in (40.5, 67.5):
        draw.ellipse(box(ex, 54.0, 14.4, 15.8), fill=hex_rgba("#FFFFFF"))
        draw.ellipse(box(ex, 54.4, 9.8, 10.8), fill=hex_rgba("#1E1714"))
        draw.ellipse(box(ex - 2.3, 51.4, 3.8, 3.8), fill=hex_rgba("#FFFFFF"))
        draw.ellipse(box(ex + 2.4, 56.8, 1.8, 1.8), fill=hex_rgba("#FFF4E0"))

    draw.ellipse(box(54.0, 61.4, 8.4, 5.8), fill=hex_rgba("#261915"))
    draw.ellipse(box(52.7, 60.1, 2.7, 1.5), fill=hex_rgba("#6E5A52"))

    smile_pts = rounded_polygon([pt(45.2, 66.5), pt(62.8, 66.5), pt(54.0, 75.2)], 3.8 * unit)
    draw.polygon(smile_pts, fill=hex_rgba("#3D1C17"))
    draw.ellipse(box(54.0, 71.8, 10.0, 5.0), fill=hex_rgba("#FF7A7A"))

    return img.resize((size, size), Image.Resampling.LANCZOS)


def apply_rounded_rect_mask(img: Image.Image, radius_ratio: float = 0.22) -> Image.Image:
    size = img.size[0]
    mask = Image.new("L", (size, size), 0)
    md = ImageDraw.Draw(mask)
    r = int(round(size * radius_ratio))
    md.rounded_rectangle([0, 0, size - 1, size - 1], radius=r, fill=255)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(img, (0, 0), mask)
    return out


def apply_circle_mask(img: Image.Image) -> Image.Image:
    size = img.size[0]
    mask = Image.new("L", (size, size), 0)
    md = ImageDraw.Draw(mask)
    md.ellipse([0, 0, size - 1, size - 1], fill=255)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(img, (0, 0), mask)
    return out


def verify_safe_zone(face_scale: float, y_offset: float) -> None:
    ear_dx = (23.0 - 54.0) * face_scale
    ear_dy = (20.0 - 54.0) * face_scale + y_offset
    ear_r = math.hypot(ear_dx, ear_dy)
    chin_dy = (59.5 + 29.0 - 54.0) * face_scale + y_offset
    assert ear_r <= 32.5, f"Adaptive safe-zone FAIL: ear_r={ear_r:.2f}dp > 32.5dp"
    assert chin_dy <= 32.5, f"Adaptive safe-zone FAIL: chin_dy={chin_dy:.2f}dp > 32.5dp"
    print(f"Verified Adaptive Icon safe-zone: ear_r={ear_r:.2f}dp <= 32.5dp, chin_dy={chin_dy:.2f}dp <= 32.5dp")


def main() -> None:
    verify_safe_zone(face_scale=0.70, y_offset=1.5)

    # 1. Play Store 512x512 full-bleed opaque square (zero pre-baked corner mask)
    playstore = draw_hachi_canvas(512, include_bg=True, face_scale=1.10, y_offset=2.0)
    playstore.convert("RGB").save(PLAYSTORE_PATH, "PNG", optimize=True)
    print(f"Built {PLAYSTORE_PATH.relative_to(ROOT)} (512x512 opaque)")

    # 2. All mipmap densities
    for density, (legacy_px, fg_px) in MIPMAP_SIZES.items():
        d_dir = RES_DIR / f"mipmap-{density}"
        d_dir.mkdir(parents=True, exist_ok=True)

        full_legacy = draw_hachi_canvas(legacy_px, include_bg=True, face_scale=1.04, y_offset=2.0)
        apply_rounded_rect_mask(full_legacy, 0.22).save(d_dir / "ic_launcher.png", "PNG", optimize=True)
        apply_circle_mask(full_legacy).save(d_dir / "ic_launcher_round.png", "PNG", optimize=True)

        # Safe-zone compliant foreground matching ic_launcher_foreground.xml 1:1 (Android 12+ Splash safe!)
        fg_only = draw_hachi_canvas(fg_px, include_bg=False, face_scale=0.70, y_offset=1.5)
        fg_only.save(d_dir / "ic_launcher_foreground.png", "PNG", optimize=True)
        print(f"Built mipmap-{density} ({legacy_px}px legacy, {fg_px}px safe-zone foreground)")


if __name__ == "__main__":
    main()
