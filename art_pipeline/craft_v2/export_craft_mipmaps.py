"""Generate all 15 Android mipmap densities for the Japanese craft porcelain + hanko launcher icon.

Reads `app/src/main/res/mipmap-xxxhdpi/ic_launcher_foreground.png` (432x432 clean RGBA) and produces:
  - mipmap-{xxxhdpi,xxhdpi,xhdpi,hdpi,mdpi}/ic_launcher_foreground.png (432, 324, 216, 162, 108)
  - mipmap-{xxxhdpi,xxhdpi,xhdpi,hdpi,mdpi}/ic_launcher.png            (192, 144,  96,  72,  48)
  - mipmap-{xxxhdpi,xxhdpi,xhdpi,hdpi,mdpi}/ic_launcher_round.png      (192, 144,  96,  72,  48)
"""

from __future__ import annotations

import math
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

RES_DIR = Path(r"c:\Users\gpart\Downloads\antigravity\kana-app\app\src\main\res")
FG_SRC = RES_DIR / "mipmap-xxxhdpi" / "ic_launcher_foreground.png"

FG_DENSITIES = {
    "mipmap-xxxhdpi": 432,
    "mipmap-xxhdpi": 324,
    "mipmap-xhdpi": 216,
    "mipmap-hdpi": 162,
    "mipmap-mdpi": 108,
}

LEGACY_DENSITIES = {
    "mipmap-xxxhdpi": 192,
    "mipmap-xxhdpi": 144,
    "mipmap-xhdpi": 96,
    "mipmap-hdpi": 72,
    "mipmap-mdpi": 48,
}


def resize_premultiplied(img: Image.Image, size: tuple[int, int]) -> Image.Image:
    """Premultiplied-alpha LANCZOS resize to eliminate edge color bleed."""
    rgba = np.asarray(img.convert("RGBA"), dtype=np.float32)
    a = rgba[:, :, 3:4] / 255.0
    pm = np.concatenate([rgba[:, :, :3] * a, rgba[:, :, 3:4]], axis=2)
    pm_img = Image.fromarray(np.clip(np.round(pm), 0, 255).astype(np.uint8), mode="RGBA")
    resized_pm = np.asarray(pm_img.resize(size, Image.Resampling.LANCZOS), dtype=np.float32)
    ra = resized_pm[:, :, 3:4] / 255.0
    safe_a = np.where(ra > 1e-4, ra, 1.0)
    rgb = np.where(ra > 1e-4, resized_pm[:, :, :3] / safe_a, 0.0)
    out = np.concatenate([rgb, resized_pm[:, :, 3:4]], axis=2)
    return Image.fromarray(np.clip(np.round(out), 0, 255).astype(np.uint8), mode="RGBA")


def make_warm_washi_bg(size: int) -> Image.Image:
    """Warm sunlit washi-cream studio backdrop matching @color/launcher_bg (#F7ECE0)."""
    yy, xx = np.mgrid[0:size, 0:size].astype(np.float32)
    cx, cy = size * 0.44, size * 0.36
    max_d = size * 0.78
    d = np.clip(np.hypot(xx - cx, yy - cy) / max_d, 0.0, 1.0)
    t = d * d
    r = 253.0 * (1.0 - t) + 236.0 * t
    g = 246.0 * (1.0 - t) + 221.0 * t
    b = 236.0 * (1.0 - t) + 205.0 * t
    a = np.full_like(r, 255.0)
    arr = np.stack([r, g, b, a], axis=2)
    return Image.fromarray(np.clip(np.round(arr), 0, 255).astype(np.uint8), mode="RGBA")


