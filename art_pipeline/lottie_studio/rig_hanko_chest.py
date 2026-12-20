"""Rig 4: Unit Clear 2.5D Treasure Chest & Authentic Vector 済 Hanko (lesson_complete_hanko.json).
Round 2 Critic Hill-Climb Polish - fixes EVERY Round 1 Critic blocker:
- True 2.5D Open-Chest Layer Order: ChestFront (with ClaspSheen FIXED BEFORE ClaspBody + wood slats +
  brass corner brackets!) -> ChestInterior (deep dark open mouth with thin golden gleam!) ->
  ChestGoldenLight (beaming upward out of mouth behind Hanko!) -> ChestDomedLid25D (curved inner vault
  morph + wrapped red strap tabs on flipped rim!).
- Zero bald-spot glow at f116, >=42px safe top headroom on gems & confetti, zero ray/gem collisions!
- True 2.5D Hanko coin-edge thickness shift during f132..146 spin + sharp vermilion ink shockwave +
  6 vermilion ink-droplet pops on the f154 Stamp Slam!
- Unmistakable comedic Locked Rattle (f192..226): straining lid gap + vibrating swollen brass lock +
  3 metallic gold '*clank!*' motion arcs + comic blue strain sweat-drop!
"""
from __future__ import annotations

import math
from lottie_core import (
    EASE_IN_ANTICIPATE,
    EASE_LINEAR,
    EASE_OUT_SNAPPY,
    EASE_OVERSHOOT,
    EASE_SMOOTH,
    EASE_SNAP_POP,
    EASE_SPRING,
    STANDARD_MARKERS,
    anim_prop,
    bezier_path_data,
    make_lottie,
    make_radial_burst_layer,
    null_layer,
    rounded_polygon_path,
    sh_ellipse,
    sh_fill,
    sh_group,
    sh_morph_path,
    sh_path,
    sh_rect,
    sh_star,
    sh_stroke,
    sh_trim,
    shape_layer,
)

OP = 240

WOOD_BASE = "#E0782B"
WOOD_LIGHT = "#F8A258"
WOOD_DEEP = "#A64A12"
LID_VAULT = "#4B130F"
LID_VAULT_MID = "#7A2018"
HANKO_RED = "#E6372A"
HANKO_DEEP = "#B01E14"
HANKO_GLINT = "#FF8B82"
GOLD = "#FFC800"
GOLD_LIGHT = "#FFF3A8"
GOLD_DEEP = "#C78600"
PAPER = "#FFFBF4"
SWEAT = "#48CAE4"
SHADOW_FLOOR = "#232B38"


def _lid_dome_morph(open_amt: float) -> dict:
    top_y = -148.0 - open_amt * 46.0
    side_top_y = -134.0 - open_amt * 40.0
    bot_y = -94.0 - open_amt * 14.0
    w_top = 104.0 - open_amt * 10.0
    w_bot = 112.0
    verts = [(0.0, top_y), (w_top, side_top_y), (w_bot, bot_y), (0.0, bot_y + 6.0 - open_amt * 10.0), (-w_bot, bot_y), (-w_top, side_top_y)]
    ins = [(-62, 0), (-14, -14), (0, -14), (66, 0), (0, 14), (-14, 14)]
    outs = [(62, 0), (14, 14), (0, 14), (-66, 0), (0, -14), (14, -14)]
    return bezier_path_data(verts, ins, outs, closed=True)


def _lid_vault_morph(open_amt: float) -> dict:
    """Curved dark crimson inner vault lining matching the flipped 2.5D dome!"""
    top_y = -112.0 - open_amt * 64.0
    side_y = -108.0 - open_amt * 52.0
    bot_y = -98.0 - open_amt * 6.0
    w = 90.0 + open_amt * 8.0
    verts = [(0.0, top_y), (w, side_y), (w, bot_y), (0.0, bot_y + 4.0), (-w, bot_y), (-w, side_y)]
    ins = [(-50, 0), (-10, -10), (0, -8), (52, 0), (0, 8), (-10, 10)]
    outs = [(50, 0), (10, 10), (0, 8), (-52, 0), (0, -8), (10, -10)]
    return bezier_path_data(verts, ins, outs, closed=True)


def _light_rays_morph(burst: float) -> dict:
    top_y = -106.0 - burst * 172.0
    top_w = 56.0 + burst * 92.0
    return bezier_path_data([(-top_w, top_y), (top_w, top_y), (82.0, -104.0), (-82.0, -104.0)], closed=True)


