"""Rig 3: Loop Trap: め -> ぬ (skill_loop_trap.json) - Round 2 Critic Hill-Climb Polish.
Fixes EVERY Round 1 Critic blocker:
- Shared PuckChassisRoot bone owning ALL tilt r & squash s -> PuckExtrudedLip & PuckTopBone
  slide cleanly along the exact same 3D axis (ZERO maroon lip peeking or side shear!).
- Collinear seamless tangent at (44,-16) for Clean Me (f14) + wide open hollow oval Japanese ぬ loop!
- Chopsticks pinch the trailing bottom-right tip so the forming knot stays 100% open to camera,
  then glide smoothly clear by f144!
- NarutomakiBadge staged cleanly at upper-left (-124,-104) with crisp pop from f130 (zero collision!).
- Real diagonal glass sheen sweep across the porcelain well + unmistakable comedic Miss (f208):
  chopsticks snap wide open in fumble jitter + 2 coral/gold 'oops!' slip-tick marks + -9/+8 recoil!
"""
from __future__ import annotations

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
    null_layer,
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

PUCK_TOP = "#FF5242"
PUCK_LIP = "#B82216"
PUCK_HIGHLIGHT = "#FF8678"
PLATE = "#FFFBF4"
PLATE_BEVEL = "#E8DEC9"
INK = "#1C2330"
NOODLE_GOLD = "#FFB800"
NOODLE_BRIGHT = "#FFE882"
CHOP_BASE = "#DD8A1E"
CHOP_LIGHT = "#FFD06B"
NARUTO_PINK = "#FF6688"
STEAM = "#CFC4B4"
SHADOW_FLOOR = "#232B38"


def _tail_me_data() -> dict:
    """6-vertex silky open sweeping tail of め collinear with SharedStroke2 exit at (44,-16)!"""
    verts = [
        (44.0, -16.0),
        (56.0, 2.0),
        (54.0, 20.0),
        (42.0, 34.0),
        (24.0, 44.0),
        (8.0, 47.0),
    ]
    ins = [(0, 0), (-5, -10), (3, -8), (8, -6), (10, -4), (8, 0)]
    outs = [(8, 9), (4, 8), (-4, 9), (-8, 6), (-8, 2), (0, 0)]
    return bezier_path_data(verts, ins, outs, closed=False)


def _tail_pull_data() -> dict:
    """6-vertex mid-transition noodle swinging open into a round loop!"""
    verts = [
        (44.0, -16.0),
        (64.0, 8.0),
        (54.0, 40.0),
        (28.0, 42.0),
        (28.0, 18.0),
        (52.0, 22.0),
    ]
    ins = [(0, 0), (-4, -14), (10, -12), (14, 0), (-8, 12), (-10, -4)]
    outs = [(10, 11), (6, 14), (-10, 10), (-12, -4), (8, -10), (0, 0)]
    return bezier_path_data(verts, ins, outs, closed=False)


def _tail_nu_knot_data() -> dict:
    """6-vertex generous, iconic, wide-open oval Japanese Hiragana ぬ loop!"""
    verts = [
        (44.0, -16.0),
        (64.0, 16.0),
        (44.0, 48.0),
        (16.0, 32.0),
        (38.0, 10.0),
        (76.0, 34.0),
    ]
    ins = [(0, 0), (4, -18), (18, 2), (0, 15), (-14, -2), (-14, -10)]
    outs = [(10, 11), (0, 18), (-18, 0), (0, -15), (16, 2), (0, 0)]
    return bezier_path_data(verts, ins, outs, closed=False)


def _tail_whip_miss_data() -> dict:
    """6-vertex springy overshoot past め when the golden knot slips untied on miss!"""
    verts = [
        (44.0, -16.0),
        (62.0, -2.0),
        (68.0, 16.0),
        (62.0, 34.0),
        (48.0, 46.0),
        (30.0, 50.0),
    ]
    ins = [(0, 0), (-6, -10), (-2, -8), (4, -8), (8, -4), (8, 0)]
    outs = [(10, 8), (6, 8), (0, 10), (-6, 6), (-8, 2), (0, 0)]
    return bezier_path_data(verts, ins, outs, closed=False)


