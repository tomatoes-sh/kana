"""Micro-UI 60fps Lottie bursts (<= 5.0 KB minified JSON, <= 4 animated layers).

1. correct_sparkle_burst.json (R4.1: 160x160, 60fps, 24f / 400ms, 3 staggered stars)
2. streak_halo_burst.json     (R6.1: 160x160, 60fps, 40f / 667ms, halo ring + 3 flame sparks)
"""
from __future__ import annotations

from typing import Any

from lottie_core import (
    EASE_EXIT_ACCEL,
    EASE_FAST_OUT,
    EASE_PINPOINT,
    EASE_SETTLE,
    anim_prop,
    make_lottie,
    sh_ellipse,
    sh_fill,
    sh_group,
    sh_star,
    sh_stroke,
    shape_layer,
)


def build_correct_sparkle_burst() -> dict[str, Any]:
    op = 24
    # Layer 1: Lead top-right star (0->5f pop 115%, 5->12f settle 95%, 12->24f pinpoint exit)
    lead = shape_layer(
        ind=1,
        name="star_lead",
        op=op,
        p=anim_prop([(0, (80, 80), EASE_FAST_OUT), (13, (118, 44), EASE_SETTLE), (24, (124, 38), None)]),
        s=anim_prop(
            [
                (0, (0, 0), EASE_FAST_OUT),
                (5, (115, 115), EASE_SETTLE),
                (12, (95, 95), EASE_PINPOINT),
                (24, (0, 0), None),
            ]
        ),
        r=anim_prop([(0, -10, EASE_FAST_OUT), (16, 22, EASE_SETTLE), (24, 32, None)]),
        o=anim_prop([(0, 100, "hold"), (17, 100, EASE_EXIT_ACCEL), (24, 0, None)]),
        shapes=[sh_group([sh_star(22, 8, points=4, name="S1"), sh_fill("#58CC02")], name="LeadStar")],
    )

    # Layer 2: Secondary bottom-left Yuzu star (+33ms / +2f stagger)
    sec_a = shape_layer(
        ind=2,
        name="star_sec_a",
        op=op,
        p=anim_prop([(2, (80, 80), EASE_FAST_OUT), (15, (42, 112), EASE_SETTLE), (24, (36, 118), None)]),
        s=anim_prop(
            [
                (0, (0, 0), "hold"),
                (2, (0, 0), EASE_FAST_OUT),
                (8, (104, 104), EASE_SETTLE),
                (14, (86, 86), EASE_PINPOINT),
                (24, (0, 0), None),
            ]
        ),
        r=anim_prop([(2, 0, EASE_FAST_OUT), (18, 35, None)]),
        o=anim_prop([(0, 0, "hold"), (2, 100, "hold"), (17, 100, EASE_EXIT_ACCEL), (24, 0, None)]),
        shapes=[sh_group([sh_star(16, 6, points=4, name="S2"), sh_fill("#FFB800")], name="SecStarA")],
    )

    # Layer 3: Secondary top-left bright lime star (+67ms / +4f stagger)
    sec_b = shape_layer(
        ind=3,
        name="star_sec_b",
        op=op,
        p=anim_prop([(4, (80, 80), EASE_FAST_OUT), (16, (44, 48), EASE_SETTLE), (24, (38, 42), None)]),
        s=anim_prop(
            [
                (0, (0, 0), "hold"),
                (4, (0, 0), EASE_FAST_OUT),
                (10, (98, 98), EASE_SETTLE),
                (15, (82, 82), EASE_PINPOINT),
                (24, (0, 0), None),
            ]
        ),
        r=anim_prop([(4, 0, EASE_FAST_OUT), (20, -30, None)]),
        o=anim_prop([(0, 0, "hold"), (4, 100, "hold"), (18, 100, EASE_EXIT_ACCEL), (24, 0, None)]),
        shapes=[sh_group([sh_star(14, 5, points=4, name="S3"), sh_fill("#7AE52E")], name="SecStarB")],
    )

    return make_lottie("correct_sparkle_burst", [lead, sec_a, sec_b], op=op, fr=60, w=160, h=160)


def build_streak_halo_burst() -> dict[str, Any]:
    op = 40
    # Layer 1: Expanding Yuzu-Gold halo ring (0->4f anticipation dip, 4->29f expand to 235%, 10->32f fade)
    ring = shape_layer(
        ind=1,
        name="halo_ring",
        op=op,
        p=(80, 80),
        s=anim_prop(
            [
                (0, (56, 56), EASE_SETTLE),
                (4, (50, 50), EASE_FAST_OUT),
                (29, (206, 206), EASE_SETTLE),
                (40, (212, 212), None),
            ]
        ),
        o=anim_prop([(0, 90, "hold"), (10, 90, EASE_EXIT_ACCEL), (32, 0, None)]),
        shapes=[sh_group([sh_ellipse(54, 54, name="Ring"), sh_stroke("#FFB800", 6.0)], name="HaloRing")],
    )

    def spark(ind: int, nm: str, t0: int, peak: float, p0: tuple[float, float], p1: tuple[float, float], col: str, r1: float, end_f: int) -> dict[str, Any]:
        return shape_layer(
            ind=ind,
            name=nm,
            op=op,
            p=anim_prop([(t0, p0, EASE_FAST_OUT), (end_f, p1, None)]),
            s=anim_prop(
                [
                    (0, (0, 0), "hold"),
                    (t0, (0, 0), EASE_FAST_OUT),
                    (t0 + 8, (peak, peak), EASE_SETTLE),
                    (t0 + 16, (peak * 0.84, peak * 0.84), EASE_PINPOINT),
                    (end_f, (0, 0), None),
                ]
            ),
            r=anim_prop([(t0, 0, EASE_FAST_OUT), (end_f, r1, None)]),
            o=anim_prop([(0, 0, "hold"), (t0, 100, "hold"), (end_f - 8, 100, EASE_EXIT_ACCEL), (end_f, 0, None)]),
            shapes=[sh_group([sh_star(16, 6, points=4, name="Sp"), sh_fill(col)], name=nm)],
        )

    s_top = spark(2, "spark_top", 4, 108, (80, 76), (80, 26), "#FFB800", 28, 35)
    s_left = spark(3, "spark_left", 5, 100, (76, 80), (36, 52), "#FF9600", -32, 37)
    s_right = spark(4, "spark_right", 6, 100, (84, 80), (124, 52), "#FFD24D", 32, 40)
    return make_lottie("streak_halo_burst", [s_top, s_left, s_right, ring], op=op, fr=60, w=160, h=160)
