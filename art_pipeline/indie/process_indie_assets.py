"""Deterministic Indie Studio Asset Processor & Light/Dark QC Sheet Builder.

- For `marker_sticker` mode (`cast_*`, `sticker_ch*`):
  Takes a flat mid-gray (#808080) isolated naive 2D editorial cartoon that ALREADY has
  a tight warm off-white (#FAF6F0) die-cut sticker border, flood-fills exterior mid-gray
  pixels cleanly from all 4 image edges (never touching interior colors!), applies 1.4px
  antialiased alpha feathering at the exact outer edge of the warm off-white border,
  tight-crops with 6% studio margin, and saves crisp RGBA PNG.
- For `studio_3d` mode (`avatar_*`, `ill_*`, `banner_*`, `thumb_*`):
  Center-crops to exact target aspect ratio and resizes with LANCZOS to crisp target PNG.
- Builds Light (#FAF6F0) and Dark (#10131C) contact proof sheets for mandatory visual QC.
"""

from __future__ import annotations

import json
import os
import sys
from collections import deque
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(r"c:\Users\gpart\Downloads\antigravity\kana-app")
RAW_DIR = ROOT / "art_pipeline" / "indie" / "raw"
DRAWABLE_DIR = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
PROOF_DIR = ROOT / "art_pipeline" / "proofs"
PROOF_DIR.mkdir(parents=True, exist_ok=True)
DRAWABLE_DIR.mkdir(parents=True, exist_ok=True)