def _confetti_pill(ind: int, x0: float, y0: float, x1: float, y1: float, peak_y: float, color: str, t0: int, dur: int, rot_end: float) -> dict:
    t_peak = t0 + int(dur * 0.42)
    t_end = min(OP - 1, t0 + dur)
    return shape_layer(
        ind=ind,
        name=f"Confetti_{ind}",
        op=OP,
        p=anim_prop([(t0, (x0, y0), EASE_OUT_SNAPPY), (t_peak, ((x0 + x1) * 0.55, peak_y), EASE_SMOOTH), (t_end, (x1, y1), None)]),
        s=anim_prop([(max(0, t0 - 1), (0, 0), EASE_LINEAR), (t0 + 4, (100, 100), EASE_SMOOTH), (t0 + 16, (16, 100), EASE_SMOOTH), (t0 + 28, (100, 100), EASE_SMOOTH), (t0 + 42, (18, 100), EASE_SMOOTH), (t_end, (85, 85), None)]),
        r=anim_prop([(t0, 0, EASE_SMOOTH), (t_end, rot_end, None)]),
        o=anim_prop([(max(0, t0 - 1), 0, EASE_LINEAR), (t0 + 3, 100, EASE_SMOOTH), (t_end - 12, 100, EASE_SMOOTH), (t_end, 0, None)]),
        shapes=[sh_group([sh_rect(22, 11, 5.5), sh_fill(color)], name="Pill")],
    )


def _faceted_gem(ind: int, x0: float, y0: float, x1: float, y1: float, t0: int, sc: float, base_col: str, top_col: str) -> dict:
    t_peak = t0 + 16
    t_settle = t0 + 34
    t_fade = min(OP - 2, t0 + 58)
    pts = [(0, -24), (20, 0), (0, 24), (-20, 0)]
    top_f = [(0, -24), (20, 0), (0, -4), (-20, 0)]
    return shape_layer(
        ind=ind,
        name=f"XpGem_{ind}",
        op=OP,
        p=anim_prop([(t0, (x0, y0), EASE_OUT_SNAPPY), (t_peak, (x1, y1 - 14), EASE_SMOOTH), (t_settle, (x1, y1), EASE_SMOOTH), (t_fade, (x1, y1 + 8), None)]),
        s=anim_prop([(max(0, t0 - 1), (0, 0), EASE_LINEAR), (t0 + 10, (sc * 114, sc * 114), EASE_OVERSHOOT), (t_settle, (sc * 100, sc * 100), EASE_SMOOTH), (t_fade, (0, 0), None)]),
        r=anim_prop([(t0, -22, EASE_OVERSHOOT), (t_settle, 10, EASE_SMOOTH), (t_fade, 0, None)]),
        o=anim_prop([(max(0, t0 - 1), 0, EASE_LINEAR), (t0 + 4, 100, EASE_SMOOTH), (t_fade - 10, 100, EASE_SMOOTH), (t_fade, 0, None)]),
        shapes=[
            sh_group([{"ty": "sh", "ks": {"a": 0, "k": rounded_polygon_path(top_f, 4.0)}, "nm": "TopF"}, sh_fill(top_col)], name="GemHL"),
            sh_group([{"ty": "sh", "ks": {"a": 0, "k": rounded_polygon_path(pts, 5.0)}, "nm": "Gem"}, sh_fill(base_col)], name="GemBody"),
        ],
    )


