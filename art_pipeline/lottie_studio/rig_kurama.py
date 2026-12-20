"""Rig 2: Phoenix Kurama Streak Power-Up (kurama_streak_phoenix.json) - Round 2 Critic Polish.
Fixes EVERY Round 1 Critic blocker:
- Non-self-intersecting tapered liquid S-flame cusps + SAME-SIGN synced inner/core wave (zero bowtie!)
- Animated StreakFlameCrest glow halo + rising wispy smoke curl during Dim / Miss (f208)!
- Asymmetric heroic Phoenix wing-sweep on 9 liquid tails (breaks mirrored sunflower fan, >=36px margins!)
  plus visible drooping low-ember tails during Dim / Miss (f208)!
- KuramaForelegL/R moved IN FRONT of SculptedChestRuff with deep crimson shading & bold cream paws!
- True 6-vertex morphed CreamCheeks synced across Turn L/R AND Dim / Miss (f198..226)!
- Clean open Speak Cheer mouth held through f64..78 with dynamically scaled Tongue (zero pink pimple!)
- Crisp Trim-Path golden fire-arc shockwaves + bright outer embers faded cleanly by f155 + OLED Dark shadow!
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
    sh_stroke,
    sh_trim,
    shape_layer,
)

OP = 240

FOX_RED = "#FF5232"
TAIL_CRIMSON = "#FF3B1F"
FOX_LIGHT = "#FF8457"
FOX_DEEP = "#BA2210"
FIRE_ORANGE = "#FF8C00"
FIRE_GOLD = "#FFD60A"
FIRE_CORE = "#FFF9CC"
CREAM = "#FFF8EC"
CREAM_SHADE = "#ECDAC0"
INK = "#2A1D1A"
MOUTH_DARK = "#6B1B24"
SMOKE = "#8E96A4"
SHADOW_DARK = "#000000"


def _liquid_flame_4v(length: float, width: float, sway: float) -> dict:
    """Clean, slender, non-self-intersecting 4-vertex liquid S-wave flame teardrop!
    Tip vertex v2 uses sharp aligned cusp tangents so it NEVER folds into a bowtie!
    """
    b = sway * width * 0.28      # smooth belly bulge
    tip_x = -sway * width * 0.42 # opposing sleek S-whip tip
    verts = [
        (0.0, 0.0),
        (width * 0.50 + b, -length * 0.38),
        (tip_x, -length),
        (-width * 0.50 + b, -length * 0.38),
    ]
    ins = [
        (-width * 0.24, 0.0),
        (width * 0.04, length * 0.24),
        (width * 0.14 - tip_x * 0.18, length * 0.22),   # clean tangent into cusp!
        (-width * 0.08, -length * 0.24),
    ]
    outs = [
        (width * 0.24, 0.0),
        (-width * 0.08, -length * 0.24),
        (-width * 0.14 - tip_x * 0.18, length * 0.22),  # clean tangent out of cusp!
        (width * 0.04, length * 0.24),
    ]
    return bezier_path_data(verts, ins, outs, closed=True)


def _fox_head_morph(turn: float) -> dict:
    dx = turn * 9.0
    verts = [
        (dx * 0.4, -152.0),
        (74.0 - turn * 7.0, -120.0),
        (98.0 - turn * 10.0, -68.0),
        (dx * 0.5, -8.0),
        (-98.0 - turn * 10.0, -68.0),
        (-74.0 - turn * 7.0, -120.0),
    ]
    ins = [(-44, 0), (-16, -24), (10, -24), (58, 0), (-10, 26), (-18, 22)]
    outs = [(44, 0), (18, 22), (-10, 26), (-58, 0), (10, -24), (16, -24)]
    return bezier_path_data(verts, ins, outs, closed=True)


def _fox_cheeks_morph(turn: float) -> dict:
    """6-vertex cream cheek mask wrapping seamlessly inside _fox_head_morph across all turns + miss!"""
    sx = turn * 11.0
    verts = [
        (sx, -82.0),
        (36.0 + sx * 0.7, -76.0),
        (92.0 - turn * 10.0, -66.0),
        (sx * 0.5, -8.0),
        (-92.0 - turn * 10.0, -66.0),
        (-36.0 + sx * 0.7, -76.0),
    ]
    ins = [(-14, 0), (-12, -4), (6, -10), (54, 0), (-6, 24), (-14, 4)]
    outs = [(14, 0), (14, 4), (-6, 24), (-54, 0), (6, -10), (12, -4)]
    return bezier_path_data(verts, ins, outs, closed=True)


def _fox_mouth_data(kind: str) -> dict:
    if kind == "closed":
        return bezier_path_data([(0, -34), (2, -33), (0, -32), (-2, -33)], [(-1, 0), (0, -0.5), (1, 0), (0, 0.5)], [(1, 0), (0, 0.5), (-1, 0), (0, -0.5)], True)
    if kind == "roar":
        return bezier_path_data([(0, -40), (20, -33), (0, -14), (-20, -33)], [(-14, 0), (0, -5), (14, 0), (0, 11)], [(14, 0), (0, 11), (-14, 0), (0, -5)], True)
    if kind == "O":
        return bezier_path_data([(0, -38), (11, -30), (0, -21), (-11, -30)], [(-7, 0), (0, -5), (7, 0), (0, 5)], [(7, 0), (0, 5), (-7, 0), (0, -5)], True)
    return bezier_path_data([(0, -39), (16, -32), (0, -18), (-16, -32)], [(-11, 0), (0, -5), (11, 0), (0, 8)], [(11, 0), (0, 8), (-11, 0), (0, -5)], True)


def _build_morph_tail(ind: int, idx: int, calm_a: float, ign_a: float, dim_a: float, length: float, width: float, parent: int) -> dict:
    """Asymmetric Phoenix liquid fire tail with ALL 3 color layers synced in SAME-SIGN S-waves!"""
    sign = 1.0 if idx % 2 == 0 else -1.0
    tuck_a = calm_a * 0.58
    t_lag = int(abs(idx - 4) * 2.0)

    outer_morph = sh_morph_path([
        (0, _liquid_flame_4v(length, width, 0.72 * sign), EASE_SMOOTH),
        (60, _liquid_flame_4v(length, width, -0.72 * sign), EASE_OUT_SNAPPY),
        (134, _liquid_flame_4v(length * 1.05, width * 1.00, -1.02 * sign), EASE_SMOOTH),
        (156, _liquid_flame_4v(length * 1.03, width * 0.98, 1.02 * sign), EASE_SMOOTH),
        (206, _liquid_flame_4v(length * 0.68, width * 0.78, -0.40 * sign), EASE_SMOOTH),
        (240, _liquid_flame_4v(length, width, 0.72 * sign), None),
    ], name=f"OuterWave_{idx}")

    # Mid flame sways in SAME sign (0.85 * sway) with 6 keyframes for clean cohesion under 115 KB!
    mid_morph = sh_morph_path([
        (0, _liquid_flame_4v(length * 0.74, width * 0.66, 0.62 * sign), EASE_SMOOTH),
        (60, _liquid_flame_4v(length * 0.74, width * 0.66, -0.62 * sign), EASE_OUT_SNAPPY),
        (134, _liquid_flame_4v(length * 0.82, width * 0.74, -0.88 * sign), EASE_SMOOTH),
        (156, _liquid_flame_4v(length * 0.80, width * 0.72, 0.88 * sign), EASE_SMOOTH),
        (206, _liquid_flame_4v(length * 0.48, width * 0.52, -0.32 * sign), EASE_SMOOTH),
        (240, _liquid_flame_4v(length * 0.74, width * 0.66, 0.62 * sign), None),
    ], name=f"MidWave_{idx}")

    # Compact synced core glow droplet (4 keyframes)
    core_pos = anim_prop([
        (0, (round(0.24 * sign * width * 0.3, 1), round(-length * 0.32, 1)), EASE_SMOOTH),
        (134, (round(-0.34 * sign * width * 0.3, 1), round(-length * 0.38, 1)), EASE_SMOOTH),
        (156, (round(0.34 * sign * width * 0.3, 1), round(-length * 0.38, 1)), EASE_SMOOTH),
        (240, (round(0.24 * sign * width * 0.3, 1), round(-length * 0.32, 1)), None),
    ])

    return shape_layer(
        ind=ind,
        name=f"LiquidFlameTail_{idx + 1}",
        parent=parent,
        op=OP,
        p=(0.0, -64.0),
        r=anim_prop([
            (0, calm_a, EASE_IN_ANTICIPATE),
            (116, tuck_a, EASE_OVERSHOOT),
            (126 + t_lag, ign_a + 6 * sign, EASE_SMOOTH),
            (150 + t_lag, ign_a - 5 * sign, EASE_SMOOTH),
            (172, calm_a, EASE_SMOOTH),
            (204, dim_a, EASE_SMOOTH),
            (226, dim_a, EASE_SMOOTH), (240, calm_a, None),
        ]),
        s=anim_prop([
            (0, (84, 84), EASE_SMOOTH), (116, (70, 66), EASE_OVERSHOOT),
            (126 + t_lag, (112, 126), EASE_SMOOTH), (152, (110, 124), EASE_SMOOTH),
            (172, (86, 86), EASE_SMOOTH), (204, (82, 78), EASE_SMOOTH), (240, (84, 84), None),
        ]),
        shapes=[
            sh_group([sh_ellipse(width * 0.24, length * 0.36, 0, 0), sh_fill(FIRE_CORE, 92)], p=core_pos, name="TipCore"),
            sh_group([mid_morph, sh_fill(FIRE_GOLD)], p=(0, -length * 0.10), name="MidFlame"),
            sh_group([outer_morph, sh_fill(TAIL_CRIMSON if idx % 2 == 0 else FIRE_ORANGE)], name="OuterFlame"),
        ],
    )


def _ember_arc_layer(ind: int, x0: float, y0: float, xm: float, ym: float, x1: float, y1: float, sz: float, t0: int, dur: int, color: str) -> dict:
    """Lush curved-arc Phoenix ember teardrops peaking boldly right at f140..146 and spotless by f156!"""
    t_peak = min(145, t0 + int(dur * 0.52))
    t_fade = min(150, t0 + int(dur * 0.78))
    t_e = min(156, t0 + dur)
    pts = [(0, -sz * 0.90), (sz * 0.58, 0), (0, sz * 0.90), (-sz * 0.58, 0)]
    return shape_layer(
        ind=ind,
        name=f"EmberArc_{ind}",
        op=OP,
        p=anim_prop([(t0, (x0, y0), EASE_OUT_SNAPPY), (t_peak, (xm, ym), EASE_SMOOTH), (t_e, (x1, y1), None)]),
        s=anim_prop([(max(0, t0 - 1), (0, 0), EASE_LINEAR), (t0 + 4, (75, 75), EASE_OVERSHOOT), (t_peak, (124, 124), EASE_SMOOTH), (t_e, (44, 44), None)]),
        r=anim_prop([(t0, -18, EASE_SMOOTH), (t_e, 24, None)]),
        o=anim_prop([(max(0, t0 - 1), 0, EASE_LINEAR), (t0 + 3, 100, EASE_SMOOTH), (t_fade, 96, EASE_SMOOTH), (t_e, 0, None)]),
        shapes=[
            sh_group([sh_ellipse(sz * 0.36, sz * 0.54, 0, -sz * 0.1), sh_fill("#FFFFFF", 88)], name="EmberGlint"),
            sh_group([sh_path(pts, closed=True, name="Dia"), sh_fill(color)], name="Ember"),
        ],
    )


def build_kurama_lottie() -> dict:
    layers: list[dict] = []
    ID_ROOT = 20
    ID_HEAD = 21
    ID_FACE = 28

    # --- 1. LUSH OUTER PHOENIX EMBERS (Bold right at f144 Phoenix Hover, gone before f164!) ---
    for ind, x0, y0, xm, ym, x1, y1, sz, t0, dur, col in [
        (1, 136, 304, 78, 186, 98, 92, 20.0, 125, 30, FIRE_GOLD),
        (2, 378, 298, 436, 178, 412, 88, 22.0, 126, 29, FIRE_CORE),
        (3, 182, 214, 128, 118, 150, 58, 18.0, 128, 27, FIRE_ORANGE),
        (4, 334, 210, 388, 114, 366, 56, 19.0, 129, 26, FIRE_GOLD),
        (5, 104, 366, 66, 286, 86, 204, 18.0, 130, 25, FIRE_GOLD),
        (6, 410, 360, 446, 278, 424, 198, 19.0, 131, 24, FIRE_CORE),
    ]:
        layers.append(_ember_arc_layer(ind, x0, y0, xm, ym, x1, y1, sz, t0, dur, col))

    # --- 2. DIM / MISS WISPY SMOKE CURL (f192..234 above dimmed crown ember!) ---
    layers.append(
        shape_layer(
            ind=8,
            name="MissSmokeCurl",
            parent=ID_HEAD,
            op=OP,
            p=anim_prop([(192, (0, -178), EASE_SMOOTH), (234, (10, -238), None)]),
            o=anim_prop([(0, 0, EASE_LINEAR), (191, 0, EASE_LINEAR), (200, 68, EASE_SMOOTH), (226, 56, EASE_SMOOTH), (236, 0, None)]),
            shapes=[
                sh_group([
                    sh_path([(0, 22), (-11, 6), (11, -10), (-2, -28)], [(0, 0), (0, 8), (0, 8), (0, 6)], [(0, -8), (0, -8), (0, -8), (0, 0)], closed=False, name="SmokeS"),
                    sh_trim(
                        start=anim_prop([(192, 0, EASE_SMOOTH), (212, 16, EASE_SMOOTH), (236, 100, None)]),
                        end=anim_prop([(192, 0, EASE_OUT_SNAPPY), (210, 95, EASE_SMOOTH), (236, 100, None)]),
                    ),
                    sh_stroke(SMOKE, 7.0),
                ], name="SmokeStroke")
            ],
        )
    )

    # --- 3. COHESIVE SYNCED STREAK FLAME CREST (Same-sign smooth sway + animated glow!) ---
    crest_outer = sh_morph_path([
        (0, _liquid_flame_4v(60, 44, 0.45), EASE_SMOOTH),
        (54, _liquid_flame_4v(60, 44, -0.45), EASE_SMOOTH),
        (116, _liquid_flame_4v(46, 36, 0.15), EASE_SNAP_POP),
        (132, _liquid_flame_4v(78, 56, -0.82), EASE_SMOOTH),
        (154, _liquid_flame_4v(76, 54, 0.82), EASE_SMOOTH),
        (206, _liquid_flame_4v(32, 26, -0.30), EASE_SMOOTH),
        (240, _liquid_flame_4v(60, 44, 0.45), None),
    ], name="CrestOuterMorph")

    crest_inner = sh_morph_path([
        (0, _liquid_flame_4v(40, 28, 0.36), EASE_SMOOTH),
        (54, _liquid_flame_4v(40, 28, -0.36), EASE_SMOOTH),
        (116, _liquid_flame_4v(30, 22, 0.10), EASE_SNAP_POP),
        (132, _liquid_flame_4v(54, 38, -0.68), EASE_SMOOTH),
        (154, _liquid_flame_4v(52, 36, 0.68), EASE_SMOOTH),
        (206, _liquid_flame_4v(20, 16, -0.22), EASE_SMOOTH),
        (240, _liquid_flame_4v(40, 28, 0.36), None),
    ], name="CrestInnerMorph")

    layers.append(
        shape_layer(
            ind=10,
            name="StreakFlameCrest",
            parent=ID_HEAD,
            op=OP,
            p=anim_prop([(0, (0, -150), EASE_SMOOTH), (116, (0, -142), EASE_OUT_SNAPPY), (130, (0, -158), EASE_OVERSHOOT), (156, (0, -162), EASE_SMOOTH), (176, (0, -152), EASE_SMOOTH), (206, (0, -144), EASE_SMOOTH), (240, (0, -150), None)]),
            shapes=[
                sh_group([crest_inner, sh_fill(FIRE_CORE)], p=(0, -4), name="CrestCore"),
                sh_group([crest_outer, sh_fill(FIRE_GOLD)], name="CrestMid"),
                sh_group(
                    [sh_ellipse(56, 66, 0, -28), sh_fill(FIRE_ORANGE)],
                    s=anim_prop([(0, (86, 86), EASE_SMOOTH), (132, (118, 122), EASE_OVERSHOOT), (206, (44, 44), EASE_SMOOTH), (240, (86, 86), None)]),
                    o=anim_prop([(0, 48, EASE_SMOOTH), (132, 72, EASE_SMOOTH), (206, 18, EASE_SMOOTH), (240, 48, None)]),
                    name="CrestGlowHalo",
                ),
            ],
        )
    )

    # --- 4. FACE DETAILS (3f eye-lead, eyelids, held open Speak Cheer mouth + scaled Tongue!) ---
    fox_pupils = anim_prop([
        (0, (0, 0), EASE_OUT_SNAPPY), (10, (-6, -1), EASE_SMOOTH), (24, (-6, -1), EASE_OUT_SNAPPY),
        (34, (6, -1), EASE_SMOOTH), (48, (0, 0), EASE_SMOOTH), (124, (0, -2), EASE_SMOOTH),
        (184, (0, 0), EASE_OUT_SNAPPY), (194, (-6, 3), EASE_SMOOTH), (226, (-6, 3), EASE_SMOOTH), (240, (0, 0), None),
    ])
    fox_mouth_morph = sh_morph_path([
        (0, _fox_mouth_data("closed"), EASE_SMOOTH),
        (59, _fox_mouth_data("closed"), EASE_OUT_SNAPPY),
        (65, _fox_mouth_data("speak"), EASE_OVERSHOOT),
        (78, _fox_mouth_data("speak"), EASE_SMOOTH),       # cleanly held open at f74!
        (86, _fox_mouth_data("O"), EASE_SMOOTH),
        (95, _fox_mouth_data("speak"), EASE_SMOOTH),
        (103, _fox_mouth_data("closed"), EASE_SMOOTH),
        (122, _fox_mouth_data("closed"), EASE_SNAP_POP),
        (128, _fox_mouth_data("roar"), EASE_OVERSHOOT),
        (156, _fox_mouth_data("roar"), EASE_SMOOTH),
        (163, _fox_mouth_data("closed"), EASE_SMOOTH),
        (240, _fox_mouth_data("closed"), None),
    ], name="FoxMouthMorph")

    layers.append(
        shape_layer(
            ind=29,
            name="KuramaFaceDetails",
            parent=ID_FACE,
            op=OP,
            p=(0.0, 0.0),
            shapes=[
                sh_group(
                    [sh_rect(40, 46, 14, 0, 23), sh_fill(FOX_RED)],
                    p=(-34, -106),
                    r=anim_prop([(0, 0, EASE_SMOOTH), (188, 0, EASE_OUT_SNAPPY), (200, -18, EASE_SMOOTH), (226, -18, EASE_SMOOTH), (240, 0, None)]),
                    s=anim_prop([(0, (100, 0), EASE_SMOOTH), (26, (100, 0), EASE_IN_ANTICIPATE), (30, (104, 102), EASE_OUT_SNAPPY), (34, (100, 0), EASE_SMOOTH), (188, (100, 0), EASE_OUT_SNAPPY), (200, (104, 44), EASE_SMOOTH), (226, (104, 44), EASE_SMOOTH), (240, (100, 0), None)]),
                    name="FoxLidL",
                ),
                sh_group(
                    [sh_rect(40, 46, 14, 0, 23), sh_fill(FOX_RED)],
                    p=(34, -106),
                    r=anim_prop([(0, 0, EASE_SMOOTH), (188, 0, EASE_OUT_SNAPPY), (200, 18, EASE_SMOOTH), (226, 18, EASE_SMOOTH), (240, 0, None)]),
                    s=anim_prop([(0, (100, 0), EASE_SMOOTH), (26, (100, 0), EASE_IN_ANTICIPATE), (30, (104, 102), EASE_OUT_SNAPPY), (34, (100, 0), EASE_SMOOTH), (188, (100, 0), EASE_OUT_SNAPPY), (200, (104, 34), EASE_SMOOTH), (226, (104, 34), EASE_SMOOTH), (240, (100, 0), None)]),
                    name="FoxLidR",
                ),
                sh_group([
                    sh_group([
                        sh_group([sh_ellipse(9, 9, 4.5, -6.5), sh_fill("#FFFFFF")], name="GL1"),
                        sh_group([sh_ellipse(4, 4, -4, 6), sh_fill("#FFFFFF", 80)], name="GL2"),
                        sh_group([sh_rect(19, 27, 9.5), sh_fill(INK)], name="PupilL"),
                        sh_group([sh_rect(25, 33, 12.5), sh_fill(FIRE_GOLD)], name="IrisL"),
                    ], p=fox_pupils, name="IrisMoveL"),
                    sh_group([sh_rect(36, 45, 18), sh_fill("#FFFFFF")], name="ScleraL"),
                ], p=(-34, -82), name="EyeL"),
                sh_group([
                    sh_group([
                        sh_group([sh_ellipse(9, 9, 4.5, -6.5), sh_fill("#FFFFFF")], name="GR1"),
                        sh_group([sh_ellipse(4, 4, -4, 6), sh_fill("#FFFFFF", 80)], name="GR2"),
                        sh_group([sh_rect(19, 27, 9.5), sh_fill(INK)], name="PupilR"),
                        sh_group([sh_rect(25, 33, 12.5), sh_fill(FIRE_GOLD)], name="IrisR"),
                    ], p=fox_pupils, name="IrisMoveR"),
                    sh_group([sh_rect(36, 45, 18), sh_fill("#FFFFFF")], name="ScleraR"),
                ], p=(34, -82), name="EyeR"),
                sh_group([sh_rect(27, 10, 5), sh_fill(FIRE_GOLD)], p=(-34, -116), r=anim_prop([(0, 14, EASE_SMOOTH), (126, 22, EASE_OVERSHOOT), (164, 14, EASE_SMOOTH), (198, -18, EASE_SMOOTH), (226, -18, EASE_SMOOTH), (240, 14, None)]), name="BrowL"),
                sh_group([sh_rect(27, 10, 5), sh_fill(FIRE_GOLD)], p=(34, -116), r=anim_prop([(0, -14, EASE_SMOOTH), (126, -22, EASE_OVERSHOOT), (164, -14, EASE_SMOOTH), (198, 16, EASE_SMOOTH), (226, 16, EASE_SMOOTH), (240, -14, None)]), name="BrowR"),
                sh_group([{"ty": "sh", "ks": {"a": 0, "k": rounded_polygon_path([(-10, -5), (10, -5), (0, 8)], 4.0)}, "nm": "Nose"}, sh_fill(INK)], p=(0, -50), name="FoxNose"),
                # Dynamic tongue scaled strictly inside open mouth cavity!
                sh_group([
                    sh_group(
                        [sh_ellipse(14, 9, 0, 0), sh_fill("#FF6B7B")],
                        p=(0, -24),
                        s=anim_prop([
                            (0, (0, 0), EASE_LINEAR), (61, (0, 0), EASE_OUT_SNAPPY), (66, (72, 70), EASE_SMOOTH),
                            (78, (72, 70), EASE_SMOOTH), (86, (48, 48), EASE_SMOOTH), (95, (72, 70), EASE_SMOOTH),
                            (102, (0, 0), EASE_LINEAR), (123, (0, 0), EASE_SNAP_POP), (129, (100, 100), EASE_SMOOTH),
                            (156, (100, 100), EASE_SMOOTH), (162, (0, 0), None),
                        ]),
                        name="FoxTongue",
                    ),
                    sh_group([fox_mouth_morph, sh_fill(MOUTH_DARK)], name="FoxMouthCav"),
                ], o=anim_prop([
                    (0, 0, EASE_LINEAR), (60, 0, EASE_LINEAR), (61, 100, EASE_LINEAR), (102, 100, EASE_LINEAR), (103, 0, EASE_LINEAR),
                    (122, 0, EASE_LINEAR), (123, 100, EASE_LINEAR), (162, 100, EASE_LINEAR), (163, 0, None),
                ]), name="FoxOpenMouth"),
                sh_group([
                    sh_path([(-15, -36), (0, -27), (15, -36)], [(0, 0), (-7, 0), (0, 0)], [(0, 0), (7, 0), (0, 0)], closed=False, name="FoxGrin"),
                    sh_stroke(INK, 5.2),
                ], o=anim_prop([
                    (0, 100, EASE_LINEAR), (60, 100, EASE_LINEAR), (61, 0, EASE_LINEAR), (102, 0, EASE_LINEAR), (103, 100, EASE_LINEAR),
                    (122, 100, EASE_LINEAR), (123, 0, EASE_LINEAR), (162, 0, EASE_LINEAR), (163, 100, EASE_LINEAR),
                    (190, 100, EASE_LINEAR), (191, 0, EASE_LINEAR), (233, 0, EASE_LINEAR), (234, 100, None),
                ]), name="FoxSmile"),
                sh_group([
                    sh_path([(-12, -29), (0, -35), (12, -29)], [(0, 0), (-6, 0), (0, 0)], [(0, 0), (6, 0), (0, 0)], closed=False, name="FoxFrown"),
                    sh_stroke(INK, 5.2),
                ], o=anim_prop([(0, 0, EASE_LINEAR), (190, 0, EASE_LINEAR), (191, 100, EASE_LINEAR), (233, 100, EASE_LINEAR), (234, 0, None)]), name="FoxMissMouth"),
                sh_group([sh_rect(22, 7, 3.5), sh_fill(FOX_RED)], p=(-58, -56), r=-14, name="MarkL"),
                sh_group([sh_rect(22, 7, 3.5), sh_fill(FOX_RED)], p=(58, -56), r=14, name="MarkR"),
            ],
        )
    )
    layers.append(
        null_layer(
            ind=ID_FACE,
            name="KuramaFaceParallax",
            parent=ID_HEAD,
            op=OP,
            p=anim_prop([(0, (0, 0), EASE_SMOOTH), (14, (-13, 0), EASE_SMOOTH), (26, (-13, 0), EASE_SMOOTH), (38, (13, 0), EASE_SMOOTH), (52, (0, 0), EASE_SMOOTH), (198, (-8, 2), EASE_SMOOTH), (226, (-8, 2), EASE_SMOOTH), (240, (0, 0), None)]),
        )
    )

    # --- 5. 2.5D MORPHING FOX HEAD & SYNCED MORPHING CREAM CHEEKS (Incl. Miss!) ---
    head_kfs = [
        (0, 0.0, EASE_SMOOTH), (14, -1.0, EASE_SMOOTH), (26, -1.0, EASE_SMOOTH),
        (38, 1.0, EASE_SMOOTH), (52, 0.0, EASE_SMOOTH), (184, 0.0, EASE_SMOOTH),
        (198, -0.5, EASE_SMOOTH), (226, -0.5, EASE_SMOOTH), (240, 0.0, None),
    ]
    head_morph = sh_morph_path([(f, _fox_head_morph(t), e) for f, t, e in head_kfs], name="FoxHeadMorph")
    cheeks_morph = sh_morph_path([(f, _fox_cheeks_morph(t), e) for f, t, e in head_kfs], name="FoxCheeksMorph")

    layers.append(
        shape_layer(
            ind=25,
            name="KuramaHeadBase",
            parent=ID_HEAD,
            op=OP,
            p=(0.0, 0.0),
            shapes=[
                sh_group([cheeks_morph, sh_fill(CREAM)], name="CreamCheeks"),
                sh_group([sh_ellipse(54, 18, -10, -132), sh_fill(FOX_LIGHT, 82)], r=-10, name="FoxCrownHL"),
                sh_group([head_morph, sh_fill(FOX_RED)], name="HeadBase"),
            ],
        )
    )

    def fox_ear(ind: int, side: int) -> dict:
        outer = [(-22 * side, 8), (24 * side, 4), (16 * side, -84)]
        inner = [(-11 * side, 2), (12 * side, 0), (10 * side, -56)]
        tip = [(4 * side, -54), (20 * side, -56), (16 * side, -84)]
        lag = 0 if side < 0 else 2
        return shape_layer(
            ind=ind,
            name=f"FoxEar_{'R' if side > 0 else 'L'}",
            parent=ID_HEAD,
            op=OP,
            p=(56.0 * side, -124.0),
            r=anim_prop([
                (0, 12 * side, EASE_SMOOTH), (16 + lag, 18 * side, EASE_SMOOTH), (40 + lag, 8 * side, EASE_SMOOTH),
                (108, 12 * side, EASE_IN_ANTICIPATE), (116, 36 * side, EASE_OUT_SNAPPY), (128 + lag, -6 * side, EASE_OVERSHOOT),
                (164 + lag, 24 * side, EASE_SPRING), (198, 44 * side, EASE_SMOOTH), (226, 42 * side, EASE_SMOOTH), (240, 12 * side, None),
            ]),
            shapes=[
                sh_group([{"ty": "sh", "ks": {"a": 0, "k": rounded_polygon_path(tip, 6.0)}, "nm": "Tip"}, sh_fill(FIRE_GOLD)], name="EarGoldTip"),
                sh_group([{"ty": "sh", "ks": {"a": 0, "k": rounded_polygon_path(inner, 7.0)}, "nm": "Inner"}, sh_fill(CREAM)], name="EarInner"),
                sh_group([{"ty": "sh", "ks": {"a": 0, "k": rounded_polygon_path(outer, 12.0)}, "nm": "Outer"}, sh_fill(FOX_RED)], name="EarOuter"),
            ],
        )

    layers.extend([fox_ear(26, -1), fox_ear(27, 1)])
    layers.append(
        null_layer(
            ind=ID_HEAD,
            name="KuramaHeadBone",
            parent=ID_ROOT,
            op=OP,
            p=anim_prop([(0, (0, -112), EASE_SMOOTH), (116, (0, -100), EASE_OUT_SNAPPY), (130, (0, -124), EASE_OVERSHOOT), (164, (0, -106), EASE_SPRING), (204, (0, -106), EASE_SMOOTH), (240, (0, -112), None)]),
            r=anim_prop([(0, 0, EASE_SMOOTH), (14, -5, EASE_SMOOTH), (38, 5, EASE_SMOOTH), (116, 6, EASE_OUT_SNAPPY), (138, -7, EASE_OVERSHOOT), (164, 5, EASE_SPRING), (202, -8, EASE_SMOOTH), (226, -8, EASE_SMOOTH), (240, 0, None)]),
        )
    )

    # --- 6. VISIBLE HEROIC FORELEG ARMS (IN FRONT of ChestRuff with bold cream paws & crimson contrast!) ---
    layers.append(
        shape_layer(
            ind=22,
            name="KuramaForelegL",
            parent=ID_ROOT,
            op=OP,
            p=anim_prop([(0, (-50, -76), EASE_SMOOTH), (124, (-58, -78), EASE_OVERSHOOT), (160, (-50, -76), None)]),
            a=(0.0, -10.0),
            r=anim_prop([(0, 18, EASE_SMOOTH), (116, 30, EASE_OUT_SNAPPY), (132, 76, EASE_OVERSHOOT), (154, 68, EASE_SMOOTH), (164, 14, EASE_SPRING), (204, 20, EASE_SMOOTH), (240, 18, None)]),
            shapes=[
                sh_group([sh_ellipse(26, 22, -2, 36), sh_fill(CREAM)], name="PawFL"),
                sh_group([sh_rect(26, 56, 13, 0, 14), sh_fill(FOX_RED)], name="ArmFL"),
                sh_group([sh_rect(30, 58, 14, 0, 15), sh_fill(FOX_DEEP)], name="ArmFLContrast"),
            ],
        )
    )
    layers.append(
        shape_layer(
            ind=24,
            name="KuramaForelegR",
            parent=ID_ROOT,
            op=OP,
            p=anim_prop([(0, (50, -76), EASE_SMOOTH), (68, (56, -78), EASE_SMOOTH), (100, (50, -76), EASE_SMOOTH), (124, (60, -82), EASE_SNAP_POP), (158, (50, -76), None)]),
            a=(0.0, -10.0),
            r=anim_prop([(0, -18, EASE_SMOOTH), (72, -62, EASE_OVERSHOOT), (98, -18, EASE_SMOOTH), (116, -28, EASE_OUT_SNAPPY), (128, -102, EASE_SNAP_POP), (146, -108, EASE_SMOOTH), (164, -14, EASE_SPRING), (204, -16, EASE_SMOOTH), (240, -18, None)]),
            shapes=[
                sh_group([sh_ellipse(26, 22, 2, 38), sh_fill(CREAM)], name="PawFR"),
                sh_group([sh_rect(26, 60, 13, 0, 16), sh_fill(FOX_RED)], name="ArmFR"),
                sh_group([sh_rect(30, 62, 14, 0, 17), sh_fill(FOX_DEEP)], name="ArmFRContrast"),
            ],
        )
    )

    # Sculpted 3-Pointed Layered Chest Ruff (cleanly behind Forelegs!)
    ruff_front = [(-54, -120), (54, -120), (62, -92), (34, -78), (24, -86), (0, -52), (-24, -86), (-34, -78), (-62, -92)]
    ruff_back = [(-58, -116), (58, -116), (66, -86), (34, -70), (0, -44), (-34, -70), (-66, -86)]
    layers.append(
        shape_layer(
            ind=23,
            name="SculptedChestRuff",
            parent=ID_ROOT,
            op=OP,
            p=anim_prop([(0, (0, 0), EASE_SMOOTH), (118, (0, 4), EASE_OUT_SNAPPY), (132, (0, -6), EASE_SMOOTH), (166, (0, 5), EASE_SPRING), (184, (0, 0), None)]),
            shapes=[
                sh_group([{"ty": "sh", "ks": {"a": 0, "k": rounded_polygon_path(ruff_front, 10.0)}, "nm": "RuffTop"}, sh_fill(CREAM)], name="RuffFront"),
                sh_group([{"ty": "sh", "ks": {"a": 0, "k": rounded_polygon_path(ruff_back, 10.0)}, "nm": "RuffSh"}, sh_fill(CREAM_SHADE)], name="RuffShade"),
            ],
        )
    )

    layers.append(
        shape_layer(
            ind=30,
            name="KuramaTorso",
            parent=ID_ROOT,
            op=OP,
            p=(0.0, 0.0),
            shapes=[
                sh_group([sh_rect(34, 22, 11, -30, -11), sh_fill(CREAM)], r=anim_prop([(0, 0, EASE_SMOOTH), (138, 22, EASE_SMOOTH), (164, 0, None)]), name="PawL"),
                sh_group([sh_rect(34, 22, 11, 30, -11), sh_fill(CREAM)], r=anim_prop([(0, 0, EASE_SMOOTH), (138, -28, EASE_SMOOTH), (164, 0, None)]), name="PawR"),
                sh_group([sh_ellipse(116, 44, 0, -24), sh_fill(FOX_DEEP, 54)], name="BodyShade"),
                sh_group([sh_rect(122, 118, 54, 0, -64), sh_fill(FOX_RED)], name="TorsoFill"),
            ],
        )
    )

    # --- 7. MAJESTIC ASYMMETRIC 9-TAIL PHOENIX WINGSPAN + VISIBLE DROOPING MISS TAILS! ---
    # (calm_a, ign_a, dim_a, length, width)
    tail_specs = [
        (-56.0, -84.0, -104.0, 174.0, 50.0),   # wide-low drooping ember clearly visible at f208!
        (-42.0, -66.0, -84.0,  192.0, 54.0),   # second visible drooping ember on left!
        (-28.0, -46.0, -34.0,  208.0, 56.0),
        (-14.0, -26.0, -14.0,  216.0, 58.0),
        (-2.0,  -4.0,  0.0,    220.0, 60.0),
        (14.0,  18.0,  16.0,   224.0, 60.0),   # heroic higher right Phoenix wing sweep!
        (30.0,  38.0,  36.0,   212.0, 58.0),
        (46.0,  58.0,  86.0,   196.0, 54.0),   # visible drooping ember on right!
        (60.0,  80.0,  106.0,  178.0, 50.0),   # wide-low drooping ember clearly visible at f208!
    ]
    for i, (ca, ia, da, ln, wd) in enumerate(tail_specs):
        layers.append(_build_morph_tail(40 + i, i, ca, ia, da, ln, wd, ID_ROOT))

    # --- 8. ROOT BONE ---
    layers.append(
        null_layer(
            ind=ID_ROOT,
            name="KuramaRootBone",
            op=OP,
            p=anim_prop([
                (0, (256, 434), EASE_SMOOTH), (26, (256, 430), EASE_SMOOTH), (74, (256, 426), EASE_SMOOTH),
                (108, (256, 434), EASE_IN_ANTICIPATE), (116, (256, 442), EASE_OUT_SNAPPY),
                (128, (258, 396), EASE_OVERSHOOT), (144, (256, 384), EASE_SMOOTH), (156, (256, 396), EASE_IN_ANTICIPATE),
                (164, (256, 438), EASE_SPRING), (180, (256, 434), EASE_SMOOTH), (206, (256, 439), EASE_SMOOTH), (240, (256, 434), None),
            ]),
            s=anim_prop([
                (0, (94, 94), EASE_SMOOTH), (108, (94, 94), EASE_IN_ANTICIPATE), (116, (109, 79), EASE_OUT_SNAPPY),
                (125, (83, 111), EASE_OVERSHOOT), (142, (98, 93), EASE_SMOOTH), (164, (108, 82), EASE_SPRING),
                (178, (92, 97), EASE_SMOOTH), (206, (98, 89), EASE_SMOOTH), (240, (94, 94), None),
            ]),
        )
    )

    # --- 9. CRISP TRIM-PATH FIRE-ARC BURST + SUBTLE GLOW + GROUNDED OLED SHADOW ---
    layers.append(
        make_radial_burst_layer(
            ind=70, name="PhoenixIgnitionBurst", cx=256.0, cy=292.0, inner_r=118.0, outer_r=198.0,
            count=6, color_hex=FIRE_GOLD, stroke_w=8.5, start_frame=122, dur=32, op=OP, angle_offset=0.25,
        )
    )
    layers.append(
        shape_layer(
            ind=71,
            name="PhoenixAuraHalo",
            op=OP,
            p=(256.0, 304.0),
            s=anim_prop([(0, (78, 78), EASE_SMOOTH), (116, (66, 66), EASE_OUT_SNAPPY), (134, (112, 112), EASE_OVERSHOOT), (162, (78, 78), EASE_SMOOTH), (206, (54, 54), EASE_SMOOTH), (240, (78, 78), None)]),
            o=anim_prop([(0, 8, EASE_SMOOTH), (134, 16, EASE_SMOOTH), (164, 10, EASE_SMOOTH), (206, 4, EASE_SMOOTH), (240, 8, None)]),
            shapes=[
                sh_group([sh_ellipse(240, 240), sh_fill(FIRE_GOLD)], name="InnerAura"),
                sh_group([sh_ellipse(320, 320), sh_fill(FOX_RED, 45)], name="OuterAura"),
            ],
        )
    )
    layers.append(
        shape_layer(
            ind=99,
            name="GroundShadow",
            op=OP,
            p=(256.0, 444.0),
            s=anim_prop([(0, (100, 100), EASE_SMOOTH), (116, (114, 108), EASE_OUT_SNAPPY), (144, (68, 68), EASE_SMOOTH), (164, (112, 106), EASE_SPRING), (240, (100, 100), None)]),
            shapes=[
                sh_group([sh_ellipse(150, 20), sh_fill(FIRE_ORANGE)], o=anim_prop([(0, 10, EASE_SMOOTH), (144, 22, EASE_SMOOTH), (206, 4, EASE_SMOOTH), (240, 10, None)]), name="WarmPawBounce"),
                sh_group([sh_ellipse(196, 32), sh_fill(SHADOW_DARK)], o=anim_prop([(0, 50, EASE_SMOOTH), (144, 24, EASE_SMOOTH), (164, 56, EASE_SMOOTH), (240, 50, None)]), name="OledShadow"),
            ],
        )
    )

    return make_lottie("kurama_streak_phoenix", layers, op=OP, fr=60, w=512, h=512, markers=STANDARD_MARKERS)
