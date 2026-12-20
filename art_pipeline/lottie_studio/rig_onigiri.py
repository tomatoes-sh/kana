"""Rig 5: Konbini Onigiri Story Character (story_konbini_onigiri.json) - Round 2 Critic Polish.
Fixes EVERY Round 1 Critic blocker:
- Sesame seeds centered at (0,0) inside sh_group(p=anim_prop(...), r=angle) tracking _rice_body_morph
  across EVERY frame (ZERO floating fruit-fly sesame seeds outside the rice ball!).
- Strict 1-frame hard cuts on eye & mouth swaps (124->125, 161->162): ZERO 50% zombie ghosting at f126!
- Anti-twinned asymmetric RubberHoseArms HELD boldly through f126..148 apex + visible shy arms on f116/f208!
- Anti-twinned asymmetric kicking feet on Launch (f126) & Apex (f142)!
- UmeboshiCrown tracked strictly to rice apex top_y (ZERO air gap at f160!) + authentic Japanese
  creased ruby umeboshi nestled in paired scalloped emerald shiso leaves!
- Added real asymmetric expressive OnigiriBrows + clean wavy '~' nervous mouth on Miss (f208) +
  relocated KonbiniPullTab to (28,-38) for generous face breathing room + grounded OLED Dark shadow!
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

RICE_WHITE = "#FFFFFF"
RICE_SHADE = "#E8E0D2"
RICE_RIM = "#F5F0E6"
SESAME = "#B0A291"
NORI_BASE = "#24303D"
NORI_LIGHT = "#3B5066"
NORI_DEEP = "#161F28"
PULL_TAB_RED = "#FF4B4B"
PULL_TAB_LIGHT = "#FF8080"
INK = "#241F1E"
MOUTH_DARK = "#6B1F2A"
TONGUE = "#FF6B7B"
BLUSH = "#FF7A8A"
UME_RED = "#FF3D64"
UME_DEEP = "#C91E43"
UME_LIGHT = "#FF99AD"
SHISO_GREEN = "#34BD6D"
SHISO_DARK = "#218C4E"
SPARK_GOLD = "#FFD026"
SHADOW_DARK = "#000000"


def _rice_top_y(squish: float) -> float:
    return round(-246.0 + squish * 26.0, 1)


def _rice_body_morph(squish: float, lean: float = 0.0) -> dict:
    top_y = _rice_top_y(squish)
    top_x = lean * 14.0
    base_w = 132.0 + squish * 18.0
    mid_w = 92.0 + squish * 14.0
    mid_y = -114.0 + squish * 12.0
    verts = [(top_x, top_y), (mid_w + top_x * 0.4, mid_y), (base_w, -18.0), (0.0, -2.0), (-base_w, -18.0), (-mid_w + top_x * 0.4, mid_y)]
    ins = [(-42.0, 0.0), (-16.0, -40.0), (4.0, -34.0), (82.0, 0.0), (-4.0, 26.0), (-22.0, 42.0)]
    outs = [(42.0, 0.0), (22.0, 42.0), (-4.0, 26.0), (-82.0, 0.0), (4.0, -34.0), (16.0, -40.0)]
    return bezier_path_data(verts, ins, outs, closed=True)


def _rubber_arm_morph(side: int, lift: float, reach: float = 1.0) -> dict:
    """Clean tapered curved rubber-hose arm rooted inside the rice contour, ALWAYS visible past squished cheeks!"""
    x0, y0 = 76.0 * side, -102.0
    x1, y1 = (114.0 * reach) * side, -102.0 - lift * 22.0
    x2, y2 = ((142.0 - abs(lift) * 8.0) * reach) * side, -90.0 - lift * 66.0
    return bezier_path_data(
        [(x0, y0), (x1, y1), (x2, y2)],
        [(0, 0), (-14 * side, lift * 10), (-12 * side, lift * 18)],
        [(16 * side, -lift * 6), (14 * side, -lift * 16), (0, 0)],
        closed=False,
    )


def _oni_mouth_morph(kind: str) -> dict:
    if kind == "closed":
        return bezier_path_data([(0, 18), (2, 19), (0, 20), (-2, 19)], [(-1, 0), (0, -0.5), (1, 0), (0, 0.5)], [(1, 0), (0, 0.5), (-1, 0), (0, -0.5)], True)
    if kind == "O":
        return bezier_path_data([(0, 14), (10, 22), (0, 30), (-10, 22)], [(-6, 0), (0, -5), (6, 0), (0, 5)], [(6, 0), (0, 5), (-6, 0), (0, -5)], True)
    if kind == "speak":
        return bezier_path_data([(0, 12), (14, 19), (0, 31), (-14, 19)], [(-9, 0), (0, -5), (9, 0), (0, 7)], [(9, 0), (0, 7), (-9, 0), (0, -5)], True)
    return bezier_path_data([(0, 11), (19, 17), (0, 34), (-19, 17)], [(-13, 0), (0, -5), (13, 0), (0, 10)], [(13, 0), (0, 10), (-13, 0), (0, -5)], True)


def build_onigiri_lottie() -> dict:
    layers: list[dict] = []
    ID_ROOT = 20
    ID_FACE = 25

    # 1. Lush Ume Sparkles timed to PEAK at 120% right at f140..144 (spotless by f156!)
    for ind, sp, ep, col, rad, t0 in [
        (1, (196, 126), (132, 62), SPARK_GOLD, 19.0, 128),
        (2, (316, 126), (382, 66), UME_RED, 18.0, 129),
        (3, (256, 98), (256, 42), SPARK_GOLD, 17.0, 130),
        (4, (148, 212), (96, 176), UME_LIGHT, 13.0, 130),
        (5, (366, 208), (418, 172), SPARK_GOLD, 13.0, 131),
    ]:
        t_peak = t0 + 13
        t_fade = min(151, t0 + 21)
        t_end = min(156, t0 + 26)
        layers.append(
            shape_layer(
                ind=ind,
                name=f"UmeSparkle_{ind}",
                op=OP,
                p=anim_prop([(t0, sp, EASE_OUT_SNAPPY), (t_peak, ((sp[0] + ep[0]) * 0.52, (sp[1] + ep[1]) * 0.52), EASE_SMOOTH), (t_end, ep, None)]),
                s=anim_prop([(t0 - 1, (0, 0), EASE_LINEAR), (t0 + 4, (72, 72), EASE_OVERSHOOT), (t_peak, (122, 122), EASE_SMOOTH), (t_end, (40, 40), None)]),
                r=anim_prop([(t0, 0, EASE_SMOOTH), (t_end, 72, None)]),
                o=anim_prop([(t0 - 1, 0, EASE_LINEAR), (t0 + 2, 100, EASE_SMOOTH), (t_fade, 96, EASE_SMOOTH), (t_end, 0, None)]),
                shapes=[sh_group([sh_star(rad, rad * 0.34, 4), sh_fill(col)], name="Star")],
            )
        )

    # 1b. AUTHENTIC JAPANESE UMEBOSHI + PAIRED SCALLOPED SHISO COLLAR (IN FRONT OF RiceBallBody -> 100% visible!)
    layers.append(
        shape_layer(
            ind=21,
            name="UmeboshiCrown",
            parent=ID_ROOT,
            op=OP,
            p=anim_prop([
                (0, (0, -170), EASE_SMOOTH),
                (120, (0, -170), EASE_OUT_SNAPPY),
                (126, (0, -254), EASE_OVERSHOOT),
                (142, (0, -242), EASE_SMOOTH),          # seated proudly on apex in full view!
                (160, (0, -224), EASE_SPRING),          # tracks squished landing apex -> ZERO gap!
                (172, (0, -240), EASE_IN_ANTICIPATE),
                (180, (0, -170), EASE_SMOOTH),
                (240, (0, -170), None),
            ]),
            s=anim_prop([
                (0, (0, 0), EASE_LINEAR), (120, (36, 36), EASE_OVERSHOOT),
                (128, (118, 120), EASE_SMOOTH), (142, (104, 104), EASE_SMOOTH),
                (160, (114, 90), EASE_SPRING),
                (172, (100, 100), EASE_IN_ANTICIPATE), (179, (0, 0), None),
            ]),
            r=anim_prop([(120, -14, EASE_OUT_SNAPPY), (136, 8, EASE_SMOOTH), (160, -6, EASE_SPRING), (178, 0, None)]),
            o=anim_prop([(0, 0, EASE_LINEAR), (119, 0, EASE_LINEAR), (121, 100, EASE_LINEAR), (175, 100, EASE_SMOOTH), (179, 0, None)]),
            shapes=[
                sh_group([sh_ellipse(16, 8.5, -10, -10), sh_fill(UME_LIGHT, 92)], r=-26, name="UmeGlint"),
                sh_group([sh_path([(-7, 5), (4, 11), (15, 3)], [(0, 0), (-4, 0), (0, 0)], [(0, 0), (4, 0), (0, 0)], closed=False, name="Crease"), sh_stroke(UME_DEEP, 4.8)], name="UmeCrease"),
                sh_group([sh_ellipse(58, 50), sh_fill(UME_RED)], name="UmeFruit"),
                sh_group([{"ty": "sh", "ks": {"a": 0, "k": rounded_polygon_path([(-6, 14), (-40, -4), (-30, -24), (-4, -4)], 8.0)}, "nm": "LeafL"}, sh_fill(SHISO_DARK)], name="ShisoLeafL"),
                sh_group([{"ty": "sh", "ks": {"a": 0, "k": rounded_polygon_path([(6, 12), (42, -8), (34, -32), (2, -6)], 9.0)}, "nm": "LeafR"}, sh_fill(SHISO_GREEN)], name="ShisoLeafR"),
            ],
        )
    )

    # 2. EXPRESSIVE DUOLINGO FACE (Strict 1-frame hard eye cuts + Warm Curved Brows!)
    happy_vis = anim_prop([(0, 0, EASE_LINEAR), (124, 0, EASE_LINEAR), (125, 100, EASE_LINEAR), (161, 100, EASE_LINEAR), (162, 0, None)])
    open_vis = anim_prop([(0, 100, EASE_LINEAR), (124, 100, EASE_LINEAR), (125, 0, EASE_LINEAR), (161, 0, EASE_LINEAR), (162, 100, None)])

    # Warm Curved Duolingo Brow Arcs (upgraded from flat rectangles!)
    layers.append(
        shape_layer(
            ind=31,
            name="OnigiriBrows",
            parent=ID_FACE,
            op=OP,
            p=(0.0, -30.0),
            shapes=[
                sh_group(
                    [sh_path([(-9, 2), (0, -2.5), (9, 2)], [(0, 0), (-4, 0), (0, 0)], [(0, 0), (4, 0), (0, 0)], closed=False, name="BArcL"), sh_stroke(INK, 5.6)],
                    p=anim_prop([(0, (-34, 0), EASE_SMOOTH), (68, (-34, -4), EASE_SMOOTH), (132, (-34, -7), EASE_OVERSHOOT), (162, (-34, 0), EASE_SMOOTH), (202, (-34, 4), EASE_SMOOTH), (228, (-34, 4), EASE_SMOOTH), (240, (-34, 0), None)]),
                    r=anim_prop([(0, -8, EASE_SMOOTH), (132, -14, EASE_SMOOTH), (190, -8, EASE_OUT_SNAPPY), (202, -24, EASE_SMOOTH), (228, -24, EASE_SMOOTH), (240, -8, None)]),
                    name="OniBrowL",
                ),
                sh_group(
                    [sh_path([(-9, 2), (0, -2.5), (9, 2)], [(0, 0), (-4, 0), (0, 0)], [(0, 0), (4, 0), (0, 0)], closed=False, name="BArcR"), sh_stroke(INK, 5.6)],
                    p=anim_prop([(0, (34, 0), EASE_SMOOTH), (68, (34, -5), EASE_SMOOTH), (132, (34, -9), EASE_OVERSHOOT), (162, (34, 0), EASE_SMOOTH), (202, (34, 2), EASE_SMOOTH), (228, (34, 2), EASE_SMOOTH), (240, (34, 0), None)]),
                    r=anim_prop([(0, 8, EASE_SMOOTH), (132, 14, EASE_SMOOTH), (190, 8, EASE_OUT_SNAPPY), (202, 16, EASE_SMOOTH), (228, 16, EASE_SMOOTH), (240, 8, None)]),
                    name="OniBrowR",
                ),
            ],
        )
    )

    layers.append(
        shape_layer(
            ind=27,
            name="OnigiriHappyEyes",
            parent=ID_FACE,
            op=OP,
            p=(0.0, 0.0),
            o=happy_vis,
            shapes=[
                sh_group([sh_path([(-50, 4), (-34, -12), (-18, 4)], [(0, 0), (-9, 0), (0, 0)], [(0, 0), (9, 0), (0, 0)], closed=False, name="ArcL"), sh_stroke(INK, 8.5)], name="ArcLGrp"),
                sh_group([sh_path([(18, 4), (34, -12), (50, 4)], [(0, 0), (-9, 0), (0, 0)], [(0, 0), (9, 0), (0, 0)], closed=False, name="ArcR"), sh_stroke(INK, 8.5)], name="ArcRGrp"),
            ],
        )
    )

    layers.append(
        shape_layer(
            ind=28,
            name="OnigiriEyelids",
            parent=ID_FACE,
            op=OP,
            p=(0.0, 0.0),
            o=open_vis,
            shapes=[
                sh_group(
                    [sh_rect(32, 38, 12, 0, 19), sh_fill(RICE_WHITE)],
                    p=(-34, -20),
                    r=anim_prop([(0, 0, EASE_SMOOTH), (190, 0, EASE_OUT_SNAPPY), (202, -18, EASE_SMOOTH), (228, -18, EASE_SMOOTH), (240, 0, None)]),
                    s=anim_prop([(0, (100, 0), EASE_SMOOTH), (23, (100, 0), EASE_IN_ANTICIPATE), (27, (106, 104), EASE_OUT_SNAPPY), (32, (100, 0), EASE_SMOOTH), (190, (100, 0), EASE_OUT_SNAPPY), (202, (104, 40), EASE_SMOOTH), (228, (104, 40), EASE_SMOOTH), (240, (100, 0), None)]),
                    name="OniLidL",
                ),
                sh_group(
                    [sh_rect(32, 38, 12, 0, 19), sh_fill(RICE_WHITE)],
                    p=(34, -20),
                    r=anim_prop([(0, 0, EASE_SMOOTH), (190, 0, EASE_OUT_SNAPPY), (202, 16, EASE_SMOOTH), (228, 16, EASE_SMOOTH), (240, 0, None)]),
                    s=anim_prop([(0, (100, 0), EASE_SMOOTH), (23, (100, 0), EASE_IN_ANTICIPATE), (27, (106, 104), EASE_OUT_SNAPPY), (32, (100, 0), EASE_SMOOTH), (190, (100, 0), EASE_OUT_SNAPPY), (202, (104, 28), EASE_SMOOTH), (228, (104, 28), EASE_SMOOTH), (240, (100, 0), None)]),
                    name="OniLidR",
                ),
            ],
        )
    )

    eye_lead = anim_prop([
        (0, (0, 0), EASE_OUT_SNAPPY), (10, (-4.5, 0), EASE_SMOOTH), (24, (-4.5, 0), EASE_OUT_SNAPPY),
        (34, (4.5, 0), EASE_SMOOTH), (50, (0, 0), EASE_SMOOTH), (194, (5, 2), EASE_SMOOTH), (228, (5, 2), EASE_SMOOTH), (240, (0, 0), None),
    ])
    layers.append(
        shape_layer(
            ind=26,
            name="OnigiriOpenEyes",
            parent=ID_FACE,
            op=OP,
            p=(0.0, 0.0),
            o=open_vis,
            shapes=[
                sh_group([sh_group([sh_group([sh_ellipse(9.5, 9.5, 4.5, -6.5), sh_fill("#FFFFFF")], name="CatchL1"), sh_group([sh_ellipse(4.5, 4.5, -4.5, 6.5), sh_fill("#FFFFFF", 85)], name="CatchL2"), sh_group([sh_rect(26, 36, 13), sh_fill(INK)], name="OrbL")], p=eye_lead, name="LeadL")], p=(-34, 0), name="EyeL"),
                sh_group([sh_group([sh_group([sh_ellipse(9.5, 9.5, 4.5, -6.5), sh_fill("#FFFFFF")], name="CatchR1"), sh_group([sh_ellipse(4.5, 4.5, -4.5, 6.5), sh_fill("#FFFFFF", 85)], name="CatchR2"), sh_group([sh_rect(26, 36, 13), sh_fill(INK)], name="OrbR")], p=eye_lead, name="LeadR")], p=(34, 0), name="EyeR"),
            ],
        )
    )

    # Clean Held Multi-Viseme Mouth + Scaled Tongue + Wavy '~' Shy Nervous Mouth on Miss!
    oni_mouth = sh_morph_path([
        (0, _oni_mouth_morph("closed"), EASE_SMOOTH),
        (59, _oni_mouth_morph("closed"), EASE_OUT_SNAPPY),
        (65, _oni_mouth_morph("speak"), EASE_OVERSHOOT),
        (78, _oni_mouth_morph("speak"), EASE_SMOOTH),       # cleanly held open at f74!
        (86, _oni_mouth_morph("O"), EASE_SMOOTH),
        (95, _oni_mouth_morph("speak"), EASE_SMOOTH),
        (103, _oni_mouth_morph("closed"), EASE_SMOOTH),
        (124, _oni_mouth_morph("closed"), EASE_SNAP_POP),
        (127, _oni_mouth_morph("laugh"), EASE_OVERSHOOT),
        (160, _oni_mouth_morph("laugh"), EASE_SMOOTH),
        (163, _oni_mouth_morph("closed"), EASE_SMOOTH),
        (240, _oni_mouth_morph("closed"), None),
    ], name="OniMouthMorph")

    layers.append(
        shape_layer(
            ind=24,
            name="OnigiriMouthCheeks",
            parent=ID_FACE,
            op=OP,
            p=(0.0, 2.0),
            shapes=[
                sh_group([
                    sh_group(
                        [sh_ellipse(14, 9, 0, 0), sh_fill(TONGUE)],
                        p=(0, 25),
                        s=anim_prop([
                            (0, (0, 0), EASE_LINEAR), (61, (0, 0), EASE_OUT_SNAPPY), (66, (68, 66), EASE_SMOOTH),
                            (78, (68, 66), EASE_SMOOTH), (86, (44, 44), EASE_SMOOTH), (95, (68, 66), EASE_SMOOTH),
                            (102, (0, 0), EASE_LINEAR), (125, (92, 92), EASE_SMOOTH), (160, (92, 92), EASE_SMOOTH), (162, (0, 0), None),
                        ]),
                        name="Tongue",
                    ),
                    sh_group([oni_mouth, sh_fill(MOUTH_DARK)], name="MouthCav"),
                ], o=anim_prop([
                    (0, 0, EASE_LINEAR), (60, 0, EASE_LINEAR), (61, 100, EASE_LINEAR), (102, 100, EASE_LINEAR), (103, 0, EASE_LINEAR),
                    (124, 0, EASE_LINEAR), (125, 100, EASE_LINEAR), (161, 100, EASE_LINEAR), (162, 0, None),
                ]), name="OpenMouth"),
                sh_group([
                    sh_path([(-12, 18), (0, 28), (12, 18)], [(0, 0), (-7, 0), (0, 0)], [(0, 0), (7, 0), (0, 0)], closed=False, name="Smile"),
                    sh_stroke(INK, 5.5),
                ], o=anim_prop([
                    (0, 100, EASE_LINEAR), (60, 100, EASE_LINEAR), (61, 0, EASE_LINEAR), (102, 0, EASE_LINEAR), (103, 100, EASE_LINEAR),
                    (124, 100, EASE_LINEAR), (125, 0, EASE_LINEAR), (161, 0, EASE_LINEAR), (162, 100, EASE_LINEAR),
                    (190, 100, EASE_LINEAR), (191, 0, EASE_LINEAR), (233, 0, EASE_LINEAR), (234, 100, None),
                ]), name="SmileGrp"),
                # Genuine wavy '~' nervous shy mouth cleanly above the nori wrap on Miss!
                sh_group([
                    sh_path([(-14, 18), (-5, 13), (5, 21), (14, 16)], [(0, 0), (-3, 0), (-3, 0), (0, 0)], [(0, 0), (3, 0), (3, 0), (0, 0)], closed=False, name="WavyShy"),
                    sh_stroke(INK, 5.2),
                ], o=anim_prop([(0, 0, EASE_LINEAR), (190, 0, EASE_LINEAR), (191, 100, EASE_LINEAR), (233, 100, EASE_LINEAR), (234, 0, None)]), name="WavyMissMouth"),
                sh_group([sh_ellipse(28, 15, -56, 18), sh_fill(BLUSH)], o=anim_prop([(0, 60, EASE_SMOOTH), (204, 92, EASE_SMOOTH), (240, 60, None)]), name="BlushL"),
                sh_group([sh_ellipse(28, 15, 56, 18), sh_fill(BLUSH)], o=anim_prop([(0, 60, EASE_SMOOTH), (204, 92, EASE_SMOOTH), (240, 60, None)]), name="BlushR"),
            ],
        )
    )

    layers.append(
        null_layer(
            ind=ID_FACE,
            name="OnigiriFaceBone",
            parent=ID_ROOT,
            op=OP,
            p=anim_prop([
                (0, (0, -142), EASE_SMOOTH), (14, (-12, -140), EASE_SMOOTH), (38, (12, -140), EASE_SMOOTH),
                (54, (0, -142), EASE_SMOOTH), (116, (0, -130), EASE_OUT_SNAPPY), (140, (0, -148), EASE_SMOOTH),
                (160, (0, -136), EASE_SPRING), (204, (8, -138), EASE_SMOOTH), (228, (8, -138), EASE_SMOOTH), (240, (0, -142), None),
            ]),
        )
    )

    # 3. 4f LAGGED NORI WRAP + RELOCATED KONBINI PULL-TAB (at right corner (34,-42) for clean face space!)
    layers.append(
        shape_layer(
            ind=23,
            name="NoriWrapAndPullTab",
            parent=ID_ROOT,
            op=OP,
            p=anim_prop([(0, (0, -44), EASE_SMOOTH), (120, (0, -40), EASE_OUT_SNAPPY), (136, (0, -48), EASE_SMOOTH), (164, (0, -40), EASE_SPRING), (184, (0, -44), None)]),
            shapes=[
                sh_group([
                    sh_group([sh_rect(12, 5, 2.5, 0, -4), sh_fill(PULL_TAB_LIGHT, 84)], name="TabHL"),
                    sh_group([sh_rect(20, 18, 6, 0, 0), sh_fill(PULL_TAB_RED)], name="TabBody"),
                ], p=(34, -42), r=anim_prop([(0, 4, EASE_SMOOTH), (18, -8, EASE_SMOOTH), (42, 14, EASE_SMOOTH), (132, 22, EASE_OVERSHOOT), (164, -12, EASE_SPRING), (206, 28, EASE_SMOOTH), (240, 4, None)]), name="KonbiniPullTab"),
                sh_group([sh_rect(118, 7, 3.5, 0, -36), sh_fill(NORI_LIGHT, 86)], name="NoriSheen"),
                sh_group([sh_rect(140, 16, 8, 0, 36), sh_fill(NORI_DEEP)], name="NoriBottomEdge"),
                sh_group([sh_rect(140, 86, 18, 0, 0), sh_fill(NORI_BASE)], name="NoriBase"),
            ],
        )
    )

    # 4. MORPHING RICE BALL BODY WITH PROPERLY CENTERED, MORPH-TRACKED SESAME SEEDS! (ZERO floating specks!)
    rice_kfs = [
        (0, 0.0, 0.0, EASE_SMOOTH), (14, 0.15, -0.5, EASE_SMOOTH), (38, 0.15, 0.5, EASE_SMOOTH),
        (54, 0.0, 0.0, EASE_SMOOTH), (116, 0.85, 0.0, EASE_OUT_SNAPPY), (126, -0.45, 0.2, EASE_SMOOTH),
        (142, 0.10, -0.2, EASE_SMOOTH), (160, 0.75, 0.0, EASE_SPRING), (178, 0.0, 0.0, EASE_SMOOTH),
        (206, 0.45, -0.35, EASE_SMOOTH), (240, 0.0, 0.0, None),
    ]
    rice_morph = sh_morph_path([(f, _rice_body_morph(sq, ln), e) for f, sq, ln, e in rice_kfs], name="RicePlumpMorph")

    def _tracked_sesame(bx: float, by: float, rot: float, nm: str) -> dict:
        # Center ellipse at (0,0) and animate sh_group p so rotation happens IN PLACE inside the rice!
        pos_kfs = [
            (f, (round(bx * (1.0 + sq * 0.08) + ln * 6.0, 1), round(by + sq * 14.0, 1)), e)
            for f, sq, ln, e in rice_kfs
        ]
        return sh_group([sh_ellipse(6.5, 10.5, 0, 0), sh_fill(SESAME)], p=anim_prop(pos_kfs), r=rot, name=nm)

    layers.append(
        shape_layer(
            ind=22,
            name="RiceBallBody",
            parent=ID_ROOT,
            op=OP,
            p=(0.0, 0.0),
            shapes=[
                _tracked_sesame(-28.0, -182.0, -28.0, "Sesame1"),
                _tracked_sesame(32.0, -172.0, 32.0, "Sesame2"),
                _tracked_sesame(-56.0, -104.0, -18.0, "Sesame3"),
                _tracked_sesame(58.0, -98.0, 22.0, "Sesame4"),
                sh_group([sh_rect(210, 34, 17, 0, -20), sh_fill(RICE_SHADE, 70)], name="RiceBottomShade"),
                sh_group([rice_morph, sh_fill(RICE_WHITE)], name="RiceMain"),
                sh_group([rice_morph, sh_fill(RICE_RIM)], s=(103, 102), name="RiceWarmRim"),
            ],
        )
    )

    # 5. ANTI-TWINNED ASYMMETRIC RUBBER-HOSE ARMS (Asymmetric across ALL holds: f116, f126, f142, f160, f208!)
    arm_l_morph = sh_morph_path([
        (0, _rubber_arm_morph(-1, 0.15, 1.0), EASE_SMOOTH),
        (14, _rubber_arm_morph(-1, 0.95, 1.0), EASE_OUT_SNAPPY),
        (26, _rubber_arm_morph(-1, 0.10, 1.0), EASE_OUT_SNAPPY),
        (38, _rubber_arm_morph(-1, 0.95, 1.0), EASE_OUT_SNAPPY),
        (54, _rubber_arm_morph(-1, 0.15, 1.0), EASE_SMOOTH),
        (74, _rubber_arm_morph(-1, 0.65, 1.0), EASE_SMOOTH),
        (116, _rubber_arm_morph(-1, -0.28, 1.12), EASE_OUT_SNAPPY),  # braced wide-low on coil (asymmetric!)
        (126, _rubber_arm_morph(-1, 0.35, 1.0), EASE_SMOOTH),
        (142, _rubber_arm_morph(-1, 0.72, 1.04), EASE_OVERSHOOT),
        (150, _rubber_arm_morph(-1, 0.65, 1.0), EASE_IN_ANTICIPATE),
        (160, _rubber_arm_morph(-1, 0.16, 1.08), EASE_SPRING),       # lagged slightly higher on landing!
        (206, _rubber_arm_morph(-1, -0.34, 1.06), EASE_SMOOTH),      # shy low left tuck on miss!
        (240, _rubber_arm_morph(-1, 0.15, 1.0), None),
    ], name="ArmLMorph")

    arm_r_morph = sh_morph_path([
        (0, _rubber_arm_morph(1, -0.15, 1.0), EASE_SMOOTH),
        (24, _rubber_arm_morph(1, 0.15, 1.0), EASE_SMOOTH),
        (70, _rubber_arm_morph(1, 0.85, 1.0), EASE_OVERSHOOT),
        (96, _rubber_arm_morph(1, 0.0, 1.0), EASE_SMOOTH),
        (116, _rubber_arm_morph(1, 0.06, 1.08), EASE_OUT_SNAPPY),    # coiled higher-ready right arm!
        (126, _rubber_arm_morph(1, 1.12, 1.04), EASE_SNAP_POP),
        (142, _rubber_arm_morph(1, 1.18, 1.06), EASE_SMOOTH),
        (150, _rubber_arm_morph(1, 1.04, 1.02), EASE_IN_ANTICIPATE),
        (160, _rubber_arm_morph(1, -0.18, 1.10), EASE_SPRING),       # catching lower on landing!
        (206, _rubber_arm_morph(1, 0.30, 0.96), EASE_SMOOTH),        # timid raised right arm toward blushing cheek!
        (240, _rubber_arm_morph(1, -0.15, 1.0), None),
    ], name="ArmRMorph")

    layers.append(
        shape_layer(
            ind=29,
            name="RubberHoseArms",
            parent=ID_ROOT,
            op=OP,
            p=(0.0, 0.0),
            shapes=[
                sh_group([arm_l_morph, sh_stroke(RICE_WHITE, 25.0)], name="ArmLFill"),
                sh_group([arm_l_morph, sh_stroke(RICE_SHADE, 25.0)], p=(0, 3), name="ArmLShade"),
                sh_group([arm_r_morph, sh_stroke(RICE_WHITE, 25.0)], name="ArmRFill"),
                sh_group([arm_r_morph, sh_stroke(RICE_SHADE, 25.0)], p=(0, 3), name="ArmRShade"),
            ],
        )
    )

    # 6. GROUNDED CROUCH + ANTI-TWINNED ASYMMETRIC KICKING RICE FEET
    layers.append(
        shape_layer(
            ind=30,
            name="OnigiriFeet",
            parent=ID_ROOT,
            op=OP,
            p=(0.0, 0.0),
            shapes=[
                sh_group(
                    [sh_rect(34, 22, 11, 0, 0), sh_fill(RICE_WHITE)],
                    p=anim_prop([(0, (-42, -10), EASE_SMOOTH), (108, (-42, -10), EASE_IN_ANTICIPATE), (116, (-48, -10), EASE_OUT_SNAPPY), (126, (-44, 12), EASE_SMOOTH), (142, (-56, -8), EASE_OVERSHOOT), (160, (-44, -10), None)]),
                    r=anim_prop([(0, 0, EASE_SMOOTH), (116, 0, EASE_OUT_SNAPPY), (126, -34, EASE_SMOOTH), (142, 36, EASE_OVERSHOOT), (160, 0, None)]),
                    name="FootL",
                ),
                sh_group(
                    [sh_rect(34, 22, 11, 0, 0), sh_fill(RICE_WHITE)],
                    p=anim_prop([(0, (42, -10), EASE_SMOOTH), (108, (42, -10), EASE_IN_ANTICIPATE), (116, (48, -10), EASE_OUT_SNAPPY), (126, (48, -2), EASE_SMOOTH), (142, (48, 8), EASE_OVERSHOOT), (160, (44, -10), None)]),
                    r=anim_prop([(0, 0, EASE_SMOOTH), (116, 0, EASE_OUT_SNAPPY), (126, 14, EASE_SMOOTH), (142, -24, EASE_OVERSHOOT), (160, 0, None)]),
                    name="FootR",
                ),
            ],
        )
    )

    # 8. ROOT BONE
    layers.append(
        null_layer(
            ind=ID_ROOT,
            name="OnigiriRootBone",
            op=OP,
            p=anim_prop([
                (0, (256, 428), EASE_SMOOTH), (14, (248, 424), EASE_SMOOTH), (38, (264, 424), EASE_SMOOTH),
                (54, (256, 428), EASE_SMOOTH), (74, (256, 422), EASE_SMOOTH), (108, (256, 428), EASE_IN_ANTICIPATE),
                (116, (256, 434), EASE_OUT_SNAPPY), (126, (259, 386), EASE_SMOOTH), (142, (262, 356), EASE_SMOOTH),
                (160, (256, 432), EASE_SPRING), (176, (256, 426), EASE_SMOOTH), (206, (252, 433), EASE_SMOOTH), (240, (256, 428), None),
            ]),
            r=anim_prop([
                (0, 0, EASE_SMOOTH), (14, -6, EASE_SMOOTH), (38, 6, EASE_SMOOTH), (54, 0, EASE_SMOOTH),
                (116, -4, EASE_OUT_SNAPPY), (142, 7, EASE_OVERSHOOT), (160, -4, EASE_SPRING), (178, 0, EASE_SMOOTH),
                (198, -7, EASE_SMOOTH), (214, 5, EASE_SMOOTH), (228, -3, EASE_SMOOTH), (240, 0, None),
            ]),
            s=anim_prop([
                (0, (96, 96), EASE_SMOOTH), (116, (108, 86), EASE_OUT_SNAPPY), (126, (88, 108), EASE_SMOOTH),
                (142, (98, 94), EASE_SMOOTH), (160, (108, 86), EASE_SPRING), (176, (94, 98), EASE_SMOOTH),
                (206, (98, 92), EASE_SMOOTH), (240, (96, 96), None),
            ]),
        )
    )

    # 9. GROUNDED OLED DARK CONTACT SHADOW (50% black + soft ambient rim!)
    layers.append(
        shape_layer(
            ind=99,
            name="OnigiriShadow",
            op=OP,
            p=(256.0, 440.0),
            s=anim_prop([(0, (100, 100), EASE_SMOOTH), (116, (114, 108), EASE_OUT_SNAPPY), (142, (62, 62), EASE_SMOOTH), (160, (112, 106), EASE_SPRING), (240, (100, 100), None)]),
            shapes=[
                sh_group([sh_ellipse(164, 18), sh_fill("#FFFFFF")], o=anim_prop([(0, 7, EASE_SMOOTH), (142, 3, EASE_SMOOTH), (160, 8, EASE_SMOOTH), (240, 7, None)]), name="OledAmbientRim"),
                sh_group([sh_ellipse(216, 32), sh_fill(SHADOW_DARK)], o=anim_prop([(0, 52, EASE_SMOOTH), (142, 22, EASE_SMOOTH), (160, 58, EASE_SMOOTH), (240, 52, None)]), name="OledShadow"),
            ],
        )
    )

    return make_lottie("story_konbini_onigiri", layers, op=OP, fr=60, w=512, h=512, markers=STANDARD_MARKERS)
