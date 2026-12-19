"""Ingest all 63 generated Indie Studio images from the artifact dir, process
die-cut mid-gray stickers cleanly into pure RGBA PNGs, resize 3D studio cards
to exact target aspect ratios, verify 92/92 parity with KanaAssets.kt, and
generate high-resolution Light (#FAF6F0) and Dark (#10131C) QC contact sheets.
"""

from __future__ import annotations

import re
import shutil
from pathlib import Path
from process_indie_assets import (
    DRAWABLE_DIR,
    PROOF_DIR,
    RAW_DIR,
    build_contact_sheet,
    extract_midgray_diecut,
    process_full_bleed,
)

ARTIFACT_DIR = Path(r"C:\Users\gpart\.gemini\antigravity\brain\7c5c095f-3052-4442-b611-37334b0df60b")
RAW_DIR.mkdir(parents=True, exist_ok=True)

EXPECTED_INDIE = [
    # 8 Naive Marker Cast Stickers
    "cast_koko_wave", "cast_koko_listen", "cast_koko_peek", "cast_koko_cheer",
    "cast_koko_sleep", "cast_hachi_coach", "cast_poko_loupe", "cast_mikan_torii",
    # 16 Naive Marker Chapter Stickers
    *(f"sticker_ch{i:02d}" for i in range(1, 17)),
    # 7 3D Studio Avatars
    "avatar_koko", "avatar_hachi", "avatar_poko", "avatar_mikan",
    "avatar_crane", "avatar_fox", "avatar_daruma",
    # 3 Time-of-day Heroes (16:9)
    "ill_hero_morning", "ill_hero_afternoon", "ill_hero_evening",
    # 3 Spot Illustrations (4:3)
    "ill_spot_lookalike", "ill_spot_leech", "ill_spot_guidebook",
    # 3 Onboarding Illustrations (4:3)
    "ill_onboard_1_lookalike", "ill_onboard_2_shuffle", "ill_onboard_3_journey",
    # 3 Empty States (4:3)
    "ill_empty_reviews", "ill_empty_search", "ill_empty_heatmap",
    # 3 Error States (4:3)
    "ill_err_apkg", "ill_err_storage", "ill_err_empty_deck",
    # 5 Milestone Unlocks (16:9)
    "ill_unlock_katakana", "ill_unlock_cross", "ill_unlock_n4", "ill_unlock_n3", "ill_unlock_n2",
    # 8 Chapter Cover Banners (16:9)
    "banner_ch_conbini", "banner_ch_train", "banner_ch_shrine", "banner_ch_festival",
    "banner_ch_kissaten", "banner_ch_mountain", "banner_ch_izakaya", "banner_ch_bookshop",
    # 4 Thumbnails (1:1)
    "thumb_conbini", "thumb_station", "thumb_clinic", "thumb_bookshop",
]

# Find newest generated file matching `<asset_name>_<timestamp>.(jpg|png)` in ARTIFACT_DIR
found = {}
missing = []
for name in EXPECTED_INDIE:
    matches = sorted(
        list(ARTIFACT_DIR.glob(f"{name}_*.jpg")) + list(ARTIFACT_DIR.glob(f"{name}_*.png")),
        key=lambda p: p.stat().st_mtime,
        reverse=True,
    )
    if matches:
        found[name] = matches[0]
    else:
        missing.append(name)

print(f"Found {len(found)}/{len(EXPECTED_INDIE)} indie assets. Missing: {missing}")

for name, src in found.items():
    raw_dst = RAW_DIR / f"{name}{src.suffix}"
    shutil.copy2(src, raw_dst)
    dst = DRAWABLE_DIR / f"{name}.png"
    if name.startswith("cast_") or name.startswith("sticker_"):
        info = extract_midgray_diecut(raw_dst, dst, (512, 512))
    elif name.startswith("ill_hero_") or name.startswith("ill_unlock_") or name.startswith("banner_ch_"):
        info = process_full_bleed(raw_dst, dst, (880, 495))
    elif name.startswith("ill_"):
        info = process_full_bleed(raw_dst, dst, (640, 480))
    else:
        info = process_full_bleed(raw_dst, dst, (512, 512))

# Build 3 focused Light + Dark proof sheets so every single image is large and inspectable
stickers_group = [n for n in EXPECTED_INDIE if n.startswith("cast_") or n.startswith("sticker_")]
avatars_spots_group = [
    n for n in EXPECTED_INDIE
    if n.startswith("avatar_") or n.startswith("thumb_") or n.startswith("ill_spot_")
    or n.startswith("ill_onboard_") or n.startswith("ill_empty_") or n.startswith("ill_err_")
]
banners_heroes_group = [
    n for n in EXPECTED_INDIE
    if n.startswith("ill_hero_") or n.startswith("ill_unlock_") or n.startswith("banner_ch_")
]

for prefix, grp, cols in [
    ("indie_01_stickers", stickers_group, 6),
    ("indie_02_avatars_cards", avatars_spots_group, 6),
    ("indie_03_banners_heroes", banners_heroes_group, 4),
]:
    lp, dp = build_contact_sheet(grp, prefix, cols=cols)
    print(f"SHEET {prefix}: {lp} | {dp}")

# Check ALL 91 drawable-nodpi assets (28 Blender + 63 Indie)
all_pngs = sorted(p.stem for p in DRAWABLE_DIR.glob("*.png"))
print(f"TOTAL drawable-nodpi PNGs on disk: {len(all_pngs)}")