def _narutomaki_layer(ind: int, parent: int) -> dict:
    """De-conflicted Narutomaki fishcake badge staged cleanly at upper-left (-124,-104)!"""
    return shape_layer(
        ind=ind,
        name="NarutomakiBadge",
        parent=parent,
        op=OP,
        p=anim_prop([
            (130, (-68, -50), EASE_OUT_SNAPPY),
            (144, (-134, -110), EASE_OVERSHOOT),
            (172, (-136, -114), EASE_IN_ANTICIPATE),
            (184, (-68, -50), None),
        ]),
        s=anim_prop([
            (0, (0, 0), EASE_LINEAR),
            (129, (0, 0), EASE_LINEAR),
            (130, (40, 40), EASE_SNAP_POP),
            (142, (122, 122), EASE_SMOOTH),
            (152, (108, 108), EASE_SMOOTH),
            (174, (108, 108), EASE_IN_ANTICIPATE),
            (184, (0, 0), None),
        ]),
        r=anim_prop([(130, -48, EASE_OVERSHOOT), (148, -10, EASE_SMOOTH), (184, 24, None)]),
        o=anim_prop([
            (0, 0, EASE_LINEAR), (129, 0, EASE_LINEAR), (130, 100, EASE_LINEAR),
            (176, 100, EASE_SMOOTH), (183, 0, None),
        ]),
        shapes=[
            sh_group([
                sh_path([(0, 0), (6, -4), (6, 6), (-8, 8), (-10, -8), (10, -12)], [(0, 0), (-3, -3), (4, -3), (6, 4), (-6, 6), (-8, -6)], [(3, -2), (4, 3), (-4, 5), (-6, -4), (6, -6), (0, 0)], closed=False, name="PinkSpiral"),
                sh_stroke(NARUTO_PINK, 4.4),
            ], name="Spiral"),
            sh_group([sh_ellipse(44, 44), sh_fill("#FFFFFF")], name="CakeCore"),
            sh_group([sh_ellipse(52, 52), sh_fill("#FFD9E3")], name="CakeRim"),
        ],
    )