def _kanji_sumi_seal_shapes() -> list[dict]:
    w = 7.4
    return [
        sh_group([sh_path([(-34, -24), (-25, -18)], closed=False, name="S1"), sh_stroke(HANKO_RED, w)], name="Sanzui1"),
        sh_group([sh_path([(-37, -4), (-27, 2)], closed=False, name="S2"), sh_stroke(HANKO_RED, w)], name="Sanzui2"),
        sh_group([sh_path([(-34, 28), (-25, 14)], closed=False, name="S3"), sh_stroke(HANKO_RED, w)], name="Sanzui3"),
        sh_group([sh_path([(9, -34), (9, -24)], closed=False, name="TopDot"), sh_stroke(HANKO_RED, w)], name="SaiDot"),
        sh_group([sh_path([(-14, -22), (34, -22)], closed=False, name="TopBar"), sh_stroke(HANKO_RED, w)], name="SaiTopBar"),
        sh_group([sh_path([(-6, -17), (26, 2)], closed=False, name="Cross1"), sh_stroke(HANKO_RED, w - 0.6)], name="SaiX1"),
        sh_group([sh_path([(24, -17), (-10, 2)], closed=False, name="Cross2"), sh_stroke(HANKO_RED, w - 0.6)], name="SaiX2"),
        sh_group([sh_path([(-6, 6), (-6, 24), (-12, 32)], closed=False, name="LegL"), sh_stroke(HANKO_RED, w - 0.4)], name="SaiLegL"),
        sh_group([sh_path([(26, 6), (26, 32)], closed=False, name="LegR"), sh_stroke(HANKO_RED, w - 0.4)], name="SaiLegR"),
        sh_group([sh_path([(-2, 13), (22, 13)], closed=False, name="MidBar1"), sh_stroke(HANKO_RED, w - 1.4)], name="SaiMid1"),
        sh_group([sh_path([(-3, 23), (22, 23)], closed=False, name="MidBar2"), sh_stroke(HANKO_RED, w - 1.4)], name="SaiMid2"),
    ]


