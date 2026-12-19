"""Generate all Android mipmap densities for Cat 1 Adaptive & Legacy App Icons.

Reads mipmap-xxxhdpi/ic_launcher_foreground.png (432x432 RGBA rendered by Blender) and produces:
  - mipmap-{xxxhdpi,xxhdpi,xhdpi,hdpi,mdpi}/ic_launcher_foreground.png (432, 324, 216, 162, 108)
  - mipmap-{xxxhdpi,xxhdpi,xhdpi,hdpi,mdpi}/ic_launcher.png            (192, 144,  96,  72,  48)
  - mipmap-{xxxhdpi,xxhdpi,xhdpi,hdpi,mdpi}/ic_launcher_round.png      (192, 144,  96,  72,  48)
"""

from __future__ import annotations

import math
from pathlib import Path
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


def make_warm_bg(size: int) -> Image.Image:
    """Warm sunlit washi-cream studio backdrop matching @color/launcher_bg (#F7ECE0)."""
    img = Image.new("RGBA", (size, size), (247, 236, 224, 255))
    px = img.load()
    cx, cy = size * 0.44, size * 0.36
    max_d = size * 0.78
    for y in range(size):
        for x in range(size):
            d = min(1.0, math.hypot(x - cx, y - cy) / max_d)
            # Subtle sunlit center warmth fading gently into #EFE0CE at corners
            t = d * d
            r = int(253 * (1 - t) + 236 * t)
            g = int(246 * (1 - t) + 221 * t)
            b = int(236 * (1 - t) + 205 * t)
            px[x, y] = (r, g, b, 255)
    return img


def composite_legacy(fg_432: Image.Image, out_size: int, round_mask: bool) -> Image.Image:
    """Composite Koko foreground cleanly onto warm backdrop with soft ground shadow & crisp launcher mask."""
    # Render at 2x supersampling then Lanczos downsample for razor-sharp antialiased mask edges
    ss = out_size * 2
    bg = make_warm_bg(ss)

    # Crop central 72% of adaptive foreground (mirrors how Android crops 108dp -> 72dp legacy viewport!)
    w, h = fg_432.size
    crop_margin = int(w * 0.14)
    fg_crop = fg_432.crop((crop_margin, crop_margin, w - crop_margin, h - crop_margin))
    fg_scaled = fg_crop.resize((int(ss * 0.92), int(ss * 0.92)), Image.Resampling.LANCZOS)

    # Subtle soft warm contact drop shadow behind subject for tactile 3D lift
    alpha = fg_scaled.getchannel("A")
    shadow = Image.new("RGBA", fg_scaled.size, (85, 58, 38, 0))
    shadow.putalpha(alpha.point(lambda a: int(a * 0.22)))
    shadow = shadow.filter(ImageFilter.GaussianBlur(radius=max(2, ss // 48)))

    ox = (ss - fg_scaled.width) // 2
    oy = (ss - fg_scaled.height) // 2
    bg.alpha_composite(shadow, (ox, oy + max(2, ss // 42)))
    bg.alpha_composite(fg_scaled, (ox, oy))

    # Apply supersampled rounded-square or circular launcher mask
    mask = Image.new("L", (ss, ss), 0)
    draw = ImageDraw.Draw(mask)
    pad = max(2, int(ss * 0.04))
    if round_mask:
        draw.ellipse((pad, pad, ss - pad, ss - pad), fill=255)
    else:
        draw.rounded_rectangle((pad, pad, ss - pad, ss - pad), radius=int(ss * 0.22), fill=255)

    out = Image.new("RGBA", (ss, ss), (0, 0, 0, 0))
    out.paste(bg, (0, 0), mask)
    return out.resize((out_size, out_size), Image.Resampling.LANCZOS)


def main() -> None:
    if not FG_SRC.exists():
        raise FileNotFoundError(f"Missing Blender foreground render: {FG_SRC}")

    fg_432 = Image.open(FG_SRC).convert("RGBA")
    if fg_432.size != (432, 432):
        fg_432 = fg_432.resize((432, 432), Image.Resampling.LANCZOS)
        fg_432.save(FG_SRC, "PNG")

    written = []
    for bucket, sz in FG_DENSITIES.items():
        d = RES_DIR / bucket
        d.mkdir(parents=True, exist_ok=True)
        dst = d / "ic_launcher_foreground.png"
        if bucket != "mipmap-xxxhdpi":
            fg_432.resize((sz, sz), Image.Resampling.LANCZOS).save(dst, "PNG")
        written.append(f"{bucket}/ic_launcher_foreground.png ({sz}x{sz})")

    for bucket, sz in LEGACY_DENSITIES.items():
        d = RES_DIR / bucket
        d.mkdir(parents=True, exist_ok=True)
        sq = composite_legacy(fg_432, sz, round_mask=False)
        sq.save(d / "ic_launcher.png", "PNG")
        rd = composite_legacy(fg_432, sz, round_mask=True)
        rd.save(d / "ic_launcher_round.png", "PNG")
        written.append(f"{bucket}/ic_launcher*.png ({sz}x{sz})")

    print(f"Exported mipmaps cleanly ({len(written)} entries):")
    for w in written:
        print("  -", w)


if __name__ == "__main__":
    main()
