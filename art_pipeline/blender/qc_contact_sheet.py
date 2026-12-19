"""Build Light (#FAF6F0) and Dark (#10131C) QC proof contact sheets for all 29 Blender 3D PNGs.

Also runs automated dimension, pure-alpha, safe-zone, and border-clipping diagnostics!
"""

from __future__ import annotations

import json
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

RES_DIR = Path(r"c:\Users\gpart\Downloads\antigravity\kana-app\app\src\main\res")
NODPI = RES_DIR / "drawable-nodpi"
BRAIN_DIR = Path(r"C:\Users\gpart\.gemini\antigravity\brain\c030db44-40b2-4f6c-8105-f8e3c47e54d0")

ASSETS: list[tuple[str, str, Path, tuple[int, int]]] = [
    # Cat 1
    ("Cat 1: App Icon", "ic_launcher_foreground", RES_DIR / "mipmap-xxxhdpi" / "ic_launcher_foreground.png", (432, 432)),
    # Cat 6 (6)
    ("Cat 6: Feature", "ic3d_feat_kanji_block", NODPI / "ic3d_feat_kanji_block.png", (256, 256)),
    ("Cat 6: Feature", "ic3d_feat_grammar_bridge", NODPI / "ic3d_feat_grammar_bridge.png", (256, 256)),
    ("Cat 6: Feature", "ic3d_feat_speed_bell", NODPI / "ic3d_feat_speed_bell.png", (256, 256)),
    ("Cat 6: Feature", "ic3d_feat_deck_box", NODPI / "ic3d_feat_deck_box.png", (256, 256)),
    ("Cat 6: Feature", "ic3d_feat_lookalike_mirror", NODPI / "ic3d_feat_lookalike_mirror.png", (256, 256)),
    ("Cat 6: Feature", "ic3d_feat_audio_bell", NODPI / "ic3d_feat_audio_bell.png", (256, 256)),
    # Cat 15 (12)
    ("Cat 15: Badge", "badge3d_first_hanko", NODPI / "badge3d_first_hanko.png", (256, 256)),
    ("Cat 15: Badge", "badge3d_streak_3", NODPI / "badge3d_streak_3.png", (256, 256)),
    ("Cat 15: Badge", "badge3d_streak_7", NODPI / "badge3d_streak_7.png", (256, 256)),
    ("Cat 15: Badge", "badge3d_lookalike_sniper", NODPI / "badge3d_lookalike_sniper.png", (256, 256)),
    ("Cat 15: Badge", "badge3d_sub_2s", NODPI / "badge3d_sub_2s.png", (256, 256)),
    ("Cat 15: Badge", "badge3d_leech_tamer", NODPI / "badge3d_leech_tamer.png", (256, 256)),
    ("Cat 15: Badge", "badge3d_hiragana_gate", NODPI / "badge3d_hiragana_gate.png", (256, 256)),
    ("Cat 15: Badge", "badge3d_katakana_clear", NODPI / "badge3d_katakana_clear.png", (256, 256)),
    ("Cat 15: Badge", "badge3d_mature_100", NODPI / "badge3d_mature_100.png", (256, 256)),
    ("Cat 15: Badge", "badge3d_n5_finisher", NODPI / "badge3d_n5_finisher.png", (256, 256)),
    ("Cat 15: Badge", "badge3d_n4_n3_finisher", NODPI / "badge3d_n4_n3_finisher.png", (256, 256)),
    ("Cat 15: Badge", "badge3d_n2_finisher", NODPI / "badge3d_n2_finisher.png", (256, 256)),
    # Cat 16 (10)
    ("Cat 16: Mastery", "rank3d_l0_seed", NODPI / "rank3d_l0_seed.png", (220, 220)),
    ("Cat 16: Mastery", "rank3d_l1_sprout", NODPI / "rank3d_l1_sprout.png", (220, 220)),
    ("Cat 16: Mastery", "rank3d_l2_wood", NODPI / "rank3d_l2_wood.png", (220, 220)),
    ("Cat 16: Mastery", "rank3d_l3_ceramic", NODPI / "rank3d_l3_ceramic.png", (220, 220)),
    ("Cat 16: Mastery", "rank3d_l4_gold", NODPI / "rank3d_l4_gold.png", (220, 220)),
    ("Cat 16: Mastery", "rank3d_l5_jade", NODPI / "rank3d_l5_jade.png", (220, 220)),
    ("Cat 16: Track", "rank3d_track_n5", NODPI / "rank3d_track_n5.png", (220, 220)),
    ("Cat 16: Track", "rank3d_track_n4", NODPI / "rank3d_track_n4.png", (220, 220)),
    ("Cat 16: Track", "rank3d_track_n3", NODPI / "rank3d_track_n3.png", (220, 220)),
    ("Cat 16: Track", "rank3d_track_n2", NODPI / "rank3d_track_n2.png", (220, 220)),
]