def extract_midgray_diecut(src_path: Path, dst_path: Path, target_size: tuple[int, int] = (512, 512)) -> dict:
    im = Image.open(src_path).convert("RGBA")
    w, h = im.size
    px = im.load()

    # Sample average background color from the 4 outer corners
    corners = []
    for cx, cy in [(4, 4), (w - 5, 4), (4, h - 5), (w - 5, h - 5)]:
        r, g, b, _ = px[cx, cy]
        corners.append((r, g, b))
    bg_r = sum(c[0] for c in corners) / 4.0
    bg_g = sum(c[1] for c in corners) / 4.0
    bg_b = sum(c[2] for c in corners) / 4.0

    def is_bg(r: int, g: int, b: int) -> bool:
        # Flat mid-gray (low saturation, close to sampled corner color)
        dr = r - bg_r
        dg = g - bg_g
        db = b - bg_b
        dist = (dr * dr + dg * dg + db * db) ** 0.5
        sat = max(r, g, b) - min(r, g, b)
        return dist < 44.0 and sat < 28

    visited = bytearray(w * h)
    q: deque[tuple[int, int]] = deque()

    # Seed from all 4 borders
    for x in range(w):
        for y in (0, h - 1):
            r, g, b, _ = px[x, y]
            if is_bg(r, g, b):
                idx = y * w + x
                if not visited[idx]:
                    visited[idx] = 1
                    q.append((x, y))
    for y in range(h):
        for x in (0, w - 1):
            r, g, b, _ = px[x, y]
            if is_bg(r, g, b):
                idx = y * w + x
                if not visited[idx]:
                    visited[idx] = 1
                    q.append((x, y))

    while q:
        x, y = q.popleft()
        for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if 0 <= nx < w and 0 <= ny < h:
                idx = ny * w + nx
                if not visited[idx]:
                    r, g, b, _ = px[nx, ny]
                    if is_bg(r, g, b):
                        visited[idx] = 1
                        q.append((nx, ny))

    # Build clean binary foreground mask (255 = sticker, 0 = exterior bg)
    mask = Image.new("L", (w, h), 255)
    mpx = mask.load()
    for y in range(h):
        row = y * w
        for x in range(w):
            if visited[row + x]:
                mpx[x, y] = 0

    # Erode 1px to shave off any gray anti-alias fringe on outer rim, then soften 0.8px
    mask = mask.filter(ImageFilter.MinFilter(3))
    mask = mask.filter(ImageFilter.GaussianBlur(radius=0.75))

    # Apply mask to image
    out = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    out.paste(im, (0, 0), mask)

    # Tight crop non-transparent bbox with 5% padding
    bbox = out.getbbox()
    if bbox:
        cropped = out.crop(bbox)
    else:
        cropped = out

    cw, ch = cropped.size
    tw, th = target_size
    pad_w = int(tw * 0.90)
    pad_h = int(th * 0.90)
    scale = min(pad_w / max(1, cw), pad_h / max(1, ch))
    nw = max(1, int(round(cw * scale)))
    nh = max(1, int(round(ch * scale)))
    resized = cropped.resize((nw, nh), Image.Resampling.LANCZOS)

    canvas = Image.new("RGBA", (tw, th), (0, 0, 0, 0))
    canvas.paste(resized, ((tw - nw) // 2, (th - nh) // 2), resized)
    canvas.save(dst_path, "PNG", optimize=True)
    return {"file": dst_path.name, "size": [tw, th], "bg_rgb": [round(bg_r), round(bg_g), round(bg_b)]}


def process_full_bleed(src_path: Path, dst_path: Path, target_size: tuple[int, int]) -> dict:
    im = Image.open(src_path).convert("RGB")
    tw, th = target_size
    target_ratio = tw / th
    w, h = im.size
    cur_ratio = w / h

    if cur_ratio > target_ratio:
        new_w = int(round(h * target_ratio))
        x0 = (w - new_w) // 2
        im = im.crop((x0, 0, x0 + new_w, h))
    elif cur_ratio < target_ratio:
        new_h = int(round(w / target_ratio))
        y0 = (h - new_h) // 2
        im = im.crop((0, y0, w, y0 + new_h))

    im = im.resize((tw, th), Image.Resampling.LANCZOS)
    im.save(dst_path, "PNG", optimize=True)
    return {"file": dst_path.name, "size": [tw, th]}


def build_contact_sheet(asset_names: list[str], sheet_prefix: str, cols: int = 4) -> tuple[Path, Path]:
    cell_w, cell_h = 280, 250
    pad = 16
    rows = max(1, (len(asset_names) + cols - 1) // cols)
    sw = cols * cell_w + (cols + 1) * pad
    sh = rows * cell_h + (rows + 1) * pad + 56

    paths = []
    for mode, bg_hex, card_hex, ink_hex in [
        ("light", (250, 246, 240, 255), (255, 255, 255, 255), (23, 26, 33, 255)),
        ("dark", (16, 19, 28, 255), (26, 32, 48, 255), (245, 242, 235, 255)),
    ]:
        sheet = Image.new("RGBA", (sw, sh), bg_hex)
        draw = ImageDraw.Draw(sheet)
        draw.text((pad, 16), f"{sheet_prefix} ({mode.upper()}) — {len(asset_names)} assets", fill=ink_hex)
        for i, name in enumerate(asset_names):
            r = i // cols
            c = i % cols
            x = pad + c * (cell_w + pad)
            y = 56 + pad + r * (cell_h + pad)
            draw.rounded_rectangle([x, y, x + cell_w, y + cell_h], radius=16, fill=card_hex)
            p = DRAWABLE_DIR / f"{name}.png"
            if p.exists():
                img = Image.open(p).convert("RGBA")
                img.thumbnail((cell_w - 24, cell_h - 46), Image.Resampling.LANCZOS)
                ix = x + (cell_w - img.width) // 2
                iy = y + 10 + ((cell_h - 44) - img.height) // 2
                sheet.alpha_composite(img, (ix, iy))
            else:
                draw.text((x + 16, y + 90), "MISSING", fill=(217, 67, 52, 255))
            draw.text((x + 12, y + cell_h - 24), name, fill=ink_hex)
        out_p = PROOF_DIR / f"{sheet_prefix}_{mode}.png"
        sheet.convert("RGB").save(out_p, "PNG", optimize=True)
        paths.append(out_p)
    return paths[0], paths[1]


if __name__ == "__main__":
    # Quick CLI: process all files currently in art_pipeline/indie/raw/
    raw_files = sorted(RAW_DIR.glob("*.png"))
    processed = []
    for rf in raw_files:
        stem = rf.stem
        dst = DRAWABLE_DIR / f"{stem}.png"
        if stem.startswith("cast_") or stem.startswith("sticker_"):
            info = extract_midgray_diecut(rf, dst, (512, 512))
        elif stem.startswith("ill_hero_") or stem.startswith("ill_unlock_") or stem.startswith("banner_ch_"):
            info = process_full_bleed(rf, dst, (880, 495))
        elif stem.startswith("ill_"):
            info = process_full_bleed(rf, dst, (640, 480))
        else:
            info = process_full_bleed(rf, dst, (512, 512))
        processed.append(stem)
        print("OK", info)
    if processed:
        l_path, d_path = build_contact_sheet(processed, "indie_qc", cols=min(4, max(1, len(processed))))
        print("PROOFS:", l_path, d_path)
