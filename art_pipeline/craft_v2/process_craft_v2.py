"""Studio-grade Japanese Craft v2 Asset Pipeline.

Features:
1. Auto-discovers raw Nano Banana outputs from `art_pipeline/craft_v2/raw/` AND
   the coordinator artifact directory (`C:\\Users\\gpart\\.gemini\\antigravity\\brain\\7c5c095f-3052-4442-b611-37334b0df60b`).
2. Extracts silky, halo-free transparent RGBA for all 29 isolated emblems, keepsakes,
   and launcher icon using:
     - Border-median local backdrop estimation
     - Border flood-fill + safe enclosed-arch hole punchout (Torii, bridge, loupe, crown)
     - 3-zone SciPy EDT trimap
     - Nearest definite-foreground inward color propagation (decontaminates white/gray edge bleed!)
     - Linear alpha unmixing + premultiplied-alpha Lanczos downsampling
3. Center-crops & resizes all 24 full-bleed craft illustrations to exact target resolutions.
4. Exports all 15 Android mipmap launcher PNGs cleanly inside the 66% safe circle.
5. Generates high-resolution Light (#F4F1EA / #FFFFFF) and True OLED Dark (#000000 / #1C1C1E)
   QC contact sheets PLUS a 2x2 showcase sheet inside the worker brain folder.

Usage:
  python process_craft_v2.py                     # process all found assets in manifest
  python process_craft_v2.py --only ill_hero_morning,ic3d_feat_kanji_block
  python process_craft_v2.py --extra-dir C:\\path\\to\\raws
"""

from __future__ import annotations

import argparse
import json
import shutil
from collections import deque
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont
from scipy import ndimage

from export_craft_mipmaps import export_all_mipmaps, resize_premultiplied

ROOT = Path(r"c:\Users\gpart\Downloads\antigravity\kana-app")
V2_DIR = ROOT / "art_pipeline" / "craft_v2"
RAW_DIR = V2_DIR / "raw"
DRAWABLE_DIR = ROOT / "app" / "src" / "main" / "res" / "drawable-nodpi"
LAUNCHER_FG_DST = ROOT / "app" / "src" / "main" / "res" / "mipmap-xxxhdpi" / "ic_launcher_foreground.png"
PROOF_DIR = ROOT / "art_pipeline" / "proofs"
MANIFEST_PATH = V2_DIR / "manifest_prompts.json"

DEFAULT_SEARCH_DIRS = [
    RAW_DIR,
    Path(r"C:\Users\gpart\.gemini\antigravity\brain\7c5c095f-3052-4442-b611-37334b0df60b"),
    Path(r"C:\Users\gpart\.gemini\antigravity\brain\37ec2317-5a85-478a-830d-d83b06ef6c13"),
]

SHOWCASE_OUT = Path(
    r"C:\Users\gpart\.gemini\antigravity\brain\37ec2317-5a85-478a-830d-d83b06ef6c13\craft_v2_showcase.png"
)

RAW_DIR.mkdir(parents=True, exist_ok=True)
PROOF_DIR.mkdir(parents=True, exist_ok=True)


def find_raw_asset(name: str, search_dirs: list[Path]) -> Path | None:
    candidates: list[Path] = []
    for d in search_dirs:
        if not d.exists():
            continue
        for ext in ("png", "jpg", "jpeg", "webp"):
            exact = d / f"{name}.{ext}"
            if exact.is_file():
                candidates.append(exact)
            candidates.extend(p for p in d.glob(f"{name}_*.{ext}") if p.is_file())
    if not candidates:
        return None
    # Prefer craft_v2/raw if same timestamp, otherwise newest mtime
    candidates.sort(key=lambda p: (p.stat().st_mtime, 1 if p.parent == RAW_DIR else 0), reverse=True)
    return candidates[0]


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
    return {"file": dst_path.name, "size": [tw, th], "mode": "full_bleed"}


