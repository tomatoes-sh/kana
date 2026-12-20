"""Reward Treasure Chest spot rig (R6.2: 320x320, 30fps, 93f, <= 30 KB minified JSON).

Markers:
- idle      (0..48, 1600ms): calm breathe + golden clasp glint
- celebrate (48..81, 1100ms): 0-100ms anticipation squash -> 100-433ms lid overshoot pop
                              -> 200-867ms upper fan of 5 Sky/Yuzu gems + Wakaba crest seal
- miss      (81..93, 400ms): locked rattle shake, zero vertical bounce
"""
from __future__ import annotations

from typing import Any

from lottie_core import (
    CHEST_MARKERS_30FPS,
    EASE_DECEL,
    EASE_EXIT_ACCEL,
    EASE_FAST_OUT,
    EASE_PINPOINT,
    EASE_SETTLE,
    EASE_SINE,
    anim_prop,
    hold_visibility,
    make_lottie,
    null_layer,
    rounded_polygon_path,
    sh_ellipse,
    sh_fill,
    sh_group,
    sh_path,
    sh_rect,
    sh_star,
    shape_layer,
)

OP_CHEST = 93


def build_reward_treasure_chest() -> dict[str, Any]:
    root = null_layer(
        ind=1,
        name="chest_root",
        op=OP_CHEST,
        p=anim_prop(
            [
                (0, (160, 268), EASE_SINE),
                (24, (160, 270), EASE_SINE),
                (48, (160, 268), EASE_SETTLE),
                (51, (160, 273), EASE_FAST_OUT),
                (57, (160, 256), EASE_SETTLE),
                (62, (160, 268), "hold"),
                (81, (160, 268), EASE_SETTLE),
                (84, (153, 268), EASE_SETTLE),
                (87, (166, 268), EASE_SETTLE),
                (90, (157, 268), EASE_SETTLE),
                (93, (160, 268), None),
            ]
        ),
        s=anim_prop(
            [
                (0, (100, 100), EASE_SINE),
                (24, (102, 98), EASE_SINE),
                (48, (100, 100), EASE_SETTLE),
                (51, (108, 91), EASE_FAST_OUT),
                (57, (95, 107), EASE_SETTLE),
                (62, (103, 97), EASE_DECEL),
                (68, (100, 100), None),
            ]
        ),
        r=anim_prop(
            [
                (0, 0, "hold"),
                (81, 0, EASE_SETTLE),
                (84, -6, EASE_SETTLE),
                (87, 5, EASE_SETTLE),
                (90, -3, EASE_SETTLE),
                (93, 0, None),
            ]
        ),
    )

    shadow = shape_layer(
        ind=20,
        name="ground_shadow",
        op=OP_CHEST,
        p=(160, 276),
        s=anim_prop([(48, (100, 100), EASE_SETTLE), (51, (108, 104), EASE_FAST_OUT), (57, (84, 86), EASE_SETTLE), (63, (100, 100), None)]),
        shapes=[sh_group([sh_ellipse(178, 26), sh_fill("#222634", 18)], name="Shd")],
    )

    # Chest base box (indigo wood + Yuzu gold bands + front clasp)
    vault = shape_layer(
        ind=12,
        name="chest_vault",
        op=OP_CHEST,
        parent=1,
        p=(0, -46),
        shapes=[
            # Front Yuzu clasp lock (top)
            sh_group([sh_rect(14, 14, 4, 0, -24), sh_fill("#9E6400")], name="Keyhole"),
            sh_group([sh_rect(34, 38, 10, 0, -26), sh_fill("#FFB800")], name="ClaspFace"),
            sh_group([sh_rect(34, 42, 10, 0, -23), sh_fill("#D99400")], name="ClaspLip"),
            # Vertical Yuzu straps
            sh_group([sh_rect(16, 86, 4, -52, 0), sh_fill("#FFB800")], name="StrapL"),
            sh_group([sh_rect(16, 86, 4, 52, 0), sh_fill("#FFB800")], name="StrapR"),
            # Vault body face + bottom bevel
            sh_group([sh_rect(154, 78, 16, 0, -3), sh_fill("#264373")], name="BoxFace"),
            sh_group([sh_rect(154, 86, 16, 0, 2), sh_fill("#182C4F")], name="BoxLip"),
        ],
    )

    # Warm golden interior glow visible when lid opens
    glow_o = hold_visibility([(51, 81)], OP_CHEST)
    interior = shape_layer(
        ind=11,
        name="chest_interior",
        op=OP_CHEST,
        parent=1,
        p=(0, -84),
        o=glow_o,
        shapes=[
            sh_group([sh_ellipse(126, 26, 0, 2), sh_fill("#FFE57A")], name="GoldGlow"),
            sh_group([sh_rect(140, 28, 10, 0, 0), sh_fill("#14223D")], name="DarkWell"),
        ],
    )

    # Domed chest lid (100-433ms / f51->57->61 pop with explicit 114% overshoot)
    lid = shape_layer(
        ind=8,
        name="chest_lid",
        op=OP_CHEST,
        parent=1,
        p=anim_prop(
            [
                (0, (0, -96), "hold"),
                (51, (0, -96), EASE_FAST_OUT),
                (57, (0, -126), EASE_SETTLE),
                (61, (0, -118), "hold"),
                (80, (0, -118), EASE_SETTLE),
                (81, (0, -96), None),
            ]
        ),
        s=anim_prop(
            [
                (0, (100, 100), "hold"),
                (51, (100, 100), EASE_FAST_OUT),
                (57, (114, 114), EASE_SETTLE),
                (61, (100, 100), None),
            ]
        ),
        r=anim_prop(
            [
                (0, 0, "hold"),
                (51, 0, EASE_FAST_OUT),
                (57, -14, EASE_SETTLE),
                (61, -9, "hold"),
                (80, -9, EASE_SETTLE),
                (81, 0, None),
            ]
        ),
        shapes=[
            sh_group([sh_rect(112, 10, 5, -6, -12), sh_fill("#5376B0")], name="LidSheen"),
            sh_group([sh_rect(16, 46, 5, -52, 0), sh_fill("#FFD24D")], name="LidStrapL"),
            sh_group([sh_rect(16, 46, 5, 52, 0), sh_fill("#FFD24D")], name="LidStrapR"),
            sh_group([sh_rect(162, 42, 18, 0, -2), sh_fill("#325794")], name="LidFace"),
            sh_group([sh_rect(162, 48, 18, 0, 2), sh_fill("#203A66")], name="LidLip"),
        ],
    )

    # Hero Celebration Wakaba + Yuzu Crest Medallion rising cleanly above lid (f55->62->81)
    seal = shape_layer(
        ind=4,
        name="hanko_seal",
        op=OP_CHEST,
        p=anim_prop(
            [
                (54, (160, 178), "hold"),
                (55, (160, 176), EASE_FAST_OUT),
                (62, (160, 106), EASE_SETTLE),
                (67, (160, 114), "hold"),
                (81, (160, 114), None),
            ]
        ),
        s=anim_prop(
            [
                (0, (0, 0), "hold"),
                (55, (0, 0), EASE_FAST_OUT),
                (62, (115, 115), EASE_SETTLE),
                (66, (97, 97), EASE_DECEL),
                (70, (100, 100), "hold"),
                (81, (0, 0), None),
            ]
        ),
        o=hold_visibility([(55, 81)], OP_CHEST),
        shapes=[
            # Inner bright star emblem
            sh_group([sh_star(22, 9, points=4), sh_fill("#FFF8DC")], name="CrestStar"),
            # Wakaba green medallion face + deep green bevel
            sh_group([sh_ellipse(74, 74, 0, -2), sh_fill("#58CC02")], name="SealFace"),
            sh_group([sh_ellipse(78, 78, 0, 3), sh_fill("#439E00")], name="SealLip"),
            sh_group([sh_ellipse(88, 88, 0, 1), sh_fill("#FFB800")], name="SealRim"),
        ],
    )

    # Staggered upper fan of 4 geometric gems (+100ms after lid launch: f54->63->75)
    gem_specs = [
        (5, "gem_fl", 54, (160, 174), (72, 96), "#1CB0F6", -32),
        (6, "gem_ml", 55, (160, 174), (106, 62), "#FFB800", -18),
        (7, "gem_mr", 56, (160, 174), (214, 62), "#1CB0F6", 18),
        (9, "gem_fr", 57, (160, 174), (248, 96), "#FFD24D", 32),
    ]
    gem_diamond = rounded_polygon_path([(0, -16), (13, 0), (0, 16), (-13, 0)], corner_radius=3.5)
    gem_layers = []
    for g_ind, g_nm, t0, p0, p1, col, rot in gem_specs:
        gem_layers.append(
            shape_layer(
                ind=g_ind,
                name=g_nm,
                op=OP_CHEST,
                p=anim_prop([(t0, p0, EASE_FAST_OUT), (t0 + 11, p1, EASE_SETTLE), (t0 + 20, (p1[0], p1[1] - 6), None)]),
                s=anim_prop(
                    [
                        (0, (0, 0), "hold"),
                        (t0, (0, 0), EASE_FAST_OUT),
                        (t0 + 7, (110, 110), EASE_SETTLE),
                        (t0 + 14, (92, 92), EASE_PINPOINT),
                        (t0 + 21, (0, 0), None),
                    ]
                ),
                r=anim_prop([(t0, 0, EASE_FAST_OUT), (t0 + 20, rot, None)]),
                o=anim_prop([(0, 0, "hold"), (t0, 100, "hold"), (t0 + 15, 100, EASE_EXIT_ACCEL), (t0 + 21, 0, None)]),
                shapes=[
                    sh_group([sh_ellipse(6, 6, -3, -4), sh_fill("#FFFFFF", 65)], name="GShine"),
                    sh_group([{"ty": "sh", "ks": {"a": 0, "k": gem_diamond}, "nm": "GD"}, sh_fill(col)], name="GBody"),
                ],
            )
        )

    layers = [seal, *gem_layers, lid, vault, interior, shadow, root]
    return make_lottie(
        "reward_treasure_chest",
        layers,
        op=OP_CHEST,
        fr=30,
        w=320,
        h=320,
        markers=CHEST_MARKERS_30FPS,
    )