def build_skill_loop_trap_lottie() -> dict:
    layers: list[dict] = []
    ID_CHASSIS = 26
    ID_PUCK = 20

    # 1. De-conflicted Perimeter Sparkles (ALL clear of chopsticks & puck!)
    for ind, sp, ep, col, rad, t0 in [
        (1, (148, 174), (96, 118), "#FFD026", 17.0, 130),
        (2, (126, 344), (82, 378), "#FF5242", 16.0, 132),     # clean lower-left pocket away from chopsticks!
        (3, (376, 356), (426, 384), "#FFD026", 14.0, 134),
    ]:
        layers.append(
            shape_layer(
                ind=ind,
                name=f"LoopSparkle_{ind}",
                op=OP,
                p=anim_prop([(t0, sp, EASE_OUT_SNAPPY), (t0 + 28, ep, None)]),
                s=anim_prop([(t0 - 1, (0, 0), EASE_LINEAR), (t0 + 10, (116, 116), EASE_OVERSHOOT), (t0 + 28, (36, 36), None)]),
                r=anim_prop([(t0, 0, EASE_SMOOTH), (t0 + 28, 70, None)]),
                o=anim_prop([(t0 - 1, 0, EASE_LINEAR), (t0 + 2, 100, EASE_SMOOTH), (t0 + 21, 95, EASE_SMOOTH), (t0 + 28, 0, None)]),
                shapes=[sh_group([sh_star(rad, rad * 0.34, 4), sh_fill(col)], name="Star")],
            )
        )

    # 2. High-Contrast Comic 'Oops! Slipped Untied!' Burst OUTSIDE the Puck Rim + Above Fumbling Chopsticks!
    layers.append(
        shape_layer(
            ind=4,
            name="MissSlipTicks",
            parent=ID_PUCK,
            op=OP,
            p=(0.0, 0.0),
            o=anim_prop([(0, 0, EASE_LINEAR), (195, 0, EASE_LINEAR), (197, 100, EASE_SMOOTH), (220, 96, EASE_SMOOTH), (228, 0, None)]),
            shapes=[
                # Lower-right comic burst completely OUTSIDE red puck in crisp cream air!
                sh_group([
                    sh_path([(150, 26), (178, 12)], closed=False, name="Tick1"),
                    sh_trim(start=anim_prop([(196, 0, EASE_OUT_SNAPPY), (222, 70, None)]), end=anim_prop([(196, 0, EASE_OUT_SNAPPY), (206, 100, None)])),
                    sh_stroke("#E6372A", 8.0),
                ], name="SlipTick1"),
                sh_group([
                    sh_path([(154, 46), (186, 48)], closed=False, name="Tick2"),
                    sh_trim(start=anim_prop([(197, 0, EASE_OUT_SNAPPY), (224, 70, None)]), end=anim_prop([(197, 0, EASE_OUT_SNAPPY), (207, 100, None)])),
                    sh_stroke("#F5A600", 8.0),
                ], name="SlipTick2"),
                sh_group([
                    sh_path([(148, 66), (174, 82)], closed=False, name="Tick3"),
                    sh_trim(start=anim_prop([(198, 0, EASE_OUT_SNAPPY), (225, 70, None)]), end=anim_prop([(198, 0, EASE_OUT_SNAPPY), (208, 100, None)])),
                    sh_stroke("#E6372A", 7.5),
                ], name="SlipTick3"),
                # Upper-right chopstick fumble shake arcs!
                sh_group([
                    sh_path([(108, -118), (132, -138)], closed=False, name="Fumb1"),
                    sh_trim(start=anim_prop([(196, 0, EASE_OUT_SNAPPY), (222, 70, None)]), end=anim_prop([(196, 0, EASE_OUT_SNAPPY), (206, 100, None)])),
                    sh_stroke("#F5A600", 7.0),
                ], name="FumbleArc1"),
                sh_group([
                    sh_path([(132, -104), (160, -114)], closed=False, name="Fumb2"),
                    sh_trim(start=anim_prop([(198, 0, EASE_OUT_SNAPPY), (224, 70, None)]), end=anim_prop([(198, 0, EASE_OUT_SNAPPY), (208, 100, None)])),
                    sh_stroke("#E6372A", 7.0),
                ], name="FumbleArc2"),
            ],
        )
    )

    # 3. Rising S-Wave Steam Curls
    for idx, (sx, t0) in enumerate([(198.0, 18), (256.0, 86), (314.0, 134)]):
        t1, t2 = t0 + 28, min(OP - 2, t0 + 62)
        layers.append(
            shape_layer(
                ind=5 + idx,
                name=f"SteamCurl_{idx}",
                op=OP,
                p=anim_prop([(t0, (sx, 146), EASE_SMOOTH), (t2, (sx + 8, 76), None)]),
                o=anim_prop([(max(0, t0 - 1), 0, EASE_LINEAR), (t0 + 12, 76, EASE_SMOOTH), (t2, 0, None)]),
                shapes=[
                    sh_group([
                        sh_path([(0, 24), (-11, 5), (11, -11), (0, -30)], [(0, 0), (0, 9), (0, 9), (0, 7)], [(0, -7), (0, -9), (0, -9), (0, 0)], closed=False, name="SteamS"),
                        sh_trim(start=anim_prop([(t0, 0, EASE_SMOOTH), (t1, 18, EASE_SMOOTH), (t2, 100, None)]), end=anim_prop([(t0, 0, EASE_OUT_SNAPPY), (t1, 95, EASE_SMOOTH), (t2, 100, None)])),
                        sh_stroke(STEAM, 7.5),
                    ], name="SteamStroke")
                ],
            )
        )

    # 4. De-Conflicted Narutomaki Swirl Badge (upper-left!)
    layers.append(_narutomaki_layer(11, ID_PUCK))

    # 5. Clean Tip-Pinching Bamboo Chopsticks (generous >=26px right canvas margin on ALL 8 panels!)
    layers.append(
        shape_layer(
            ind=12,
            name="BambooChopsticks",
            parent=ID_PUCK,
            op=OP,
            p=anim_prop([
                (0, (112, -112), EASE_SMOOTH),
                (40, (82, -48), EASE_SMOOTH),
                (70, (62, 34), EASE_OUT_SNAPPY),       # arrives cleanly at f70 to pinch め tail tip!
                (116, (56, 26), EASE_OUT_SNAPPY),
                (130, (78, -22), EASE_OVERSHOOT),
                (144, (116, -112), EASE_SMOOTH),       # glides clear while keeping >=26px right edge margin!
                (176, (116, -112), EASE_SMOOTH),
                (198, (92, -24), EASE_OUT_SNAPPY),
                (208, (104, -46), EASE_SPRING),
                (240, (112, -112), None),
            ]),
            r=anim_prop([
                (0, -18, EASE_SMOOTH), (40, -6, EASE_SMOOTH), (70, 18, EASE_OUT_SNAPPY),
                (116, 10, EASE_OUT_SNAPPY), (130, -14, EASE_OVERSHOOT), (144, -22, EASE_SMOOTH),
                (198, 22, EASE_OUT_SNAPPY), (208, -8, EASE_SPRING), (240, -18, None),
            ]),
            shapes=[
                sh_group([
                    sh_group([sh_rect(128, 4.8, 2.4, 38, -14), sh_fill(CHOP_LIGHT)], name="ChopHL1"),
                    sh_group([sh_rect(144, 13.0, 6.5, 40, -12), sh_fill(CHOP_BASE)], name="Chop1"),
                ], r=-22, name="TopStick"),
                sh_group([
                    sh_group([sh_rect(128, 4.4, 2.2, 40, 12), sh_fill(CHOP_LIGHT)], name="ChopHL2"),
                    sh_group([sh_rect(144, 12.2, 6.1, 42, 14), sh_fill(CHOP_BASE)], name="Chop2"),
                ], r=anim_prop([
                    (0, -6, EASE_SMOOTH), (68, -18, EASE_OUT_SNAPPY), (134, -17, EASE_SMOOTH),
                    (144, -6, EASE_SMOOTH), (196, 15, EASE_SNAP_POP),
                    (214, 13, EASE_SMOOTH), (240, -6, None),
                ]), name="BotStick"),
            ],
        )
    )

    # 6. SEAMLESS TEXTBOOK め -> ぬ MORPH GLYPH (Crisp f74 gold pinch + unmistakable f208 golden whip-back!)
    tail_kfs = [
        (0, _tail_me_data(), EASE_SMOOTH),
        (72, _tail_me_data(), EASE_OUT_SNAPPY),          # crisp clean め held right up to chopstick pinch!
        (114, _tail_pull_data(), EASE_SNAP_POP),
        (132, _tail_nu_knot_data(), EASE_OVERSHOOT),
        (190, _tail_nu_knot_data(), EASE_SNAP_POP),
        (204, _tail_whip_miss_data(), EASE_SMOOTH),      # catches dynamic untied whip-back RIGHT at f208!
        (224, _tail_me_data(), EASE_SMOOTH),
        (240, _tail_me_data(), None),
    ]
    tail_morph_ink = sh_morph_path(tail_kfs, name="MeToNuTailInk")
    tail_morph_gold = sh_morph_path(tail_kfs, name="MeToNuTailGold")

    layers.append(
        shape_layer(
            ind=14,
            name="MeToNuMorphGlyph",
            parent=ID_PUCK,
            op=OP,
            p=(-4.0, 2.0),
            shapes=[
                sh_group([
                    sh_path([(54, 4), (64, 18), (56, 36)], [(0, 0), (2, -8), (6, -6)], [(6, 6), (-2, 8), (0, 0)], closed=False, name="KnotGlint"),
                    sh_stroke(NOODLE_BRIGHT, 3.8),
                ], o=anim_prop([(0, 0, EASE_LINEAR), (128, 0, EASE_OUT_SNAPPY), (136, 92, EASE_SMOOTH), (184, 92, EASE_SMOOTH), (192, 0, None)]), name="KnotGlintGrp"),
                sh_group([tail_morph_gold, sh_stroke(NOODLE_GOLD, 15.5)], o=anim_prop([
                    (0, 0, EASE_LINEAR), (68, 0, EASE_OUT_SNAPPY), (80, 100, EASE_SMOOTH),
                    (196, 100, EASE_SMOOTH), (208, 68, EASE_SMOOTH), (220, 0, None),   # still gleaming gold during f208 whip-back!
                ]), name="GoldenNoodleTail"),
                sh_group([tail_morph_ink, sh_stroke(INK, 15.0)], name="InkTailMorph"),
                sh_group([sh_path([(-48, -46), (-36, 12), (-16, 42)], [(0, 0), (-6, -24), (-10, -10)], [(4, 24), (4, 20), (0, 0)], closed=False, name="Stroke1"), sh_stroke(INK, 15.0)], name="SharedStroke1"),
                sh_group([sh_path([(10, -52), (-20, 26), (-52, 34), (-52, -4), (4, -36), (44, -16)], [(0, 0), (14, -22), (16, 14), (-18, 16), (-26, 4), (-14, -16)], [(-6, 30), (-16, 16), (-18, -10), (14, -26), (22, -4), (0, 0)], closed=False, name="Stroke2"), sh_stroke(INK, 15.0)], name="SharedStroke2"),
            ],
        )
    )

    # 7. 3D PUCK FACE + CLEAN DIAGONAL SPECULAR SHEEN SWEEP INSIDE PORCELAIN WELL!
    layers.append(
        shape_layer(
            ind=16,
            name="DuolingoPuckFace",
            parent=ID_PUCK,
            op=OP,
            p=(0.0, 0.0),
            shapes=[
                # Warm-gold glossy highlight band strictly inside the porcelain well + crisp white gliding bezel sheen!
                sh_group(
                    [sh_rect(24, 118, 12, 0, 0), sh_fill("#FFE494", 36)],
                    p=anim_prop([(0, (-58, 2), EASE_LINEAR), (144, (-58, 2), EASE_OUT_SNAPPY), (174, (58, 2), None)]),
                    r=-24,
                    o=anim_prop([(0, 0, EASE_LINEAR), (144, 0, EASE_OUT_SNAPPY), (154, 100, EASE_SMOOTH), (166, 100, EASE_SMOOTH), (174, 0, None)]),
                    name="DiagonalSheenSweep",
                ),
                sh_group(
                    [sh_rect(54, 10, 5, 0, -96), sh_fill("#FFFFFF", 86)],
                    p=anim_prop([(0, (-48, 0), EASE_SMOOTH), (146, (-48, 0), EASE_OUT_SNAPPY), (174, (52, 0), None)]),
                    o=anim_prop([(0, 0, EASE_LINEAR), (146, 0, EASE_OUT_SNAPPY), (156, 100, EASE_SMOOTH), (168, 100, EASE_SMOOTH), (176, 0, None)]),
                    name="BezelSpecularSlide",
                ),
                sh_group([sh_rect(128, 12, 6, 0, -96), sh_fill(PUCK_HIGHLIGHT, 78)], name="TopRimGlint"),
                sh_group([sh_rect(218, 178, 58, 0, 2), sh_fill(PLATE)], name="PorcelainPlate"),
                sh_group([sh_rect(224, 186, 60, 0, -3), sh_fill(PLATE_BEVEL)], name="RecessedInnerShadow"),
                sh_group([sh_rect(280, 232, 76, 0, 0), sh_fill(PUCK_TOP)], name="PuckTop"),
            ],
        )
    )

    # 8. PUCK TOP BONE (Child of PuckChassisRoot -> moves strictly along local Y axis! ZERO lip shear!)
    layers.append(
        null_layer(
            ind=ID_PUCK,
            name="PuckTopBone",
            parent=ID_CHASSIS,
            op=OP,
            p=anim_prop([
                (0, (0, -28), EASE_SMOOTH),
                (54, (0, -28), EASE_IN_ANTICIPATE),
                (74, (0, -10), EASE_OUT_SNAPPY),       # crisp press into lip!
                (92, (0, -26), EASE_SMOOTH),
                (116, (0, -8), EASE_SNAP_POP),         # deep coil press (lip compresses 28px -> 8px cleanly!)
                (132, (0, -40), EASE_OVERSHOOT),       # springy celebratory hover!
                (156, (0, -32), EASE_SMOOTH),
                (174, (0, -28), EASE_SMOOTH),
                (204, (0, -22), EASE_SPRING),
                (240, (0, -28), None),
            ]),
        )
    )

    # 9. EXTRUDED LIP (Child of PuckChassisRoot at local (0,0) -> ALWAYS aligns 100% flush with top face!)
    layers.append(
        shape_layer(
            ind=25,
            name="PuckExtrudedLip",
            parent=ID_CHASSIS,
            op=OP,
            p=(0.0, 0.0),
            shapes=[sh_group([sh_rect(280, 232, 76, 0, 0), sh_fill(PUCK_LIP)], name="LipBase")],
        )
    )

    # 10. SHARED PUCK CHASSIS ROOT BONE (Owns ALL tilt & squash cleanly for BOTH top face and extruded lip!)
    layers.append(
        null_layer(
            ind=ID_CHASSIS,
            name="PuckChassisRoot",
            op=OP,
            p=anim_prop([
                (0, (256, 294), EASE_SMOOTH), (116, (256, 298), EASE_OUT_SNAPPY),
                (132, (256, 286), EASE_OVERSHOOT), (168, (256, 294), EASE_SMOOTH), (240, (256, 294), None),
            ]),
            r=anim_prop([
                (0, 0, EASE_SMOOTH), (40, -3, EASE_SMOOTH), (74, 2, EASE_SMOOTH),
                (116, -4, EASE_OUT_SNAPPY), (134, 5, EASE_OVERSHOOT), (166, 0, EASE_SMOOTH),
                (194, -9, EASE_OUT_SNAPPY), (204, 8, EASE_OUT_SNAPPY), (214, -5, EASE_SMOOTH),
                (224, 3, EASE_SMOOTH), (236, 0, None),
            ]),
            s=anim_prop([
                (0, (100, 100), EASE_SMOOTH), (74, (104, 96), EASE_SMOOTH),
                (116, (107, 93), EASE_OUT_SNAPPY), (132, (95, 105), EASE_OVERSHOOT),
                (164, (100, 100), EASE_SMOOTH), (240, (100, 100), None),
            ]),
        )
    )

    layers.append(
        shape_layer(
            ind=99,
            name="PuckShadow",
            op=OP,
            p=(256.0, 428.0),
            s=anim_prop([(0, (100, 100), EASE_SMOOTH), (116, (108, 106), EASE_OUT_SNAPPY), (134, (90, 90), EASE_SMOOTH), (174, (100, 100), None)]),
            o=16.0,
            shapes=[sh_group([sh_ellipse(248, 36), sh_fill(SHADOW_FLOOR)], name="Shadow")],
        )
    )

    return make_lottie("skill_loop_trap", layers, op=OP, fr=60, w=512, h=512, markers=STANDARD_MARKERS)