def load_font(size: int):
    for p in (
        RES_DIR / "font" / "zen_maru_gothic_bold.ttf",
        Path(r"C:\Windows\Fonts\segoeui.ttf"),
        Path(r"C:\Windows\Fonts\arial.ttf"),
    ):
        if p.exists():
            return ImageFont.truetype(str(p), size)
    return ImageFont.load_default()


def inspect_asset(img: Image.Image, expected_size: tuple[int, int], is_adaptive_icon: bool = False) -> dict:
    w, h = img.size
    a = img.getchannel("A")
    bbox = a.getbbox()
    corners = [a.getpixel((0, 0)), a.getpixel((w - 1, 0)), a.getpixel((0, h - 1)), a.getpixel((w - 1, h - 1))]
    # Check 1px outer border clipping
    border_max = 0
    for x in range(w):
        border_max = max(border_max, a.getpixel((x, 0)), a.getpixel((x, h - 1)))
    for y in range(h):
        border_max = max(border_max, a.getpixel((0, y)), a.getpixel((w - 1, y)))

    issues = []
    if (w, h) != expected_size:
        issues.append(f"size {w}x{h} != {expected_size[0]}x{expected_size[1]}")
    if max(corners) > 0:
        issues.append(f"opaque corner alpha={max(corners)}")
    if not bbox:
        issues.append("EMPTY image")
    else:
        bw = (bbox[2] - bbox[0]) / w
        bh = (bbox[3] - bbox[1]) / h
        if border_max > 25:
            issues.append(f"edge clipped (border max alpha={border_max})")
        if is_adaptive_icon:
            # Verify ALL opaque pixels sit inside 66% diameter circle centered at (w/2, h/2)
            cx, cy = w * 0.5, h * 0.5
            safe_r = w * 0.33  # 66% diameter -> 33% radius
            outside = 0
            px = a.load()
            for y in range(bbox[1], bbox[3]):
                for x in range(bbox[0], bbox[2]):
                    if px[x, y] > 40:
                        if ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5 > safe_r:
                            outside += 1
            if outside > 0:
                issues.append(f"{outside}px outside 66% safe circle")
        else:
            if max(bw, bh) < 0.55:
                issues.append(f"too small ({bw:.2f}x{bh:.2f})")

    return {
        "size": [w, h],
        "bbox_ratio": [round((bbox[2] - bbox[0]) / w, 3), round((bbox[3] - bbox[1]) / h, 3)] if bbox else [0, 0],
        "border_max_alpha": border_max,
        "issues": issues,
    }