def check_safe_circle(fg_432: Image.Image) -> dict:
    """Verify foreground pixels sit cleanly inside Android's 66% adaptive safe circle."""
    arr = np.asarray(fg_432.convert("RGBA"))
    h, w, _ = arr.shape
    alpha = arr[:, :, 3] > 24
    yy, xx = np.mgrid[0:h, 0:w]
    dist = np.hypot(xx - (w / 2.0), yy - (h / 2.0))
    safe_r = min(w, h) * 0.33  # 66% diameter = 33% radius
    outside_px = int(np.sum(alpha & (dist > safe_r)))
    total_px = max(1, int(np.sum(alpha)))
    max_r = float(np.max(dist[alpha])) / (min(w, h) / 2.0) if np.any(alpha) else 0.0
    return {
        "outside_safe_circle_px": outside_px,
        "max_radius_ratio": round(max_r, 3),
        "fg_pixels": total_px,
    }


def composite_legacy(fg_432: Image.Image, out_size: int, round_mask: bool) -> Image.Image:
    ss = out_size * 2
    bg = make_warm_washi_bg(ss)

    w, h = fg_432.size
    crop_margin = int(w * 0.14)
    fg_crop = fg_432.crop((crop_margin, crop_margin, w - crop_margin, h - crop_margin))
    fg_scaled = resize_premultiplied(fg_crop, (int(ss * 0.90), int(ss * 0.90)))

    alpha = fg_scaled.getchannel("A")
    shadow = Image.new("RGBA", fg_scaled.size, (85, 58, 38, 0))
    shadow.putalpha(alpha.point(lambda a: int(a * 0.20)))
    shadow = shadow.filter(ImageFilter.GaussianBlur(radius=max(2, ss // 48)))

    ox = (ss - fg_scaled.width) // 2
    oy = (ss - fg_scaled.height) // 2
    bg.alpha_composite(shadow, (ox, oy + max(2, ss // 42)))
    bg.alpha_composite(fg_scaled, (ox, oy))

    mask = Image.new("L", (ss, ss), 0)
    draw = ImageDraw.Draw(mask)
    pad = max(2, int(ss * 0.04))
    if round_mask:
        draw.ellipse((pad, pad, ss - pad, ss - pad), fill=255)
    else:
        draw.rounded_rectangle((pad, pad, ss - pad, ss - pad), radius=int(ss * 0.22), fill=255)

    out = Image.new("RGBA", (ss, ss), (0, 0, 0, 0))
    out.paste(bg, (0, 0), mask)
    return resize_premultiplied(out, (out_size, out_size))


def export_all_mipmaps(fg_source: Path = FG_SRC) -> dict:
    if not fg_source.exists():
        raise FileNotFoundError(f"Missing foreground icon source: {fg_source}")

    fg_432 = Image.open(fg_source).convert("RGBA")
    if fg_432.size != (432, 432):
        fg_432 = resize_premultiplied(fg_432, (432, 432))
    fg_432.save(FG_SRC, "PNG", optimize=True)

    safe_report = check_safe_circle(fg_432)

    written = []
    for bucket, sz in FG_DENSITIES.items():
        d = RES_DIR / bucket
        d.mkdir(parents=True, exist_ok=True)
        dst = d / "ic_launcher_foreground.png"
        if bucket != "mipmap-xxxhdpi":
            resize_premultiplied(fg_432, (sz, sz)).save(dst, "PNG", optimize=True)
        written.append(f"{bucket}/ic_launcher_foreground.png ({sz}x{sz})")

    for bucket, sz in LEGACY_DENSITIES.items():
        d = RES_DIR / bucket
        d.mkdir(parents=True, exist_ok=True)
        composite_legacy(fg_432, sz, round_mask=False).save(d / "ic_launcher.png", "PNG", optimize=True)
        composite_legacy(fg_432, sz, round_mask=True).save(d / "ic_launcher_round.png", "PNG", optimize=True)
        written.append(f"{bucket}/ic_launcher*.png ({sz}x{sz})")

    return {"written": written, "safe_circle": safe_report}


if __name__ == "__main__":
    res = export_all_mipmaps()
    print("MIPMAP EXPORT OK:", res["safe_circle"])
    for entry in res["written"]:
        print("  -", entry)