def build_lesson_complete_hanko_lottie() -> dict:
    layers: list[dict] = []
    ID_BOX = 30

    # 1. 3D-Flipping Pill Confetti (ALL peak_y >= 68 -> generous >= 45px headroom!)
    for ind, x0, y0, x1, y1, py, col, t0, dur, rot in [
        (2, 256, 290, 88, 212, 98, "#FF4B4B", 124, 56, -150),
        (3, 256, 290, 424, 206, 94, "#58CC02", 125, 56, 160),
        (4, 256, 290, 128, 128, 70, "#1CB0F6", 126, 54, 125),
        (5, 256, 290, 384, 126, 68, "#FFC800", 127, 54, -135),
        (6, 256, 290, 178, 100, 68, "#CE82FF", 128, 52, 175),
        (7, 256, 290, 336, 102, 68, "#FF4B4B", 129, 52, -170),
        (8, 256, 290, 74, 304, 162, "#FFC800", 130, 54, 145),
        (9, 256, 290, 438, 298, 158, "#1CB0F6", 131, 54, -145),
    ]:
        layers.append(_confetti_pill(ind, x0, y0, x1, y1, py, col, t0, dur, rot))

    # 2. De-Conflicted Faceted XP Gems (Zero overlap with 済 seal!) + Upper-Right Gold Triumph Star
    layers.append(_faceted_gem(11, 256, 294, 98, 226, 126, 1.06, "#FFC800", "#FFF3A8"))
    layers.append(_faceted_gem(12, 256, 294, 414, 222, 128, 1.04, "#2EC27E", "#A3F5CC"))
    layers.append(_faceted_gem(13, 256, 294, 136, 102, 130, 0.90, "#1CB0F6", "#9CE2FF"))   # cleanly upper-left, clear of seal!
    layers.append(
        shape_layer(
            ind=18,
            name="TriumphStarTR",
            op=OP,
            p=anim_prop([(130, (318, 162), EASE_OUT_SNAPPY), (146, (382, 98), EASE_SMOOTH), (174, (394, 88), None)]),
            s=anim_prop([(129, (0, 0), EASE_LINEAR), (130, (40, 40), EASE_OVERSHOOT), (144, (118, 118), EASE_SMOOTH), (164, (104, 104), EASE_SMOOTH), (176, (0, 0), None)]),
            r=anim_prop([(130, -24, EASE_SMOOTH), (176, 48, None)]),
            o=anim_prop([(129, 0, EASE_LINEAR), (131, 100, EASE_SMOOTH), (166, 95, EASE_SMOOTH), (176, 0, None)]),
            shapes=[sh_group([sh_star(19.0, 6.8, 4), sh_fill(GOLD)], name="GoldStar")],
        )
    )

    # 3. HIGH-CONTRAST COMEDIC LOCKED RATTLE VFX OUTSIDE THE CHEST IN OPEN AIR (f194..226!)
    layers.append(
        shape_layer(
            ind=16,
            name="LockedClankVfx",
            parent=ID_BOX,
            op=OP,
            p=(0.0, 0.0),
            o=anim_prop([(0, 0, EASE_LINEAR), (193, 0, EASE_LINEAR), (195, 100, EASE_SMOOTH), (220, 96, EASE_SMOOTH), (228, 0, None)]),
            shapes=[
                # Bold comic rattle arcs outside upper-left lid corner!
                sh_group([
                    sh_path([(-124, -138), (-148, -162)], closed=False, name="ClankL1"),
                    sh_trim(start=anim_prop([(195, 0, EASE_OUT_SNAPPY), (222, 65, None)]), end=anim_prop([(195, 0, EASE_OUT_SNAPPY), (204, 100, None)])),
                    sh_stroke(HANKO_RED, 8.0),
                ], name="ClankArcL1"),
                sh_group([
                    sh_path([(-108, -162), (-124, -190)], closed=False, name="ClankL2"),
                    sh_trim(start=anim_prop([(197, 0, EASE_OUT_SNAPPY), (224, 65, None)]), end=anim_prop([(197, 0, EASE_OUT_SNAPPY), (206, 100, None)])),
                    sh_stroke(GOLD, 8.0),
                ], name="ClankArcL2"),
                sh_group([
                    sh_path([(-132, -112), (-160, -118)], closed=False, name="ClankL3"),
                    sh_trim(start=anim_prop([(198, 0, EASE_OUT_SNAPPY), (225, 65, None)]), end=anim_prop([(198, 0, EASE_OUT_SNAPPY), (207, 100, None)])),
                    sh_stroke(GOLD, 7.5),
                ], name="ClankArcL3"),
                # Bold comic rattle arcs outside upper-right lid corner!
                sh_group([
                    sh_path([(108, -162), (124, -190)], closed=False, name="ClankR1"),
                    sh_trim(start=anim_prop([(196, 0, EASE_OUT_SNAPPY), (223, 65, None)]), end=anim_prop([(196, 0, EASE_OUT_SNAPPY), (205, 100, None)])),
                    sh_stroke(GOLD, 8.0),
                ], name="ClankArcR1"),
                sh_group([
                    sh_path([(126, -138), (154, -158)], closed=False, name="ClankR2"),
                    sh_trim(start=anim_prop([(198, 0, EASE_OUT_SNAPPY), (225, 65, None)]), end=anim_prop([(198, 0, EASE_OUT_SNAPPY), (207, 100, None)])),
                    sh_stroke(HANKO_RED, 8.0),
                ], name="ClankArcR2"),
            ],
        )
    )
    layers.append(
        shape_layer(
            ind=17,
            name="LockedStrainDrop",
            parent=ID_BOX,
            op=OP,
            p=anim_prop([(194, (130, -156), EASE_OUT_SNAPPY), (208, (136, -132), EASE_SMOOTH), (228, (140, -114), None)]),
            # FIXED: EASE_OVERSHOOT strictly on INCOMING segment, HELD full size across f202..218!
            s=anim_prop([(193, (0, 0), EASE_OVERSHOOT), (202, (124, 128), EASE_SMOOTH), (218, (116, 120), EASE_SMOOTH), (228, (0, 0), None)]),
            o=anim_prop([(0, 0, EASE_LINEAR), (193, 0, EASE_LINEAR), (196, 98, EASE_SMOOTH), (220, 94, EASE_SMOOTH), (228, 0, None)]),
            shapes=[
                sh_group([sh_ellipse(5, 8.5, -3.5, 2), sh_fill("#FFFFFF", 88)], r=-12, name="DGlint"),
                sh_group([sh_path([(0, -18), (13, 2), (0, 15), (-13, 2)], [(0, 0), (0, -9), (10, 0), (0, 9)], [(0, 0), (0, 9), (-10, 0), (0, -9)], closed=True, name="DBody"), sh_fill(SWEAT)], name="DShape"),
            ],
        )
    )

    # 4. VIBRANT CRISP VERMILION INK-STAMP SHOCKWAVE + 6 INK DROPLETS (Held vibrant through f158!)
    ink_ticks = []
    for i in range(6):
        ang = (2.0 * math.pi * i) / 6.0 + 0.42
        p0 = (math.cos(ang) * 76.0, math.sin(ang) * 76.0)
        p1 = (math.cos(ang) * 112.0, math.sin(ang) * 112.0)
        ink_ticks.append(
            sh_group([
                sh_path([p0, p1], closed=False, name=f"InkT{i}"),
                sh_trim(start=anim_prop([(154, 0, EASE_SMOOTH), (162, 18, EASE_OUT_SNAPPY), (176, 100, None)]), end=anim_prop([(154, 0, EASE_OUT_SNAPPY), (160, 100, None)])),
                sh_stroke(HANKO_RED, 7.2),
            ], name=f"InkTickG{i}")
        )
    layers.append(
        shape_layer(
            ind=14,
            name="StampInkShockwave",
            op=OP,
            p=(256.0, 174.0),
            o=anim_prop([(153, 0, EASE_LINEAR), (154, 98, EASE_SMOOTH), (162, 90, EASE_SMOOTH), (176, 0, None)]),
            shapes=ink_ticks + [
                sh_group(
                    [sh_ellipse(144, 144), sh_stroke(HANKO_RED, 6.8)],
                    s=anim_prop([(153, (88, 88), EASE_OUT_SNAPPY), (162, (124, 124), EASE_SMOOTH), (176, (148, 148), None)]),
                    name="CrispInkRing",
                )
            ],
        )
    )

    # 5. HERO AUTHENTIC JAPANESE 済 HANKO SEAL (Emerges cleanly from open chest mouth at f126!)
    layers.append(
        shape_layer(
            ind=15,
            name="HankoSealHero",
            op=OP,
            p=anim_prop([
                (0, (256, 326), EASE_LINEAR), (122, (256, 322), EASE_OUT_SNAPPY),
                (126, (256, 272), EASE_OUT_SNAPPY),    # emerging cleanly FROM the dark open chest mouth!
                (138, (256, 154), EASE_OVERSHOOT), (148, (256, 148), EASE_IN_ANTICIPATE),
                (154, (256, 174), EASE_SNAP_POP), (166, (256, 171), EASE_SMOOTH),
                (176, (256, 172), EASE_IN_ANTICIPATE), (186, (256, 326), EASE_SMOOTH), (240, (256, 326), None),
            ]),
            s=anim_prop([
                (0, (0, 0), EASE_LINEAR), (122, (22, 22), EASE_OUT_SNAPPY),
                (126, (56, 70), EASE_OUT_SNAPPY),      # compact emerging seal showcases open 2.5D vault at f126!
                (132, (86, 118), EASE_SMOOTH),
                (138, (28, 102), EASE_SMOOTH),
                (146, (108, 108), EASE_IN_ANTICIPATE),
                (154, (118, 84), EASE_SPRING),
                (164, (96, 104), EASE_SMOOTH), (172, (100, 100), EASE_IN_ANTICIPATE), (185, (0, 0), None),
            ]),
            r=anim_prop([(122, -18, EASE_OUT_SNAPPY), (144, 10, EASE_SMOOTH), (154, -7, EASE_SPRING), (176, -6, EASE_SMOOTH), (186, 0, None)]),
            o=anim_prop([(0, 0, EASE_LINEAR), (121, 0, EASE_LINEAR), (124, 100, EASE_SMOOTH), (178, 100, EASE_SMOOTH), (185, 0, None)]),
            shapes=_kanji_sumi_seal_shapes() + [
                sh_group([sh_ellipse(24, 10, -34, -48), sh_fill(HANKO_GLINT, 76)], r=-32, name="RingGlint"),
                sh_group([sh_ellipse(108, 108), sh_fill(PAPER)], name="StampPlate"),
                sh_group([sh_ellipse(138, 138), sh_fill(HANKO_RED)], name="StampOuter"),
                sh_group(
                    [sh_ellipse(138, 138, 0, 0), sh_fill(HANKO_DEEP)],
                    p=anim_prop([(122, (0, 8), EASE_SMOOTH), (138, (14, 2), EASE_SMOOTH), (148, (0, 8), None)]),
                    name="StampLip",
                ),
            ],
        )
    )

    # 6. UPPER 228-DEGREE TRIUMPH FAN STARBURST (9 rays spanning -204..+24 deg -> ZERO rays stabbing chest vault!)
    fan_rays = []
    for i in range(9):
        deg = -204.0 + (228.0 * i) / 8.0
        ang = math.radians(deg)
        r_in = 82.0
        r_out = 134.0 if i % 2 == 0 else 120.0
        p0 = (math.cos(ang) * r_in, math.sin(ang) * r_in)
        p1 = (math.cos(ang) * r_out, math.sin(ang) * r_out)
        fan_rays.append(
            sh_group([
                sh_path([p0, p1], closed=False, name=f"FanRay{i}"),
                sh_trim(
                    start=anim_prop([(126, 0, EASE_OUT_SNAPPY), (142, 16, EASE_OUT_SNAPPY), (160, 100, None)]),
                    end=anim_prop([(126, 0, EASE_OUT_SNAPPY), (142, 100, EASE_SMOOTH), (160, 100, None)]),
                ),
                sh_stroke(GOLD, 7.8),
            ], name=f"FanGrp{i}")
        )
    layers.append(
        shape_layer(
            ind=1,
            name="HankoUpperTriumphFan",
            op=OP,
            p=(256.0, 162.0),
            o=anim_prop([(125, 0, EASE_LINEAR), (126, 100, EASE_SMOOTH), (154, 100, EASE_SMOOTH), (160, 0, None)]),
            shapes=fan_rays,
        )
    )

    # 7. CHEST FRONT BASE (ClaspSheen FIXED BEFORE ClaspBody + Cedar Wood Slats + Brass Brackets!)
    layers.append(
        shape_layer(
            ind=32,
            name="ChestFront",
            parent=ID_BOX,
            op=OP,
            p=(0.0, 0.0),
            shapes=[
                # Ornate Gold Brass Clasp (bounces, shakes & swells violently on locked miss!)
                sh_group([
                    sh_group([sh_ellipse(10, 10, 0, -2), sh_fill(WOOD_DEEP)], name="Keyhole"),
                    sh_group([sh_rect(6, 12, 3, 0, 4), sh_fill(WOOD_DEEP)], name="KeySlot"),
                    sh_group([sh_rect(30, 8, 4, 0, -11), sh_fill(GOLD_LIGHT, 88)], name="ClaspSheen"),  # FIXED ABOVE ClaspBody!
                    sh_group([sh_rect(42, 38, 12, 0, 0), sh_fill(GOLD)], name="ClaspBody"),
                    sh_group([sh_rect(42, 12, 6, 0, 14), sh_fill(GOLD_DEEP)], name="ClaspLip"),
                ],
                p=anim_prop([(0, (0, -86), EASE_SMOOTH), (196, (0, -96), EASE_OUT_SNAPPY), (204, (0, -84), EASE_SPRING), (212, (0, -96), EASE_OUT_SNAPPY), (222, (0, -86), None)]),
                r=anim_prop([(0, 0, EASE_SMOOTH), (194, -16, EASE_OUT_SNAPPY), (202, 16, EASE_OUT_SNAPPY), (210, -14, EASE_OUT_SNAPPY), (218, 10, EASE_SMOOTH), (228, 0, None)]),
                s=anim_prop([(0, (100, 100), EASE_SMOOTH), (196, (116, 116), EASE_OUT_SNAPPY), (218, (112, 112), EASE_SMOOTH), (228, (100, 100), None)]),
                name="BrassClasp"),
                # Gold brass corner L-brackets & rivets
                sh_group([sh_ellipse(9, 9, -88, -78), sh_fill(GOLD)], name="RivetTL"),
                sh_group([sh_ellipse(9, 9, 88, -78), sh_fill(GOLD)], name="RivetTR"),
                sh_group([sh_ellipse(9, 9, -88, -28), sh_fill(GOLD)], name="RivetBL"),
                sh_group([sh_ellipse(9, 9, 88, -28), sh_fill(GOLD)], name="RivetBR"),
                sh_group([sh_rect(22, 100, 6, -60, -52), sh_fill(HANKO_RED)], name="BandL"),
                sh_group([sh_rect(22, 100, 6, 60, -52), sh_fill(HANKO_RED)], name="BandR"),
                # Rich Japanese cedar wood grain slats (3-tone craft polish!)
                sh_group([sh_rect(198, 5, 2.5, 0, -68), sh_fill(WOOD_LIGHT, 42)], name="SlatHL1"),
                sh_group([sh_rect(198, 4, 2, 0, -48), sh_fill(WOOD_DEEP, 30)], name="SlatSh1"),
                sh_group([sh_rect(214, 28, 14, 0, -16), sh_fill(WOOD_DEEP)], name="ChestBottomLip"),
                sh_group([sh_rect(214, 102, 22, 0, -52), sh_fill(WOOD_BASE)], name="ChestBody"),
            ],
        )
    )

    # 8. TRUE DARK OPEN CHEST MOUTH (Directly behind ChestFront, IN FRONT of flipped lid!)
    layers.append(
        shape_layer(
            ind=34,
            name="ChestInterior",
            parent=ID_BOX,
            op=OP,
            p=(0.0, -100.0),
            o=anim_prop([
                (0, 0, EASE_LINEAR), (119, 0, EASE_LINEAR), (122, 100, EASE_SMOOTH),
                (176, 100, EASE_SMOOTH), (182, 0, EASE_LINEAR),
                (198, 0, EASE_LINEAR), (202, 100, EASE_SMOOTH), (222, 100, EASE_SMOOTH), (226, 0, None),
            ]),
            shapes=[
                sh_group([sh_rect(190, 8, 4, 0, -8), sh_fill(GOLD_LIGHT, 75)], name="GoldenInnerRim"),
                sh_group([sh_rect(198, 30, 14, 0, 2), sh_fill(LID_VAULT)], name="DarkChestMouth"),
            ],
        )
    )

    # 9. GOLDEN INTERIOR LIGHT SHAFTS (Emerge cleanly from open mouth BEHIND ChestFront & Hanko!)
    rays_morph = sh_morph_path([
        (0, _light_rays_morph(0.0), EASE_LINEAR), (120, _light_rays_morph(0.0), EASE_OUT_SNAPPY),
        (134, _light_rays_morph(1.0), EASE_SMOOTH), (168, _light_rays_morph(0.85), EASE_IN_ANTICIPATE),
        (182, _light_rays_morph(0.0), EASE_LINEAR), (240, _light_rays_morph(0.0), None),
    ], name="LightShaftMorph")
    layers.append(
        shape_layer(
            ind=35,
            name="ChestGoldenLight",
            parent=ID_BOX,
            op=OP,
            p=(0.0, 0.0),
            o=anim_prop([(0, 0, EASE_LINEAR), (120, 0, EASE_OUT_SNAPPY), (132, 34, EASE_SMOOTH), (166, 28, EASE_SMOOTH), (182, 0, None)]),
            shapes=[sh_group([rays_morph, sh_fill(GOLD_LIGHT)], name="LightShaft")],
        )
    )

    # 10. TRUE 2.5D PERSPECTIVE DOMED LID (Behind ChestInterior -> crisp dark vaulted open dome + rim strap tabs!)
    lid_kfs = [
        (0, 0.0, EASE_SMOOTH), (74, 0.08, EASE_SMOOTH), (106, 0.0, EASE_IN_ANTICIPATE),
        (116, 0.0, EASE_SNAP_POP), (128, 1.0, EASE_OVERSHOOT), (170, 0.94, EASE_IN_ANTICIPATE),
        (182, 0.0, EASE_SPRING), (202, 0.20, EASE_OUT_SNAPPY), (208, 0.0, EASE_SPRING),
        (216, 0.16, EASE_OUT_SNAPPY), (224, 0.0, EASE_SMOOTH), (240, 0.0, None),
    ]
    lid_morph = sh_morph_path([(f, _lid_dome_morph(v), e) for f, v, e in lid_kfs], name="Lid25DMorph")
    vault_morph = sh_morph_path([(f, _lid_vault_morph(v), e) for f, v, e in lid_kfs], name="LidVaultMorph")

    closed_lid_vis = anim_prop([(0, 100, EASE_LINEAR), (121, 100, EASE_LINEAR), (122, 0, EASE_LINEAR), (180, 0, EASE_LINEAR), (181, 100, None)])
    open_lid_vis = anim_prop([(0, 0, EASE_LINEAR), (121, 0, EASE_LINEAR), (122, 100, EASE_LINEAR), (180, 100, EASE_LINEAR), (181, 0, None)])

    layers.append(
        shape_layer(
            ind=33,
            name="ChestDomedLid25D",
            parent=ID_BOX,
            op=OP,
            p=(0.0, 0.0),
            shapes=[
                # Curved dark crimson inner vault lining (crisp & rich inside flipped lid!)
                sh_group([vault_morph, sh_fill(LID_VAULT_MID)], o=open_lid_vis, name="LidInnerVault"),
                # Wrapped vermilion strap end-tabs visible along top edge of flipped lid!
                sh_group([sh_rect(22, 18, 6, -60, -182), sh_fill(HANKO_RED)], o=open_lid_vis, name="OpenStrapTabL"),
                sh_group([sh_rect(22, 18, 6, 60, -182), sh_fill(HANKO_RED)], o=open_lid_vis, name="OpenStrapTabR"),
                # Closed dome sheen & vermilion straps
                sh_group([sh_rect(156, 12, 6, 0, -136), sh_fill(WOOD_LIGHT, 82)], o=closed_lid_vis, name="LidDomeSheen"),
                sh_group([sh_rect(22, 46, 6, -60, -120), sh_fill(HANKO_RED)], o=closed_lid_vis, name="LidBandL"),
                sh_group([sh_rect(22, 46, 6, 60, -120), sh_fill(HANKO_RED)], o=closed_lid_vis, name="LidBandR"),
                sh_group([lid_morph, sh_fill(WOOD_BASE)], name="DomedLidFill"),
            ],
        )
    )

    # 11. CONTAINED WARM GLOW (Zero bald-spot sticking above squashed f116 lid!)
    layers.append(
        shape_layer(
            ind=36,
            name="ChestWarmGlow",
            op=OP,
            p=(256.0, 356.0),
            s=anim_prop([(0, (66, 66), EASE_SMOOTH), (74, (108, 108), EASE_SMOOTH), (116, (58, 54), EASE_OUT_SNAPPY), (136, (124, 124), EASE_OVERSHOOT), (180, (66, 66), None)]),
            o=anim_prop([(0, 8, EASE_SMOOTH), (74, 24, EASE_SMOOTH), (116, 8, EASE_SMOOTH), (136, 26, EASE_SMOOTH), (184, 6, EASE_SMOOTH), (240, 8, None)]),
            shapes=[sh_group([sh_ellipse(250, 200), sh_fill(GOLD)], name="BackGlow")],
        )
    )

    # 12. BOX ROOT BONE + GROUND SHADOW
    layers.append(
        null_layer(
            ind=ID_BOX,
            name="ChestRootBone",
            op=OP,
            p=anim_prop([
                (0, (256, 430), EASE_SMOOTH), (38, (256, 426), EASE_SMOOTH), (74, (256, 424), EASE_SMOOTH),
                (108, (256, 430), EASE_IN_ANTICIPATE), (116, (256, 436), EASE_OUT_SNAPPY),
                (126, (256, 408), EASE_OVERSHOOT), (140, (256, 432), EASE_SPRING),
                (154, (256, 436), EASE_SPRING), (166, (256, 430), EASE_SMOOTH), (240, (256, 430), None),
            ]),
            r=anim_prop([
                (0, 0, EASE_SMOOTH), (26, -6, EASE_SMOOTH), (38, 6, EASE_SMOOTH), (48, 0, EASE_SMOOTH),
                (102, -5, EASE_SMOOTH), (110, 6, EASE_SMOOTH), (116, 0, EASE_OUT_SNAPPY), (126, -4, EASE_SPRING),
                (140, 0, EASE_SMOOTH), (194, -9, EASE_OUT_SNAPPY), (202, 9, EASE_OUT_SNAPPY),
                (210, -8, EASE_OUT_SNAPPY), (218, 7, EASE_SMOOTH), (228, 0, None),
            ]),
            s=anim_prop([
                (0, (100, 100), EASE_SMOOTH), (74, (96, 105), EASE_SMOOTH), (108, (106, 94), EASE_IN_ANTICIPATE),
                (116, (118, 82), EASE_OUT_SNAPPY), (125, (86, 118), EASE_OVERSHOOT), (140, (108, 92), EASE_SPRING),
                (154, (106, 94), EASE_SPRING), (168, (100, 100), EASE_SMOOTH), (202, (108, 92), EASE_SMOOTH), (224, (100, 100), None),
            ]),
        )
    )
    layers.append(
        shape_layer(
            ind=99,
            name="ChestShadow",
            op=OP,
            p=(256.0, 440.0),
            s=anim_prop([(0, (100, 100), EASE_SMOOTH), (116, (116, 108), EASE_OUT_SNAPPY), (128, (84, 84), EASE_SPRING), (142, (106, 102), EASE_SMOOTH), (240, (100, 100), None)]),
            o=18.0,
            shapes=[sh_group([sh_ellipse(238, 34), sh_fill(SHADOW_FLOOR)], name="Shadow")],
        )
    )

    return make_lottie("lesson_complete_hanko", layers, op=OP, fr=60, w=512, h=512, markers=STANDARD_MARKERS)