def render_sheet(
    out_path: Path,
    bg_hex: str,
    card_hex: str,
    border_hex: str,
    text_hex: str,
    muted_hex: str,
    title: str,
) -> dict:
    # Build extended tiles: all 29 Blender PNGs + 2 legacy icon previews (squircle & round) = 31 tiles -> 6 cols x 6 rows
    tiles: list[tuple[str, Path, tuple[int, int], bool]] = []
    for cat, name, path, exp in ASSETS:
        tiles.append((name, path, exp, name == "ic_launcher_foreground"))
    tiles.append(("ic_launcher (legacy sq)", RES_DIR / "mipmap-xxxhdpi" / "ic_launcher.png", (192, 192), False))
    tiles.append(("ic_launcher_round", RES_DIR / "mipmap-xxxhdpi" / "ic_launcher_round.png", (192, 192), False))

    cols = 6
    rows = (len(tiles) + cols - 1) // cols
    cell_w, cell_h = 264, 294
    pad = 20
    header_h = 74
    sheet_w = pad * 2 + cols * cell_w + (cols - 1) * 14
    sheet_h = header_h + pad * 2 + rows * cell_h + (rows - 1) * 14

    sheet = Image.new("RGB", (sheet_w, sheet_h), bg_hex)
    draw = ImageDraw.Draw(sheet)
    f_title = load_font(26)
    f_sub = load_font(15)
    f_label = load_font(14)

    draw.text((pad, 18), title, fill=text_hex, font=f_title)
    draw.text((pad, 50), "29 local Cycles RGBA renders + legacy launcher fallbacks | Pure film_transparent alpha", fill=muted_hex, font=f_sub)

    qa = {}
    for idx, (label, path, exp, is_adaptive) in enumerate(tiles):
        r, c = divmod(idx, cols)
        x0 = pad + c * (cell_w + 14)
        y0 = header_h + pad + r * (cell_h + 14)
        draw.rounded_rectangle((x0, y0, x0 + cell_w, y0 + cell_h), radius=18, fill=card_hex, outline=border_hex, width=2)

        if path.exists():
            im = Image.open(path).convert("RGBA")
            if idx < len(ASSETS):
                qa[label] = inspect_asset(im, exp, is_adaptive_icon=is_adaptive)

            # Display preview scaled nicely to 216x216 inside cell
            disp_sz = 216
            im_disp = im.resize((disp_sz, disp_sz), Image.Resampling.LANCZOS)
            px = x0 + (cell_w - disp_sz) // 2
            py = y0 + 18

            # For adaptive icon foreground, render warm launcher_bg circle behind & subtle 66% safe-zone dashed cue
            if is_adaptive:
                safe_d = int(disp_sz * 0.66)
                sx0 = px + (disp_sz - safe_d) // 2
                sy0 = py + (disp_sz - safe_d) // 2
                draw.ellipse((sx0, sy0, sx0 + safe_d, sy0 + safe_d), fill="#F7ECE0", outline="#D94334", width=2)

            sheet.paste(im_disp, (px, py), im_disp)
        else:
            qa[label] = {"issues": ["MISSING"]}
            draw.text((x0 + 60, y0 + 110), "MISSING", fill="#D94334", font=f_title)

        short = label.replace("ic3d_feat_", "feat:").replace("badge3d_", "badge:").replace("rank3d_", "rank:")
        if len(short) > 26:
            short = short[:25] + "…"
        draw.text((x0 + 14, y0 + cell_h - 38), short, fill=text_hex, font=f_label)
        issues = qa.get(label, {}).get("issues", [])
        if issues:
            draw.text((x0 + 14, y0 + cell_h - 20), "WARN: " + issues[0][:24], fill="#E04B3E", font=load_font(12))

    out_path.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out_path, "PNG")
    return qa


def main() -> None:
    light_path = BRAIN_DIR / "qc_blender_light.png"
    dark_path = BRAIN_DIR / "qc_blender_dark.png"

    qa = render_sheet(
        light_path,
        bg_hex="#FAF6F0",
        card_hex="#FFFDF9",
        border_hex="#E5DACB",
        text_hex="#171A21",
        muted_hex="#686F80",
        title="Kana Studio 3D Assets — Sunlit Washi Light (#FAF6F0)",
    )
    render_sheet(
        dark_path,
        bg_hex="#10131C",
        card_hex="#1A2030",
        border_hex="#2E3852",
        text_hex="#F5F2EB",
        muted_hex="#8C94AA",
        title="Kana Studio 3D Assets — Kyoto Lantern Dark (#10131C)",
    )

    flagged = {k: v for k, v in qa.items() if v.get("issues")}
    summary = {
        "total_checked": len(qa),
        "flagged_count": len(flagged),
        "flagged": flagged,
        "light_sheet": str(light_path),
        "dark_sheet": str(dark_path),
    }
    print(json.dumps(summary, indent=2))


if __name__ == "__main__":
    main()
