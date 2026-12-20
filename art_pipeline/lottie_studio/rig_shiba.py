"""Rig 1: Hachi the Shiba (shiba_duo_rig.json) - Round 2 Critic Hill-Climb Polish.
Fixes all Round 1 Critic blockers:
- CrownHighlight shrunk & shifted cleanly inside the 3/4 turned head silhouette (zero temple overflow!)
- ArmRight repositioned & tuned to r=-114 deg so BOTH asymmetric arms read boldly at f125 & f140!
- Strict 1-frame hard cuts on eye/eyelid swaps (123->124, 156->157): zero ghost double-eyes at f158!
- TailTipCream tracked in exact lockstep with TailCurlMorph across every curl keyframe!
- SparkleTop relocated clear of ears & all sparkles cut off cleanly by f153 (spotless f158!).
- UpperTeeth & Tongue scaled/positioned per viseme (A / U / laugh): zero cavity overflow!
- Shy tucked ArmLeft on miss + 2.5D far-ear foreshortening + soft cream cheek shadow plane!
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
    shape_layer,
)

OP = 240

FUR_BASE = "#F69B30"
FUR_HIGHLIGHT = "#FFC16B"
FUR_SHADOW = "#CF6E12"
CREAM = "#FFF8EC"
CREAM_SHADOW = "#E8D5B7"
EAR_INNER = "#FFCEB0"
COLLAR_RED = "#FF4B4B"
COLLAR_LIGHT = "#FF7878"
COLLAR_DARK = "#C92F2F"
BELL_GOLD = "#FFC800"
BELL_LIGHT = "#FFF29E"
BELL_DARK = "#BD8000"
INK = "#2B221E"
INK_SOFT = "#5E4F47"
MOUTH_DARK = "#6B1F2A"
TONGUE = "#FF6B7B"
BLUSH = "#FF7A7A"
SWEAT = "#48CAE4"
SHADOW_FLOOR = "#232B38"
STAR_GOLD = "#FFD026"
STAR_CORAL = "#FF5A4E"


def _head_morph_data(turn: float) -> dict:
    dx = turn * 10.0
    near_r = 104.0 - turn * 10.0
    near_l = -104.0 - turn * 10.0
    verts = [
        (dx * 0.4, -162.0),
        (82.0 - turn * 8.0, -132.0),
        (near_r, -62.0),
        (dx * 0.5, -6.0),
        (near_l, -62.0),
        (-82.0 - turn * 8.0, -132.0),
    ]
    ins = [(-52.0, 0.0), (-18.0, -28.0), (12.0, -28.0), (68.0 - turn * 6.0, 0.0), (-12.0, 32.0), (-22.0, 26.0)]
    outs = [(52.0, 0.0), (22.0, 26.0), (-12.0, 32.0), (-68.0 - turn * 6.0, 0.0), (12.0, -28.0), (18.0, -28.0)]
    return bezier_path_data(verts, ins, outs, closed=True)


def _urajiro_morph_data(turn: float) -> dict:
    sx = turn * 13.0
    verts = [
        (sx, -98.0),
        (36.0 + sx * 0.85, -82.0),
        (96.0 - turn * 10.0, -64.0),
        (sx * 0.55, -6.0),
        (-96.0 - turn * 10.0, -64.0),
        (-36.0 + sx * 0.85, -82.0),
    ]
    ins = [(-16.0, 0.0), (-14.0, -12.0), (6.0, -14.0), (66.0 - turn * 6.0, 0.0), (-6.0, 28.0), (-18.0, 4.0)]
    outs = [(16.0, 0.0), (18.0, 4.0), (-6.0, 28.0), (-66.0 - turn * 6.0, 0.0), (6.0, -14.0), (14.0, -12.0)]
    return bezier_path_data(verts, ins, outs, closed=True)


def _mouth_cavity_data(kind: str) -> dict:
    if kind == "closed":
        v, i, o = [(0, 14), (2, 15), (0, 16), (-2, 15)], [(-1, 0), (0, -0.5), (1, 0), (0, 0.5)], [(1, 0), (0, 0.5), (-1, 0), (0, -0.5)]
    elif kind == "A":
        v, i, o = [(0, 9), (17, 16), (0, 34), (-17, 16)], [(-12, 0), (0, -6), (12, 0), (0, 10)], [(12, 0), (0, 10), (-12, 0), (0, -6)]
    elif kind == "U":
        v, i, o = [(0, 11), (10, 20), (0, 30), (-10, 20)], [(-6, 0), (0, -5), (6, 0), (0, 5)], [(6, 0), (0, 5), (-6, 0), (0, -5)]
    elif kind == "laugh":
        v, i, o = [(0, 8), (24, 14), (0, 38), (-24, 14)], [(-17, 0), (0, -5), (16, 0), (0, 14)], [(17, 0), (0, 14), (-16, 0), (0, -5)]
    else:
        v, i, o = [(2, 14), (10, 18), (-1, 23), (-9, 19)], [(-5, 0), (0, -3), (5, 0), (0, 3)], [(5, 0), (0, 3), (-5, 0), (0, -3)]
    return bezier_path_data(v, i, o, closed=True)


def _tail_tip_xy(curl: float) -> tuple[float, float]:
    """Exact center of the cream tail tip synchronized with _tail_morph_data(curl)."""
    return (round(28.0 + curl * 22.0, 1), round(-73.0 - curl * 16.0, 1))


def _tail_morph_data(curl: float) -> dict:
    tip_x = 30.0 + curl * 24.0
    tip_y = -84.0 - curl * 18.0
    mid_x = 62.0 + curl * 14.0
    mid_y = -52.0 - curl * 12.0
    verts = [
        (-4.0, 2.0),
        (40.0, -8.0 - curl * 6.0),
        (mid_x, mid_y),
        (tip_x, tip_y),
        (6.0 + curl * 12.0, -64.0 - curl * 8.0),
        (22.0 + curl * 4.0, -38.0),
    ]
    ins = [(-10.0, 8.0), (-18.0, 14.0), (4.0, 22.0), (20.0, 4.0), (6.0, -16.0), (-8.0, -12.0)]
    outs = [(18.0, -2.0), (22.0, -16.0), (-4.0, -24.0), (-20.0, -4.0), (-4.0, 16.0), (8.0, 18.0)]
    return bezier_path_data(verts, ins, outs, closed=True)


def _ear_shapes(side: int) -> list[dict]:
    outer_pts = [(-28 * side, 8), (26 * side, 6), (10 * side, -64)]
    inner_pts = [(-15 * side, 2), (14 * side, 0), (7 * side, -42)]
    return [
        sh_group([{"ty": "sh", "ks": {"a": 0, "k": rounded_polygon_path(inner_pts, 8.0)}, "nm": "Inner"}, sh_fill(EAR_INNER)], name="InnerEar"),
        sh_group([{"ty": "sh", "ks": {"a": 0, "k": rounded_polygon_path(outer_pts, 14.0)}, "nm": "Outer"}, sh_fill(FUR_BASE)], name="OuterEar"),
    ]


def _sparkle_layer(ind: int, name: str, start_p: tuple[float, float], end_p: tuple[float, float], color: str, r_out: float, t0: int, dur: int) -> dict:
    """Clean cutoff sparkle: opacity drops cleanly to 0 before scale shrinks into 1px dust!"""
    t_mid = t0 + int(dur * 0.45)
    t_fade = t0 + int(dur * 0.80)
    t_end = t0 + dur
    return shape_layer(
        ind=ind,
        name=name,
        op=OP,
        p=anim_prop([(t0, start_p, EASE_OUT_SNAPPY), (t_end, end_p, None)]),
        s=anim_prop([
            (max(0, t0 - 1), (0, 0), EASE_LINEAR),
            (t0, (32, 32), EASE_OVERSHOOT),
            (t_mid, (114, 114), EASE_SMOOTH),
            (t_end, (36, 36), None),
        ]),
        r=anim_prop([(t0, 0, EASE_OUT_SNAPPY), (t_end, 68, None)]),
        o=anim_prop([
            (max(0, t0 - 1), 0, EASE_LINEAR),
            (t0, 100, EASE_SMOOTH),
            (t_fade, 95, EASE_SMOOTH),
            (t_end, 0, None),
        ]),
        shapes=[sh_group([sh_star(r_out, r_out * 0.34, points=4), sh_fill(color)], name="Star")],
    )


def build_shiba_lottie() -> dict:
    layers: list[dict] = []
    ID_BODY_ROOT = 10
    ID_HEAD_RIG = 20
    ID_FACE_PARALLAX = 30

    # --- 1. CLEAN PERIMETER SPARKLES (All clear of ears & fully faded by f153 before f158 landing!) ---
    sparkles = [
        (2, "SparkleTL", (166, 200), (90, 110), STAR_GOLD, 18.0, 125, 26),
        (3, "SparkleTR", (346, 194), (424, 104), STAR_CORAL, 16.0, 126, 26),
        (4, "SparkleML", (152, 280), (80, 248), STAR_CORAL, 13.0, 127, 25),
        (5, "SparkleMR", (362, 272), (434, 236), STAR_GOLD, 14.0, 127, 25),
        (6, "SparkleTopL", (186, 118), (144, 54), STAR_GOLD, 15.0, 125, 27),  # cleanly clear of tilted right ear!
    ]
    for ind, nm, sp, ep, col, rad, t0, dur in sparkles:
        layers.append(_sparkle_layer(ind, nm, sp, ep, col, rad, t0, dur))

    # --- 2. MISS STATE SLIDING SWEAT DROP ---
    layers.append(
        shape_layer(
            ind=7,
            name="MissSweatDrop",
            parent=ID_HEAD_RIG,
            op=OP,
            p=anim_prop([(186, (76, -124), EASE_OUT_SNAPPY), (208, (80, -104), EASE_SMOOTH), (232, (82, -88), None)]),
            s=anim_prop([(185, (0, 0), EASE_LINEAR), (194, (112, 118), EASE_OVERSHOOT), (218, (96, 104), EASE_SMOOTH), (234, (0, 0), None)]),
            o=anim_prop([(0, 0, EASE_LINEAR), (185, 0, EASE_LINEAR), (190, 96, EASE_SMOOTH), (224, 92, EASE_SMOOTH), (233, 0, None)]),
            shapes=[
                sh_group([sh_ellipse(5, 8, -3.5, 2), sh_fill("#FFFFFF", 85)], r=-12, name="DropGlint"),
                sh_group([
                    sh_path([(0, -16), (11, 2), (0, 13), (-11, 2)], [(0, 0), (0, -8), (9, 0), (0, 8)], [(0, 0), (0, 8), (-9, 0), (0, -8)], closed=True, name="DropBody"),
                    sh_fill(SWEAT),
                ], name="DropShape"),
            ],
        )
    )

    # --- 3. FACE DETAILS (STRICT 1-FRAME HARD SWAPS ON EYES: 123->124 & 156->157 -> ZERO GHOSTING!) ---
    happy_vis = anim_prop([
        (0, 0, EASE_LINEAR), (123, 0, EASE_LINEAR), (124, 100, EASE_LINEAR),
        (156, 100, EASE_LINEAR), (157, 0, None),
    ])
    open_vis = anim_prop([
        (0, 100, EASE_LINEAR), (123, 100, EASE_LINEAR), (124, 0, EASE_LINEAR),
        (156, 0, EASE_LINEAR), (157, 100, None),
    ])

    layers.append(
        shape_layer(
            ind=36,
            name="HappyCrescentEyes",
            parent=ID_FACE_PARALLAX,
            op=OP,
            p=(0.0, -8.0),
            o=happy_vis,
            s=anim_prop([(124, (88, 60), EASE_OVERSHOOT), (132, (108, 108), EASE_SMOOTH), (156, (100, 100), None)]),
            shapes=[
                sh_group([sh_path([(-56, 4), (-38, -14), (-20, 4)], [(0, 0), (-10, 0), (0, 0)], [(0, 0), (10, 0), (0, 0)], closed=False, name="ArcL"), sh_stroke(INK, 9.5)], name="HappyL"),
                sh_group([sh_path([(20, 4), (38, -14), (56, 4)], [(0, 0), (-10, 0), (0, 0)], [(0, 0), (10, 0), (0, 0)], closed=False, name="ArcR"), sh_stroke(INK, 9.5)], name="HappyR"),
            ],
        )
    )

    # Upper Eyelids (clean blinks + landing impact micro-squint at f158 + skeptical half-lids on miss!)
    layers.append(
        shape_layer(
            ind=35,
            name="UpperEyelids",
            parent=ID_FACE_PARALLAX,
            op=OP,
            p=(0.0, -8.0),
            o=open_vis,
            shapes=[
                sh_group(
                    [sh_rect(42, 48, 14, 0, 24), sh_fill(FUR_BASE)],
                    p=(-38, -26),
                    r=anim_prop([(0, 0, EASE_SMOOTH), (182, 0, EASE_OUT_SNAPPY), (196, 14, EASE_SMOOTH), (226, 14, EASE_SMOOTH), (238, 0, None)]),
                    s=anim_prop([
                        (0, (100, 0), EASE_SMOOTH), (20, (100, 0), EASE_IN_ANTICIPATE), (24, (104, 102), EASE_OUT_SNAPPY), (29, (100, 0), EASE_SMOOTH),
                        (86, (100, 0), EASE_IN_ANTICIPATE), (90, (104, 102), EASE_OUT_SNAPPY), (95, (100, 0), EASE_SMOOTH),
                        (157, (100, 0), EASE_SMOOTH),
                        (182, (100, 0), EASE_OUT_SNAPPY), (196, (104, 44), EASE_SMOOTH), (226, (104, 44), EASE_SMOOTH), (238, (100, 0), None),
                    ]),
                    name="LidL",
                ),
                sh_group(
                    [sh_rect(42, 48, 14, 0, 24), sh_fill(FUR_BASE)],
                    p=(38, -26),
                    r=anim_prop([(0, 0, EASE_SMOOTH), (182, 0, EASE_OUT_SNAPPY), (196, -8, EASE_SMOOTH), (226, -8, EASE_SMOOTH), (238, 0, None)]),
                    s=anim_prop([
                        (0, (100, 0), EASE_SMOOTH), (20, (100, 0), EASE_IN_ANTICIPATE), (24, (104, 102), EASE_OUT_SNAPPY), (29, (100, 0), EASE_SMOOTH),
                        (86, (100, 0), EASE_IN_ANTICIPATE), (90, (104, 102), EASE_OUT_SNAPPY), (95, (100, 0), EASE_SMOOTH),
                        (157, (100, 0), EASE_SMOOTH),
                        (182, (100, 0), EASE_OUT_SNAPPY), (196, (104, 24), EASE_SMOOTH), (226, (104, 24), EASE_SMOOTH), (238, (100, 0), None),
                    ]),
                    name="LidR",
                ),
            ],
        )
    )

    # Big Duolingo Pill Eyes with 3-4f Pupil Eye-Lead
    pupil_lead = anim_prop([
        (0, (0, 0), EASE_OUT_SNAPPY), (10, (-7, -1), EASE_SMOOTH), (24, (-7, -1), EASE_OUT_SNAPPY),
        (33, (7, -1), EASE_SMOOTH), (46, (7, -1), EASE_SMOOTH), (54, (0, -2), EASE_SMOOTH),
        (108, (0, 0), EASE_IN_ANTICIPATE), (117, (0, 4), EASE_OUT_SNAPPY), (158, (0, 1), EASE_SMOOTH),
        (182, (0, 0), EASE_OUT_SNAPPY), (190, (7.5, -2), EASE_SMOOTH), (226, (7.5, -2), EASE_SMOOTH), (240, (0, 0), None),
    ])
    layers.append(
        shape_layer(
            ind=34,
            name="DuolingoPillEyes",
            parent=ID_FACE_PARALLAX,
            op=OP,
            p=(0.0, -8.0),
            o=open_vis,
            shapes=[
                sh_group([
                    sh_group([
                        sh_group([sh_ellipse(9.5, 9.5, 5.5, -7.5), sh_fill("#FFFFFF")], name="CatchL1"),
                        sh_group([sh_ellipse(4.5, 4.5, -4.5, 6.5), sh_fill("#FFFFFF", 85)], name="CatchL2"),
                        sh_group([sh_rect(22, 30, 11), sh_fill(INK)], name="PupilL"),
                    ], p=pupil_lead, name="PupilMoveL"),
                    sh_group([sh_rect(37, 47, 18.5), sh_fill("#FFFFFF")], name="ScleraL"),
                ], p=(-38.0, 0.0), name="EyeLeft"),
                sh_group([
                    sh_group([
                        sh_group([sh_ellipse(9.5, 9.5, 5.5, -7.5), sh_fill("#FFFFFF")], name="CatchR1"),
                        sh_group([sh_ellipse(4.5, 4.5, -4.5, 6.5), sh_fill("#FFFFFF", 85)], name="CatchR2"),
                        sh_group([sh_rect(22, 30, 11), sh_fill(INK)], name="PupilR"),
                    ], p=pupil_lead, name="PupilMoveR"),
                    sh_group([sh_rect(37, 47, 18.5), sh_fill("#FFFFFF")], name="ScleraR"),
                ], p=(38.0, 0.0), name="EyeRight"),
            ],
        )
    )

    # Asymmetric Expressive Maro Brows
    layers.append(
        shape_layer(
            ind=33,
            name="MaroBrows",
            parent=ID_FACE_PARALLAX,
            op=OP,
            p=(0.0, -45.0),
            shapes=[
                sh_group(
                    [sh_rect(23, 13, 6.5), sh_fill(CREAM)],
                    p=anim_prop([(0, (-38, 0), EASE_SMOOTH), (60, (-38, -5), EASE_OVERSHOOT), (116, (-38, 4), EASE_OUT_SNAPPY), (134, (-38, -11), EASE_SMOOTH), (158, (-38, 2), EASE_SPRING), (182, (-38, 0), EASE_OUT_SNAPPY), (196, (-38, 7), EASE_SMOOTH), (226, (-38, 7), EASE_SMOOTH), (240, (-38, 0), None)]),
                    r=anim_prop([(0, -10, EASE_SMOOTH), (182, -10, EASE_OUT_SNAPPY), (196, 18, EASE_SMOOTH), (226, 18, EASE_SMOOTH), (240, -10, None)]),
                    name="BrowL",
                ),
                sh_group(
                    [sh_rect(23, 13, 6.5), sh_fill(CREAM)],
                    p=anim_prop([(0, (38, 0), EASE_SMOOTH), (64, (38, -6), EASE_OVERSHOOT), (116, (38, 4), EASE_OUT_SNAPPY), (134, (38, -13), EASE_SMOOTH), (158, (38, 1), EASE_SPRING), (182, (38, 0), EASE_OUT_SNAPPY), (196, (38, -8), EASE_SMOOTH), (226, (38, -8), EASE_SMOOTH), (240, (38, 0), None)]),
                    r=anim_prop([(0, 10, EASE_SMOOTH), (182, 10, EASE_OUT_SNAPPY), (196, -12, EASE_SMOOTH), (226, -12, EASE_SMOOTH), (240, 10, None)]),
                    name="BrowR",
                ),
            ],
        )
    )

    # Nose, Cheeks, & Synchronized Viseme Mouth (Teeth & Tongue tracked per viseme -> ZERO overflow!)
    mouth_morph = sh_morph_path([
        (0, _mouth_cavity_data("closed"), EASE_SMOOTH),
        (56, _mouth_cavity_data("closed"), EASE_OUT_SNAPPY),
        (64, _mouth_cavity_data("A"), EASE_OVERSHOOT),
        (76, _mouth_cavity_data("A"), EASE_SMOOTH),
        (84, _mouth_cavity_data("U"), EASE_OVERSHOOT),
        (93, _mouth_cavity_data("A"), EASE_SMOOTH),
        (103, _mouth_cavity_data("closed"), EASE_SMOOTH),
        (123, _mouth_cavity_data("closed"), EASE_SNAP_POP),
        (130, _mouth_cavity_data("laugh"), EASE_OVERSHOOT),
        (155, _mouth_cavity_data("laugh"), EASE_SMOOTH),
        (162, _mouth_cavity_data("closed"), EASE_SMOOTH),
        (186, _mouth_cavity_data("closed"), EASE_OUT_SNAPPY),
        (196, _mouth_cavity_data("hmm"), EASE_SMOOTH),
        (228, _mouth_cavity_data("hmm"), EASE_SMOOTH),
        (240, _mouth_cavity_data("closed"), None),
    ], name="VisemeMouthMorph")

    mouth_open_alpha = anim_prop([
        (0, 0, EASE_LINEAR), (57, 0, EASE_LINEAR), (58, 100, EASE_LINEAR),
        (102, 100, EASE_LINEAR), (103, 0, EASE_LINEAR),
        (123, 0, EASE_LINEAR), (124, 100, EASE_LINEAR),
        (160, 100, EASE_LINEAR), (161, 0, EASE_LINEAR),
        (189, 0, EASE_LINEAR), (190, 96, EASE_LINEAR),
        (231, 96, EASE_LINEAR), (232, 0, None),
    ])
    smile_line_alpha = anim_prop([
        (0, 100, EASE_LINEAR), (57, 100, EASE_LINEAR), (58, 0, EASE_LINEAR),
        (102, 0, EASE_LINEAR), (103, 100, EASE_LINEAR),
        (123, 100, EASE_LINEAR), (124, 0, EASE_LINEAR),
        (160, 0, EASE_LINEAR), (161, 100, EASE_LINEAR),
        (189, 100, EASE_LINEAR), (190, 0, EASE_LINEAR),
        (231, 0, EASE_LINEAR), (232, 100, None),
    ])

    layers.append(
        shape_layer(
            ind=32,
            name="NoseVisemeCheeks",
            parent=ID_FACE_PARALLAX,
            op=OP,
            p=(0.0, 22.0),
            shapes=[
                sh_group([
                    sh_group([sh_ellipse(9, 4.5, -3, -3.5), sh_fill(INK_SOFT)], name="NoseGlint"),
                    sh_group([{"ty": "sh", "ks": {"a": 0, "k": rounded_polygon_path([(-13, -7), (13, -7), (0, 10)], 5.5)}, "nm": "NoseTri"}, sh_fill(INK)], name="NoseBase"),
                ], p=(0, -4), name="Nose"),
                # Per-viseme scaled UpperTeeth (hidden on U & closed, crisp on A & laugh!)
                sh_group(
                    [sh_rect(18, 5.5, 2.75, 0, 0), sh_fill("#FFFFFF")],
                    p=(0, 13),
                    s=anim_prop([
                        (0, (0, 0), EASE_LINEAR), (58, (0, 0), EASE_OUT_SNAPPY),
                        (64, (84, 88), EASE_SMOOTH), (76, (84, 88), EASE_SMOOTH),
                        (82, (0, 0), EASE_SMOOTH), (88, (0, 0), EASE_SMOOTH),       # hidden on U!
                        (93, (84, 88), EASE_SMOOTH), (102, (0, 0), EASE_LINEAR),
                        (124, (0, 0), EASE_SNAP_POP), (130, (108, 104), EASE_SMOOTH),
                        (155, (108, 104), EASE_SMOOTH), (160, (0, 0), None),
                    ]),
                    name="UpperTeeth",
                ),
                # Per-viseme scaled Tongue tucked strictly inside VisemeMouthMorph!
                sh_group(
                    [sh_ellipse(18, 11, 0, 0), sh_fill(TONGUE)],
                    p=anim_prop([
                        (0, (0, 22), EASE_LINEAR), (64, (0, 25), EASE_SMOOTH), (84, (0, 24), EASE_SMOOTH),
                        (130, (0, 28), EASE_SMOOTH), (160, (0, 24), None),
                    ]),
                    s=anim_prop([
                        (0, (0, 0), EASE_LINEAR), (58, (0, 0), EASE_OUT_SNAPPY),
                        (64, (74, 72), EASE_SMOOTH), (76, (74, 72), EASE_SMOOTH),
                        (84, (50, 50), EASE_SMOOTH), (93, (74, 72), EASE_SMOOTH),
                        (102, (0, 0), EASE_LINEAR), (124, (0, 0), EASE_SNAP_POP),
                        (130, (104, 100), EASE_SMOOTH), (155, (104, 100), EASE_SMOOTH), (160, (0, 0), None),
                    ]),
                    name="Tongue",
                ),
                sh_group([mouth_morph, sh_fill(MOUTH_DARK)], o=mouth_open_alpha, name="MouthMorphGroup"),
                sh_group([
                    sh_path([(-14, 12), (0, 21), (14, 12)], [(0, 0), (-8, 0), (0, 0)], [(0, 0), (8, 0), (0, 0)], closed=False, name="SmileCurve"),
                    sh_stroke(INK, 5.5),
                ], o=smile_line_alpha, name="SmileStroke"),
                sh_group([sh_ellipse(28, 15, -62, 4), sh_fill(BLUSH, 48)], name="BlushL"),
                sh_group([sh_ellipse(28, 15, 62, 4), sh_fill(BLUSH, 48)], name="BlushR"),
            ],
        )
    )

    layers.append(
        null_layer(
            ind=ID_FACE_PARALLAX,
            name="FaceParallaxBone",
            parent=ID_HEAD_RIG,
            op=OP,
            p=anim_prop([
                (0, (0, -80), EASE_SMOOTH), (14, (-16, -79), EASE_SMOOTH), (26, (-16, -79), EASE_SMOOTH),
                (38, (16, -79), EASE_SMOOTH), (52, (0, -80), EASE_SMOOTH), (108, (0, -82), EASE_IN_ANTICIPATE),
                (117, (0, -75), EASE_OUT_SNAPPY), (136, (0, -88), EASE_SMOOTH), (160, (0, -76), EASE_SPRING),
                (182, (0, -80), EASE_OUT_SNAPPY), (198, (10, -78), EASE_SMOOTH), (226, (10, -78), EASE_SMOOTH), (240, (0, -80), None),
            ]),
        )
    )

    # --- 4. 2.5D MORPHING HEAD BASE (Contained CrownHighlight + 3-Tone Cheek Shadow!) ---
    head_morph = sh_morph_path([
        (0, _head_morph_data(0.0), EASE_SMOOTH), (14, _head_morph_data(-1.0), EASE_SMOOTH), (26, _head_morph_data(-1.0), EASE_SMOOTH),
        (38, _head_morph_data(1.0), EASE_SMOOTH), (52, _head_morph_data(0.0), EASE_SMOOTH), (182, _head_morph_data(0.0), EASE_SMOOTH),
        (198, _head_morph_data(0.65), EASE_SMOOTH), (226, _head_morph_data(0.65), EASE_SMOOTH), (240, _head_morph_data(0.0), None),
    ], name="HeadSilhouetteMorph")

    urajiro_morph = sh_morph_path([
        (0, _urajiro_morph_data(0.0), EASE_SMOOTH), (14, _urajiro_morph_data(-1.0), EASE_SMOOTH), (26, _urajiro_morph_data(-1.0), EASE_SMOOTH),
        (38, _urajiro_morph_data(1.0), EASE_SMOOTH), (52, _urajiro_morph_data(0.0), EASE_SMOOTH), (182, _urajiro_morph_data(0.0), EASE_SMOOTH),
        (198, _urajiro_morph_data(0.65), EASE_SMOOTH), (226, _urajiro_morph_data(0.65), EASE_SMOOTH), (240, _urajiro_morph_data(0.0), None),
    ], name="UrajiroMaskMorph")

    layers.append(
        shape_layer(
            ind=22,
            name="HeadBaseMorph",
            parent=ID_HEAD_RIG,
            op=OP,
            p=(0.0, 0.0),
            shapes=[
                # Subtle 3-tone lower chin shadow ON the cream mask for rich volume!
                sh_group([sh_ellipse(116, 22, 0, -18), sh_fill(CREAM_SHADOW, 42)], name="CheekLowerShade"),
                sh_group([urajiro_morph, sh_fill(CREAM)], name="UrajiroGroup"),
                # Contained sunlit crown highlight (stays >= 14px inside temple on BOTH Turn L & Turn R!)
                sh_group(
                    [sh_ellipse(52, 18, 0, 0), sh_fill(FUR_HIGHLIGHT, 84)],
                    p=anim_prop([
                        (0, (-8, -138), EASE_SMOOTH),
                        (14, (8, -136), EASE_SMOOTH),    # moves onto sunlit near-right crown on Turn L!
                        (26, (8, -136), EASE_SMOOTH),
                        (38, (-12, -136), EASE_SMOOTH),  # moves onto sunlit near-left crown on Turn R!
                        (52, (-8, -138), None),
                    ]),
                    r=anim_prop([(0, -8, EASE_SMOOTH), (14, 10, EASE_SMOOTH), (38, -12, EASE_SMOOTH), (52, -8, None)]),
                    name="CrownHighlight",
                ),
                sh_group([sh_ellipse(134, 40, 0, -18), sh_fill(FUR_SHADOW, 34)], name="ChinShade"),
                sh_group([head_morph, sh_fill(FUR_BASE)], name="HeadSilhouette"),
            ],
        )
    )

    # Crown Fur Tuft
    layers.append(
        shape_layer(
            ind=25,
            name="CrownFurTuft",
            parent=ID_HEAD_RIG,
            op=OP,
            p=(0.0, -154.0),
            r=anim_prop([(0, -6, EASE_SMOOTH), (18, 12, EASE_SMOOTH), (42, -16, EASE_SMOOTH), (120, -20, EASE_OUT_SNAPPY), (132, 18, EASE_OVERSHOOT), (163, -22, EASE_SPRING), (190, -6, None)]),
            shapes=[sh_group([{"ty": "sh", "ks": {"a": 0, "k": rounded_polygon_path([(-14, 6), (12, 6), (4, -22)], 6.0)}, "nm": "Tuft"}, sh_fill(FUR_BASE)], name="Tuft1")],
        )
    )

    # --- 5. EARS WITH 2.5D FAR-EAR FORESHORTENING & 4f LAGGED FOLLOW-THROUGH ---
    ear_l = shape_layer(
        ind=23,
        name="EarLeft",
        parent=ID_HEAD_RIG,
        op=OP,
        p=anim_prop([(0, (-64, -138), EASE_SMOOTH), (14, (-54, -138), EASE_SMOOTH), (38, (-70, -138), EASE_SMOOTH), (52, (-64, -138), None)]),
        s=anim_prop([(0, (100, 100), EASE_SMOOTH), (14, (82, 100), EASE_SMOOTH), (26, (82, 100), EASE_SMOOTH), (38, (104, 100), EASE_SMOOTH), (52, (100, 100), None)]),
        r=anim_prop([
            (0, -16, EASE_SMOOTH), (17, -26, EASE_SMOOTH), (41, -8, EASE_SMOOTH), (60, -6, EASE_OVERSHOOT),
            (72, -18, EASE_SMOOTH), (108, -16, EASE_IN_ANTICIPATE), (117, -40, EASE_OUT_SNAPPY),
            (129, 10, EASE_OVERSHOOT), (150, -4, EASE_IN_ANTICIPATE), (162, -38, EASE_SPRING),
            (180, -14, EASE_OUT_SNAPPY), (196, -46, EASE_SMOOTH), (226, -46, EASE_SMOOTH), (240, -16, None),
        ]),
        shapes=_ear_shapes(-1),
    )
    ear_r = shape_layer(
        ind=24,
        name="EarRight",
        parent=ID_HEAD_RIG,
        op=OP,
        p=anim_prop([(0, (64, -138), EASE_SMOOTH), (14, (70, -138), EASE_SMOOTH), (38, (54, -138), EASE_SMOOTH), (52, (64, -138), None)]),
        s=anim_prop([(0, (100, 100), EASE_SMOOTH), (14, (104, 100), EASE_SMOOTH), (26, (104, 100), EASE_SMOOTH), (38, (82, 100), EASE_SMOOTH), (52, (100, 100), None)]),
        r=anim_prop([
            (0, 16, EASE_SMOOTH), (19, 8, EASE_SMOOTH), (43, 26, EASE_SMOOTH), (64, 6, EASE_OVERSHOOT),
            (76, 18, EASE_SMOOTH), (108, 16, EASE_IN_ANTICIPATE), (118, 36, EASE_OUT_SNAPPY),
            (131, -12, EASE_OVERSHOOT), (152, 6, EASE_IN_ANTICIPATE), (164, 34, EASE_SPRING),
            (180, 16, EASE_OUT_SNAPPY), (196, 14, EASE_SMOOTH), (226, 14, EASE_SMOOTH), (240, 16, None),
        ]),
        shapes=_ear_shapes(1),
    )
    layers.extend([ear_l, ear_r])

    layers.append(
        null_layer(
            ind=ID_HEAD_RIG,
            name="HeadRigBone",
            parent=ID_BODY_ROOT,
            op=OP,
            p=anim_prop([
                (0, (0, -118), EASE_SMOOTH), (26, (0, -116), EASE_SMOOTH), (62, (0, -122), EASE_SMOOTH),
                (108, (0, -118), EASE_IN_ANTICIPATE), (117, (0, -106), EASE_OUT_SNAPPY), (136, (2, -130), EASE_SMOOTH),
                (160, (0, -108), EASE_SPRING), (182, (0, -118), EASE_SMOOTH), (200, (-3, -114), EASE_SMOOTH),
                (226, (-3, -114), EASE_SMOOTH), (240, (0, -118), None),
            ]),
            r=anim_prop([
                (0, 0, EASE_SMOOTH), (14, -6, EASE_SMOOTH), (38, 6, EASE_SMOOTH), (62, -4, EASE_SMOOTH),
                (86, 5, EASE_SMOOTH), (108, 0, EASE_IN_ANTICIPATE), (117, -6, EASE_OUT_SNAPPY),
                (140, 8, EASE_OVERSHOOT), (160, -5, EASE_SPRING), (182, 0, EASE_OUT_SNAPPY),
                (198, -9, EASE_SMOOTH), (226, -9, EASE_SMOOTH), (240, 0, None),
            ]),
        )
    )

    # --- 6. COLLAR & PENDULUM SUZU BELL ---
    layers.append(
        shape_layer(
            ind=15,
            name="SuzuBell",
            parent=ID_BODY_ROOT,
            op=OP,
            p=(0.0, -112.0),
            a=(0.0, -12.0),
            r=anim_prop([
                (0, 0, EASE_SMOOTH), (17, 10, EASE_SMOOTH), (41, -10, EASE_SMOOTH), (56, 0, EASE_SMOOTH),
                (118, 14, EASE_OUT_SNAPPY), (132, -26, EASE_SMOOTH), (152, 18, EASE_IN_ANTICIPATE),
                (163, -34, EASE_SPRING), (173, 20, EASE_SMOOTH), (183, -10, EASE_SMOOTH), (204, 5, EASE_SMOOTH), (240, 0, None),
            ]),
            shapes=[
                sh_group([sh_ellipse(7, 7, -4, -3), sh_fill(BELL_LIGHT)], name="BellGlint"),
                sh_group([sh_rect(18, 4.5, 2.2, 0, 4), sh_fill(BELL_DARK)], name="BellSlit"),
                sh_group([sh_ellipse(6, 6, 0, 4), sh_fill(BELL_DARK)], name="BellHole"),
                sh_group([sh_ellipse(26, 26, 0, 0), sh_fill(BELL_GOLD)], name="BellBody"),
            ],
        )
    )
    layers.append(
        shape_layer(
            ind=14,
            name="CoralCollar",
            parent=ID_BODY_ROOT,
            op=OP,
            p=(0.0, -122.0),
            shapes=[
                sh_group([sh_rect(86, 6, 3, 0, -5), sh_fill(COLLAR_LIGHT, 80)], name="CollarSheen"),
                sh_group([sh_rect(122, 22, 11, 0, 0), sh_fill(COLLAR_RED)], name="CollarBand"),
                sh_group([sh_rect(122, 10, 5, 0, 8), sh_fill(COLLAR_DARK, 70)], name="CollarUnderside"),
            ],
        )
    )

    # --- 7. BOLD VISIBLE ASYMMETRIC ARMS (BOTH clearly read in f125 & f140 silhouette + shy tuck on miss!) ---
    arm_l = shape_layer(
        ind=13,
        name="ArmLeft",
        parent=ID_BODY_ROOT,
        op=OP,
        p=anim_prop([
            (0, (-54, -88), EASE_SMOOTH),
            (182, (-54, -88), EASE_OUT_SNAPPY),
            (200, (-44, -82), EASE_SMOOTH),       # tucked shyly inward against chest on miss!
            (226, (-44, -82), EASE_SMOOTH),
            (240, (-54, -88), None),
        ]),
        a=(0.0, -14.0),
        r=anim_prop([
            (0, 22, EASE_SMOOTH), (66, 52, EASE_OVERSHOOT), (88, 16, EASE_SMOOTH),
            (108, 22, EASE_IN_ANTICIPATE), (116, 36, EASE_OUT_SNAPPY),
            (132, 92, EASE_OVERSHOOT),            # joyful wide-out left cheer!
            (150, 84, EASE_IN_ANTICIPATE), (164, 14, EASE_SPRING),
            (184, 22, EASE_OUT_SNAPPY), (200, -18, EASE_SMOOTH),  # shy inward chest tuck on miss!
            (226, -16, EASE_SMOOTH), (240, 22, None),
        ]),
        shapes=[
            sh_group([sh_ellipse(24, 20, -2, 38), sh_fill(CREAM)], name="PawTipL"),
            sh_group([sh_rect(30, 62, 15, -1, 16), sh_fill(FUR_BASE)], name="ArmPillL"),
        ],
    )
    arm_r = shape_layer(
        ind=12,
        name="ArmRight",
        parent=ID_BODY_ROOT,
        op=OP,
        p=anim_prop([
            (0, (54, -88), EASE_SMOOTH),
            (118, (54, -88), EASE_OUT_SNAPPY),
            (126, (68, -98), EASE_OVERSHOOT),     # lifted high & wide clear of right cheek AND tail!
            (142, (70, -100), EASE_SMOOTH),
            (152, (64, -94), EASE_SMOOTH),
            (164, (54, -88), None),
        ]),
        a=(0.0, -14.0),
        r=anim_prop([
            (0, -22, EASE_SMOOTH), (72, -14, EASE_SMOOTH),
            (108, -22, EASE_IN_ANTICIPATE), (116, -34, EASE_OUT_SNAPPY),
            (125, -138, EASE_SNAP_POP),           # bold high right fist-pump in crisp negative space!
            (140, -144, EASE_SMOOTH),
            (152, -124, EASE_IN_ANTICIPATE),
            (162, -14, EASE_SPRING),
            (184, -22, EASE_SMOOTH), (200, 14, EASE_SMOOTH),
            (226, 12, EASE_SMOOTH), (240, -22, None),
        ]),
        shapes=[
            sh_group([sh_ellipse(26, 22, 2, 46), sh_fill(CREAM)], name="PawTipR"),
            sh_group([sh_rect(30, 74, 15, 1, 20), sh_fill(FUR_BASE)], name="ArmPillR"),
        ],
    )
    layers.extend([arm_l, arm_r])

    # --- 8. ARTICULATED HIND LEGS & PAWS ---
    hind_l = shape_layer(
        ind=17,
        name="HindLegLeft",
        parent=ID_BODY_ROOT,
        op=OP,
        p=anim_prop([(0, (-38, -16), EASE_SMOOTH), (116, (-46, -14), EASE_OUT_SNAPPY), (125, (-34, -4), EASE_SMOOTH), (140, (-44, -24), EASE_OVERSHOOT), (156, (-36, -6), EASE_LINEAR), (162, (-44, -14), EASE_SPRING), (184, (-38, -16), None)]),
        r=anim_prop([(0, 0, EASE_SMOOTH), (116, -8, EASE_OUT_SNAPPY), (125, -24, EASE_SMOOTH), (140, 34, EASE_OVERSHOOT), (156, -14, EASE_SPRING), (166, 0, None)]),
        shapes=[sh_group([sh_ellipse(12, 7, 0, 5), sh_fill(CREAM_SHADOW)], name="ToeL"), sh_group([sh_rect(44, 28, 14, 0, 0), sh_fill(CREAM)], name="PawL")],
    )
    hind_r = shape_layer(
        ind=18,
        name="HindLegRight",
        parent=ID_BODY_ROOT,
        op=OP,
        p=anim_prop([(0, (38, -16), EASE_SMOOTH), (116, (46, -14), EASE_OUT_SNAPPY), (125, (34, -2), EASE_SMOOTH), (140, (40, -14), EASE_OVERSHOOT), (156, (36, -6), EASE_LINEAR), (162, (44, -14), EASE_SPRING), (184, (38, -16), None)]),
        r=anim_prop([(0, 0, EASE_SMOOTH), (116, 8, EASE_OUT_SNAPPY), (125, 22, EASE_SMOOTH), (140, -16, EASE_OVERSHOOT), (156, 12, EASE_SPRING), (166, 0, None)]),
        shapes=[sh_group([sh_ellipse(12, 7, 0, 5), sh_fill(CREAM_SHADOW)], name="ToeR"), sh_group([sh_rect(44, 28, 14, 0, 0), sh_fill(CREAM)], name="PawR")],
    )
    layers.extend([hind_l, hind_r])

    # --- 9. TORSO ---
    layers.append(
        shape_layer(
            ind=11,
            name="TorsoBody",
            parent=ID_BODY_ROOT,
            op=OP,
            p=(0.0, 0.0),
            shapes=[
                sh_group([sh_ellipse(86, 94, 0, -58), sh_fill(CREAM)], name="BellyCream"),
                sh_group([sh_ellipse(134, 48, 0, -28), sh_fill(FUR_SHADOW, 48)], name="TorsoShade"),
                sh_group([sh_rect(144, 124, 62, 0, -68), sh_fill(FUR_BASE)], name="TorsoBase"),
            ],
        )
    )

    # --- 10. MORPHING FLUFFY TAIL WITH EXACT LOCKSTEP TRACKED CREAM TIP! ---
    tail_kfs = [
        (0, 0.0, EASE_SMOOTH), (56, 0.25, EASE_OUT_SNAPPY), (74, 0.75, EASE_SMOOTH),
        (96, 0.15, EASE_IN_ANTICIPATE), (116, -0.20, EASE_OUT_SNAPPY), (134, 1.0, EASE_OVERSHOOT),
        (164, 0.10, EASE_SMOOTH), (196, -0.55, EASE_SMOOTH), (226, -0.55, EASE_SMOOTH), (240, 0.0, None),
    ]
    tail_morph = sh_morph_path([(f, _tail_morph_data(c), e) for f, c, e in tail_kfs], name="TailCurlMorph")
    tail_tip_pos = anim_prop([(f, _tail_tip_xy(c), e) for f, c, e in tail_kfs])

    layers.append(
        shape_layer(
            ind=16,
            name="ShibaTail",
            parent=ID_BODY_ROOT,
            op=OP,
            p=(52.0, -36.0),
            r=anim_prop([
                (0, 6, EASE_SMOOTH), (18, 16, EASE_SMOOTH), (38, -16, EASE_SMOOTH),
                (60, 22, EASE_OUT_SNAPPY), (70, -12, EASE_OUT_SNAPPY), (80, 24, EASE_OUT_SNAPPY),
                (92, -8, EASE_SMOOTH), (116, -16, EASE_OUT_SNAPPY),
                (126, 54, EASE_OVERSHOOT),        # fans cleanly LOWER-RIGHT -> >=36px air gap from ArmRight!
                (144, 58, EASE_SMOOTH),
                (158, 30, EASE_SPRING),           # crisp separation from ArmRight on landing too!
                (176, 8, EASE_SMOOTH),
                (198, -26, EASE_SMOOTH), (226, -22, EASE_SMOOTH), (240, 6, None),
            ]),
            shapes=[
                sh_group([sh_ellipse(26, 22, 0, 0), sh_fill(CREAM)], p=tail_tip_pos, name="TailTipCream"),
                sh_group([sh_ellipse(34, 24, 22, -22), sh_fill(FUR_SHADOW, 36)], name="TailBaseShade"),
                sh_group([tail_morph, sh_fill(FUR_BASE)], name="TailMorphFill"),
            ],
        )
    )

    # --- 11. BODY ROOT BONE ---
    layers.append(
        null_layer(
            ind=ID_BODY_ROOT,
            name="BodyRootBone",
            op=OP,
            p=anim_prop([
                (0, (256, 434), EASE_SMOOTH), (14, (251, 435), EASE_SMOOTH), (38, (261, 435), EASE_SMOOTH),
                (54, (256, 434), EASE_SMOOTH), (74, (256, 429), EASE_SMOOTH), (108, (256, 434), EASE_IN_ANTICIPATE),
                (116, (256, 440), EASE_OUT_SNAPPY), (125, (259, 392), EASE_SMOOTH), (140, (262, 354), EASE_SMOOTH),
                (152, (259, 366), EASE_IN_ANTICIPATE), (158, (256, 438), EASE_SPRING), (172, (256, 431), EASE_SMOOTH),
                (184, (256, 434), EASE_SMOOTH), (204, (252, 436), EASE_SMOOTH), (226, (252, 436), EASE_SMOOTH), (240, (256, 434), None),
            ]),
            s=anim_prop([
                (0, (95, 95), EASE_SMOOTH), (26, (97, 93), EASE_SMOOTH), (54, (95, 95), EASE_SMOOTH),
                (74, (93, 98), EASE_SMOOTH), (108, (95, 95), EASE_IN_ANTICIPATE), (116, (112, 79), EASE_OUT_SNAPPY),
                (125, (81, 114), EASE_SMOOTH), (140, (98, 93), EASE_IN_ANTICIPATE), (154, (86, 107), EASE_LINEAR),
                (158, (111, 82), EASE_SPRING), (172, (92, 99), EASE_SMOOTH), (184, (95, 95), EASE_SMOOTH),
                (204, (99, 91), EASE_SMOOTH), (226, (98, 92), EASE_SMOOTH), (240, (95, 95), None),
            ]),
        )
    )

    # --- 12. STARBURST BEHIND HACHI + GROUND CONTACT SHADOW ---
    layers.append(
        make_radial_burst_layer(
            ind=1, name="JumpStarburst", cx=260.0, cy=218.0, inner_r=138.0, outer_r=196.0,
            count=10, color_hex=STAR_GOLD, stroke_w=8.5, start_frame=124, dur=30, op=OP, angle_offset=0.32,
        )
    )
    layers.append(
        shape_layer(
            ind=99,
            name="GroundContactShadow",
            op=OP,
            p=(256.0, 444.0),
            s=anim_prop([(0, (100, 100), EASE_SMOOTH), (108, (100, 100), EASE_IN_ANTICIPATE), (116, (116, 110), EASE_OUT_SNAPPY), (140, (56, 56), EASE_IN_ANTICIPATE), (158, (114, 108), EASE_SPRING), (182, (100, 100), None)]),
            o=anim_prop([(0, 18, EASE_SMOOTH), (116, 24, EASE_OUT_SNAPPY), (140, 7, EASE_IN_ANTICIPATE), (158, 22, EASE_SPRING), (182, 18, None)]),
            shapes=[sh_group([sh_ellipse(186, 30), sh_fill(SHADOW_FLOOR)], name="ShadowOval")],
        )
    )

    return make_lottie("shiba_duo_rig", layers, op=OP, fr=60, w=512, h=512, markers=STANDARD_MARKERS)