def _estimate_backdrop_rgb(rgb: np.ndarray) -> tuple[np.ndarray, float]:
    """Robust median border color + border std estimate."""
    h, w, _ = rgb.shape
    strip = max(4, min(h, w) // 40)
    border_pixels = np.concatenate(
        [
            rgb[:strip, :, :].reshape(-1, 3),
            rgb[-strip:, :, :].reshape(-1, 3),
            rgb[:, :strip, :].reshape(-1, 3),
            rgb[:, -strip:, :].reshape(-1, 3),
        ],
        axis=0,
    )
    bg = np.median(border_pixels, axis=0)
    dists = np.linalg.norm(border_pixels - bg, axis=1)
    bg_mad = float(np.percentile(dists, 85))
    return bg.astype(np.float32), bg_mad


def extract_studio_rgba(
    src_path: Path,
    dst_path: Path,
    target_size: tuple[int, int],
    mode: str = "rgba_white",
    fill_ratio: float = 0.86,
    allow_interior_holes: bool = True,
) -> dict:
    """Studio-quality alpha extraction with trimap foreground color decontamination."""
    im = Image.open(src_path).convert("RGBA")
    arr = np.asarray(im, dtype=np.float32)
    h, w, _ = arr.shape
    rgb = arr[:, :, :3]

    # If the source already has real transparency (e.g., >10% transparent border), trust & refine it
    src_alpha = arr[:, :, 3]
    border_alpha = np.concatenate([src_alpha[0, :], src_alpha[-1, :], src_alpha[:, 0], src_alpha[:, -1]])
    if float(np.mean(border_alpha < 128)) > 0.50:
        out_rgba = im
        bg_rgb = np.array([0.0, 0.0, 0.0], dtype=np.float32)
    else:
        bg_rgb, bg_mad = _estimate_backdrop_rgb(rgb)
        bg_dist = np.linalg.norm(rgb - bg_rgb[None, None, :], axis=2)
        sat = np.max(rgb, axis=2) - np.min(rgb, axis=2)

        # Strict backdrop classifier tuned per white vs neutral mid-gray backdrop
        if mode == "rgba_white":
            # Pure white studio backdrop: high luminance, very low chroma, close to border median
            lum = 0.299 * rgb[:, :, 0] + 0.587 * rgb[:, :, 1] + 0.114 * rgb[:, :, 2]
            tol = max(24.0, min(42.0, bg_mad * 2.5 + 18.0))
            bg_cand = (bg_dist < tol) & (sat < 26.0) & (lum > 205.0)
        else:
            # Neutral mid-gray (#808080) backdrop: very tight color & chroma match so warm ceramic/stone rims stay 100% intact
            tol = max(11.0, min(22.0, bg_mad * 2.2 + 9.0))
            bg_cand = (bg_dist < tol) & (sat < 14.0)

        # Connected-component flood fill strictly from all 4 outer image borders
        labeled, _ = ndimage.label(bg_cand)
        border_labels = set(np.unique(labeled[0, :]))
        border_labels.update(np.unique(labeled[-1, :]))
        border_labels.update(np.unique(labeled[:, 0]))
        border_labels.update(np.unique(labeled[:, -1]))
        border_labels.discard(0)

        ext_bg = np.isin(labeled, list(border_labels))

        # Optionally punch out clean enclosed studio-backdrop arches (e.g., Torii arch, bridge arch, crown loop)
        if allow_interior_holes:
            tight_tol = max(14.0, bg_mad * 1.8 + 10.0)
            hole_cand = (bg_dist < tight_tol) & (sat < 16.0) & (~ext_bg)
            if mode == "rgba_white":
                lum = 0.299 * rgb[:, :, 0] + 0.587 * rgb[:, :, 1] + 0.114 * rgb[:, :, 2]
                hole_cand &= lum > 228.0
            h_lbl, h_cnt = ndimage.label(hole_cand)
            if h_cnt > 0:
                sizes = ndimage.sum(hole_cand, h_lbl, range(1, h_cnt + 1))
                # Only clear genuine studio-backdrop apertures (meaningful area, very flat uniform interior)
                min_hole = max(12, int(w * h * 0.0001))
                max_hole = int(w * h * 0.16)
                for idx_1, sz in enumerate(sizes, start=1):
                    if min_hole <= sz <= max_hole:
                        region = h_lbl == idx_1
                        # Verify flat studio color inside region
                        if float(np.std(bg_dist[region])) < 6.0:
                            ext_bg |= region

        fg_binary = ~ext_bg
        # Remove tiny isolated 1-4px dust specs outside main object
        fg_lbl, fg_cnt = ndimage.label(fg_binary)
        if fg_cnt > 1:
            fg_sizes = ndimage.sum(fg_binary, fg_lbl, range(1, fg_cnt + 1))
            max_fg = float(np.max(fg_sizes))
            keep_ids = [i for i, s in enumerate(fg_sizes, start=1) if s >= max(36.0, max_fg * 0.008)]
            fg_binary = np.isin(fg_lbl, keep_ids)
            ext_bg = ~fg_binary

        # 3-zone trimap around exact silhouette boundary
        dist_out = ndimage.distance_transform_edt(ext_bg)
        dist_in = ndimage.distance_transform_edt(fg_binary)

        def_bg = dist_out > 2.2
        def_fg = dist_in > 3.0
        unknown = (~def_bg) & (~def_fg)

        # Inward foreground color propagation: find nearest definite-FG pixel for every pixel
        # This mathematically eliminates white/gray halo bleed along the entire anti-aliased rim!
        if np.any(def_fg):
            _, nearest_idx = ndimage.distance_transform_edt(~def_fg, return_indices=True)
            fg_est = rgb[nearest_idx[0], nearest_idx[1]]
        else:
            fg_est = rgb.copy()

        # Solve optimal soft alpha inside transition band via linear color unmixing:
        # C = alpha * F_est + (1 - alpha) * B
        diff_fb = fg_est - bg_rgb[None, None, :]
        diff_cb = rgb - bg_rgb[None, None, :]
        denom = np.sum(diff_fb * diff_fb, axis=2) + 1e-3
        unmix_alpha = np.clip(np.sum(diff_cb * diff_fb, axis=2) / denom, 0.0, 1.0)

        # Smooth distance ramp to stabilize low-contrast edges
        signed_dist = dist_in - dist_out
        ramp_alpha = np.clip((signed_dist + 1.0) / 2.2, 0.0, 1.0)

        alpha = np.where(def_fg, 1.0, np.where(def_bg, 0.0, 0.65 * unmix_alpha + 0.35 * ramp_alpha))
        # Subtle sub-pixel feather on transition band only
        alpha_smooth = ndimage.gaussian_filter(alpha, sigma=0.55)
        alpha = np.where(def_fg, 1.0, np.where(def_bg, 0.0, alpha_smooth))
        alpha = np.where(alpha < 0.03, 0.0, np.where(alpha > 0.985, 1.0, alpha))

        # Decontaminate RGB along semi-transparent boundary (blend pure F_est so zero backdrop tint leaks!)
        out_rgb = np.where(def_fg[:, :, None], rgb, fg_est)
        out_rgba_arr = np.concatenate([out_rgb, (alpha * 255.0)[:, :, None]], axis=2)
        out_rgba = Image.fromarray(np.clip(np.round(out_rgba_arr), 0, 255).astype(np.uint8), mode="RGBA")

    # Tight crop to visible non-transparent subject bbox
    alpha_ch = np.asarray(out_rgba)[:, :, 3]
    ys, xs = np.where(alpha_ch > 14)
    if len(xs) > 0 and len(ys) > 0:
        x0, x1 = max(0, int(xs.min()) - 2), min(w, int(xs.max()) + 3)
        y0, y1 = max(0, int(ys.min()) - 2), min(h, int(ys.max()) + 3)
        cropped = out_rgba.crop((x0, y0, x1, y1))
    else:
        cropped = out_rgba

    cw, ch = cropped.size
    tw, th = target_size

    # For launcher_rgba, strictly guarantee subject stays inside 66% safe circle (diameter = 0.66 * tw)
    if mode == "launcher_rgba":
        max_diag = tw * 0.62
        cur_diag = (cw * cw + ch * ch) ** 0.5
        scale = max_diag / max(1.0, cur_diag)
    else:
        scale = min((tw * fill_ratio) / max(1, cw), (th * fill_ratio) / max(1, ch))

    nw = max(1, int(round(cw * scale)))
    nh = max(1, int(round(ch * scale)))

    # First supersample cleanly at 512 if target is smaller, then final premultiplied-alpha LANCZOS
    if tw < 512 and max(cw, ch) > 512:
        mid_scale = 512.0 / max(cw, ch)
        cropped = resize_premultiplied(cropped, (max(1, int(cw * mid_scale)), max(1, int(ch * mid_scale))))
    resized = resize_premultiplied(cropped, (nw, nh))

    canvas = Image.new("RGBA", (tw, th), (0, 0, 0, 0))
    canvas.paste(resized, ((tw - nw) // 2, (th - nh) // 2), resized)
    canvas.save(dst_path, "PNG", optimize=True)

    # Measure edge halo cleanliness metric
    final_a = np.asarray(canvas)[:, :, 3]
    edge_px = int(np.sum((final_a > 10) & (final_a < 245)))
    solid_px = int(np.sum(final_a >= 245))
    return {
        "file": dst_path.name,
        "size": [tw, th],
        "mode": mode,
        "bg_rgb": [round(float(v), 1) for v in bg_rgb],
        "solid_px": solid_px,
        "aa_edge_px": edge_px,
    }


def build_dual_contact_sheet(
    items: list[tuple[str, Path]],
    sheet_prefix: str,
    cols: int = 4,
    cell_w: int = 300,
    cell_h: int = 240,
) -> tuple[Path, Path]:
    pad = 16
    rows = max(1, (len(items) + cols - 1) // cols)
    sw = cols * cell_w + (cols + 1) * pad
    sh = rows * cell_h + (rows + 1) * pad + 56

    out_paths = []
    for mode, bg_hex, card_hex, ink_hex in [
        ("light", (244, 241, 234, 255), (255, 255, 255, 255), (20, 22, 28, 255)),
        ("dark", (0, 0, 0, 255), (28, 28, 30, 255), (245, 243, 238, 255)),
    ]:
        sheet = Image.new("RGBA", (sw, sh), bg_hex)
        draw = ImageDraw.Draw(sheet)
        draw.text((pad, 18), f"{sheet_prefix} ({mode.upper()}) - {len(items)} assets", fill=ink_hex)
        for i, (label, path) in enumerate(items):
            r = i // cols
            c = i % cols
            x = pad + c * (cell_w + pad)
            y = 56 + pad + r * (cell_h + pad)
            draw.rounded_rectangle([x, y, x + cell_w, y + cell_h], radius=16, fill=card_hex)
            if path.exists():
                img = Image.open(path).convert("RGBA")
                img.thumbnail((cell_w - 24, cell_h - 44), Image.Resampling.LANCZOS)
                ix = x + (cell_w - img.width) // 2
                iy = y + 10 + ((cell_h - 42) - img.height) // 2
                sheet.alpha_composite(img, (ix, iy))
            else:
                draw.text((x + 16, y + 90), "MISSING", fill=(217, 67, 52, 255))
            draw.text((x + 12, y + cell_h - 24), label, fill=ink_hex)
        out_p = PROOF_DIR / f"{sheet_prefix}_{mode}.png"
        sheet.convert("RGB").save(out_p, "PNG", optimize=True)
        out_paths.append(out_p)
    return out_paths[0], out_paths[1]


def build_showcase_2x2(out_path: Path = SHOWCASE_OUT) -> Path:
    """Build a crisp 2x2 showcase contact sheet for the Swarm UI timeline:
    Top-Left: Study Desk Heroes (Morning, Afternoon, Evening)
    Top-Right: Kintsugi Leech + Celebrations + Onboarding
    Bottom-Left: 6 Feature Emblems + Launcher Mark on Light/OLED Dark
    Bottom-Right: 12 Craft Milestone Keepsakes + Mastery Tokens
    """
    W, H = 1600, 1120
    canvas = Image.new("RGBA", (W, H), (244, 241, 234, 255))
    draw = ImageDraw.Draw(canvas)

    draw.text((28, 20), "Kana Craft v2 Art Direction: Warm Tactile Japanese Study World (Zero Animals)", fill=(20, 22, 28, 255))

    quads = [
        (24, 56, 764, 512, "1. Time-of-Day Study Desk Heroes (16:9)", (255, 255, 255, 255), (20, 22, 28, 255)),
        (812, 56, 764, 512, "2. Pedagogy, Kintsugi & Celebrations", (255, 255, 255, 255), (20, 22, 28, 255)),
        (24, 592, 764, 504, "3. Feature Emblems & Launcher Mark (OLED Dark Check)", (18, 18, 20, 255), (245, 243, 238, 255)),
        (812, 592, 764, 504, "4. Craft Milestone Keepsakes & Mastery Tokens", (255, 255, 255, 255), (20, 22, 28, 255)),
    ]
    for qx, qy, qw, qh, title, bg, fg in quads:
        draw.rounded_rectangle([qx, qy, qx + qw, qy + qh], radius=22, fill=bg)
        draw.text((qx + 20, qy + 14), title, fill=fg)

    def paste_grid(qx: int, qy: int, qw: int, qh: int, paths: list[tuple[str, Path]], cols: int, rows: int, label_fg):
        pad = 14
        top = 44
        cw = (qw - pad * (cols + 1)) // cols
        ch = (qh - top - pad * (rows + 1)) // rows
        for idx, (lbl, p) in enumerate(paths[: cols * rows]):
            r, c = divmod(idx, cols)
            x = qx + pad + c * (cw + pad)
            y = qy + top + pad + r * (ch + pad)
            if p.exists():
                im = Image.open(p).convert("RGBA")
                im.thumbnail((cw - 8, ch - 22), Image.Resampling.LANCZOS)
                canvas.alpha_composite(im, (x + (cw - im.width) // 2, y + (ch - 20 - im.height) // 2))
            draw.text((x + 4, y + ch - 18), lbl, fill=label_fg)

    # Quad 1: 3 Heroes + 1 Bookshop Banner
    paste_grid(
        24, 56, 764, 512,
        [
            ("Morning Desk", DRAWABLE_DIR / "ill_hero_morning.png"),
            ("Afternoon Desk", DRAWABLE_DIR / "ill_hero_afternoon.png"),
            ("Evening Desk", DRAWABLE_DIR / "ill_hero_evening.png"),
            ("Jinbocho Bookshop", DRAWABLE_DIR / "banner_ch_bookshop.png"),
        ],
        2, 2, (20, 22, 28, 255),
    )

    # Quad 2: Kintsugi Leech + Lookalike + Hanko Celebrate + Daruma Celebrate
    paste_grid(
        812, 56, 764, 512,
        [
            ("Kintsugi Leech", DRAWABLE_DIR / "ill_spot_leech.png"),
            ("Lookalike Tiles", DRAWABLE_DIR / "ill_onboard_1_lookalike.png"),
            ("Hanko & Tsuru", DRAWABLE_DIR / "ill_celebrate_koko.png"),
            ("Completed Daruma", DRAWABLE_DIR / "ill_celebrate_cast.png"),
        ],
        2, 2, (20, 22, 28, 255),
    )

    # Quad 3: 6 Feature Emblems + Launcher Icon + Launcher Legacy on OLED dark!
    paste_grid(
        24, 592, 764, 504,
        [
            ("Kanji Block", DRAWABLE_DIR / "ic3d_feat_kanji_block.png"),
            ("Grammar Bridge", DRAWABLE_DIR / "ic3d_feat_grammar_bridge.png"),
            ("Speed Watch", DRAWABLE_DIR / "ic3d_feat_speed_bell.png"),
            ("Deck Box", DRAWABLE_DIR / "ic3d_feat_deck_box.png"),
            ("Kintsugi Twin", DRAWABLE_DIR / "ic3d_feat_lookalike_mirror.png"),
            ("Suzu Bell", DRAWABLE_DIR / "ic3d_feat_audio_bell.png"),
            ("Launcher FG", LAUNCHER_FG_DST),
            ("Launcher Icon", ROOT / "app/src/main/res/mipmap-xxxhdpi/ic_launcher.png"),
        ],
        4, 2, (230, 228, 222, 255),
    )

    # Quad 4: 8 distinct craft keepsakes & mastery tokens
    paste_grid(
        812, 592, 764, 504,
        [
            ("First Hanko", DRAWABLE_DIR / "badge3d_first_hanko.png"),
            ("Chochin Lantern", DRAWABLE_DIR / "badge3d_streak_7.png"),
            ("Kintsugi Cup", DRAWABLE_DIR / "badge3d_leech_tamer.png"),
            ("Origami Tsuru", DRAWABLE_DIR / "badge3d_katakana_clear.png"),
            ("Momiji Maple", DRAWABLE_DIR / "badge3d_n4_n3_finisher.png"),
            ("Temari Ball", DRAWABLE_DIR / "badge3d_n2_finisher.png"),
            ("Jade Magatama", DRAWABLE_DIR / "rank3d_l5_jade.png"),
            ("N2 Aizome Wave", DRAWABLE_DIR / "rank3d_track_n2.png"),
        ],
        4, 2, (20, 22, 28, 255),
    )

    out_path.parent.mkdir(parents=True, exist_ok=True)
    canvas.convert("RGB").save(out_path, "PNG", optimize=True)
    return out_path


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--only", type=str, default="", help="Comma-separated asset names to process")
    parser.add_argument("--extra-dir", action="append", default=[], help="Extra directory to scan for raw images")
    parser.add_argument("--sheets", action="store_true", help="Build Light/Dark QC sheets and 2x2 showcase")
    args = parser.parse_args()

    manifest = json.loads(MANIFEST_PATH.read_text(encoding="utf-8"))
    assets = manifest["assets"]
    if args.only:
        wanted = {s.strip() for s in args.only.split(",") if s.strip()}
        assets = [a for a in assets if a["name"] in wanted]

    search_dirs = [Path(p) for p in args.extra_dir] + DEFAULT_SEARCH_DIRS

    processed = []
    missing = []
    launcher_updated = False

    for spec in assets:
        name = spec["name"]
        mode = spec["mode"]
        tw, th = spec["target_size"]
        src = find_raw_asset(name, search_dirs)
        if src is None:
            missing.append(name)
            continue

        # Archive raw into art_pipeline/craft_v2/raw/
        raw_copy = RAW_DIR / f"{name}{src.suffix.lower()}"
        if src.resolve() != raw_copy.resolve():
            shutil.copy2(src, raw_copy)

        if mode == "full_bleed":
            dst = DRAWABLE_DIR / f"{name}.png"
            info = process_full_bleed(raw_copy, dst, (tw, th))
        elif mode == "launcher_rgba":
            info = extract_studio_rgba(raw_copy, LAUNCHER_FG_DST, (tw, th), mode="launcher_rgba", allow_interior_holes=False)
            launcher_updated = True
        else:
            dst = DRAWABLE_DIR / f"{name}.png"
            # Allow enclosed studio holes on open-frame objects (bridge, loupe, torii, watch, suzu, ema, magatama, lantern bail, n4 ring)
            open_frame = any(
                k in name
                for k in (
                    "bridge", "speed_bell", "audio_bell", "loupe", "sniper", "sub_2s",
                    "hiragana_gate", "mature_100", "l5_jade", "streak_7", "track_n4",
                )
            )
            info = extract_studio_rgba(
                raw_copy,
                dst,
                (tw, th),
                mode=mode,
                fill_ratio=0.86,
                allow_interior_holes=open_frame,
            )
        processed.append(info)
        print("OK", info)

    if launcher_updated:
        mip_res = export_all_mipmaps(LAUNCHER_FG_DST)
        print("MIPMAPS:", mip_res["safe_circle"])

    print(f"SUMMARY: processed={len(processed)}/{len(assets)}, missing={len(missing)}")
    if missing:
        print("MISSING:", ", ".join(missing))

    if args.sheets:
        all_specs = manifest["assets"]
        scenes = [(s["name"], DRAWABLE_DIR / f"{s['name']}.png") for s in all_specs if s["mode"] == "full_bleed"]
        emblems = [
            (s["name"], LAUNCHER_FG_DST if s["mode"] == "launcher_rgba" else DRAWABLE_DIR / f"{s['name']}.png")
            for s in all_specs
            if s["mode"] != "full_bleed"
        ]
        # Also include all 8 chapter banners in a banner verification sheet
        banners = [
            (b, DRAWABLE_DIR / f"{b}.png")
            for b in [
                "banner_ch_conbini", "banner_ch_train", "banner_ch_shrine", "banner_ch_festival",
                "banner_ch_kissaten", "banner_ch_mountain", "banner_ch_izakaya", "banner_ch_bookshop",
            ]
        ]
        s_l, s_d = build_dual_contact_sheet(scenes, "craft_v2_01_scenes", cols=4, cell_w=320, cell_h=220)
        e_l, e_d = build_dual_contact_sheet(emblems, "craft_v2_02_emblems_keepsakes", cols=5, cell_w=240, cell_h=240)
        b_l, b_d = build_dual_contact_sheet(banners, "craft_v2_03_banners_all8", cols=4, cell_w=320, cell_h=210)
        sc = build_showcase_2x2()
        print("QC SHEETS:", s_l, s_d, e_l, e_d, b_l, b_d)
        print("SHOWCASE:", sc)


if __name__ == "__main__":
    main()
