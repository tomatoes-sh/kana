"""Shared Duolingo Feather kinematic rig & facial expression primitives (320x320, 30fps, 135f).

Strictly obeys character-animation-workflow.md:
- Parent-child bone chain: root_ground (1) -> torso (2) -> head (3), plus sibling ground_shadow.
- Secondary head/arm stagger of +2 frames (+67ms @ 30fps).
- 4 named Bodymovin markers: idle (0-72, 2400ms), speak (72-96, 800ms), celebrate (96-123, 900ms), miss (123-135, 400ms).
- Discrete "h": 1 hold keyframes for eye blinks & mouth visemes (0 ghosting, 0 linear curves).
- Pure lineless geometric fills + +12% highlight + 18% inverse-scaling ground shadow.
"""
from __future__ import annotations

from typing import Any

from lottie_core import (
    EASE_DECEL,
    EASE_EXIT_ACCEL,
    EASE_FAST_OUT,
    EASE_SETTLE,
    EASE_SINE,
    anim_prop,
    bezier_path_data,
    hold_visibility,
    null_layer,
    sh_ellipse,
    sh_fill,
    sh_group,
    sh_path,
    sh_rect,
    sh_star,
    shape_layer,
)

OP_CAST = 135


def build_cast_skeleton(
    root_x: float = 160.0,
    root_y: float = 276.0,
    torso_y_offset: float = -66.0,
    head_y_offset: float = -76.0,
    jump_px: float = 22.0,
    celebrate_torso_rot: float = 0.0,
    celebrate_head_rot: float = 0.0,
    shadow_w: float = 132.0,
    shadow_y: float = 284.0,
) -> tuple[dict[str, Any], dict[str, Any], dict[str, Any], dict[str, Any]]:
    """Return (root_ground, torso_bone, head_bone, ground_shadow_layer)."""
    # 1. Root ground: idle micro-bob (+3px / 98%), celebrate R6.3 squash-jump, miss R5.3 dip
    root = null_layer(
        ind=1,
        name="root_ground",
        op=OP_CAST,
        p=anim_prop(
            [
                (0, (root_x, root_y), EASE_SINE),
                (36, (root_x, root_y + 3), EASE_SINE),
                (72, (root_x, root_y), EASE_DECEL),
                (84, (root_x, root_y + 2), EASE_SINE),
                (96, (root_x, root_y), EASE_SETTLE),
                (99, (root_x, root_y + 5), EASE_FAST_OUT),
                (106, (root_x, root_y - jump_px), EASE_SETTLE),
                (113, (root_x, root_y + 4), EASE_DECEL),
                (120, (root_x, root_y - 1), EASE_SETTLE),
                (123, (root_x, root_y), EASE_SETTLE),
                (125, (root_x, root_y + 3), EASE_SETTLE),
                (135, (root_x, root_y), None),
            ]
        ),
        s=anim_prop(
            [
                (0, (100, 100), EASE_SINE),
                (36, (101.5, 98.2), EASE_SINE),
                (72, (100, 100), EASE_SINE),
                (96, (100, 100), EASE_SETTLE),
                (99, (108, 92), EASE_FAST_OUT),
                (106, (94, 107), EASE_SETTLE),
                (113, (106, 94), EASE_DECEL),
                (123, (100, 100), EASE_SETTLE),
                (125, (103, 97), EASE_SETTLE),
                (135, (100, 100), None),
            ]
        ),
    )

    # 2. Torso bone: speak attentive lean (-4 deg), optional celebrate lean
    torso = null_layer(
        ind=2,
        name="torso",
        op=OP_CAST,
        parent=1,
        p=(0.0, torso_y_offset),
        r=anim_prop(
            [
                (0, 0, EASE_SINE),
                (36, 1.5, EASE_SINE),
                (72, 0, EASE_DECEL),
                (76, -4.0, EASE_SINE),
                (86, -2.5, EASE_SINE),
                (96, 0, EASE_SETTLE),
                (99, -2.0, EASE_FAST_OUT),
                (106, celebrate_torso_rot, EASE_SETTLE),
                (116, celebrate_torso_rot * 0.4, EASE_SETTLE),
                (123, 0, EASE_SETTLE),
                (126, -2.5, EASE_SETTLE),
                (130, 2.0, EASE_SETTLE),
                (135, 0, None),
            ]
        ),
    )

    # 3. Head bone (+2f / +67ms lag on idle, speak, celebrate, and R5.3 miss damped head-shake)
    head = null_layer(
        ind=3,
        name="head",
        op=OP_CAST,
        parent=2,
        p=(0.0, head_y_offset),
        r=anim_prop(
            [
                (0, -1.5, EASE_SINE),
                (2, -1.5, EASE_SINE),
                (38, 2.0, EASE_SINE),
                (72, -1.5, EASE_DECEL),
                (74, 0.0, EASE_DECEL),
                (78, -5.0, EASE_SINE),
                (88, 3.0, EASE_SINE),
                (96, 0.0, EASE_SETTLE),
                (101, 2.5, EASE_FAST_OUT),
                (108, celebrate_head_rot, EASE_SETTLE),
                (117, celebrate_head_rot * 0.3, EASE_SETTLE),
                (123, 0.0, EASE_SETTLE),
                (125, -9.0, EASE_SETTLE),
                (128, 8.0, EASE_SETTLE),
                (131, -3.5, EASE_SETTLE),
                (135, 0.0, None),
            ]
        ),
    )

    # Sibling ground shadow (18% opacity, scales down to 72% at celebrate jump apex)
    shadow = shape_layer(
        ind=90,
        name="ground_shadow",
        op=OP_CAST,
        p=(root_x, shadow_y),
        s=anim_prop(
            [
                (0, (100, 100), EASE_SINE),
                (36, (102, 100), EASE_SINE),
                (72, (100, 100), EASE_SETTLE),
                (96, (100, 100), EASE_SETTLE),
                (99, (106, 104), EASE_FAST_OUT),
                (106, (72, 74) if jump_px >= 14 else (92, 92), EASE_SETTLE),
                (113, (106, 103), EASE_DECEL),
                (123, (100, 100), None),
            ]
        ),
        shapes=[sh_group([sh_ellipse(shadow_w, 22, name="ShEl"), sh_fill("#222634", 18)], name="GShadow")],
    )
    return root, torso, head, shadow


def eye_blink_scale_prop() -> dict[str, Any]:
    """Biological blink @ f58->60->63 (67ms fast shut, 100ms soft open) + gentle blink in speak."""
    return anim_prop(
        [
            (0, (100, 100), "hold"),
            (58, (100, 100), EASE_EXIT_ACCEL),
            (60, (100, 10), EASE_FAST_OUT),
            (63, (100, 100), "hold"),
            (84, (100, 100), EASE_EXIT_ACCEL),
            (86, (100, 14), EASE_FAST_OUT),
            (89, (100, 100), "hold"),
            (OP_CAST, (100, 100), None),
        ]
    )


def standard_eyes_groups(
    eye_dx: float,
    eye_y: float,
    sclera_w: float,
    sclera_h: float,
    iris_r: float,
    iris_hex: str = "#1C1821",
    lid_hex: str | None = None,
    lid_cover: float = 0.0,
    celebrate_star_eyes: bool = False,
    star_hex: str = "#FFB800",
    miss_side_eye_x: float = 0.0,
) -> list[dict[str, Any]]:
    """Build crisp Duolingo eyes with sclera, iris, catchlight, optional deadpan half-lid, and celebrate stars."""
    groups: list[dict[str, Any]] = []
    blink_s = eye_blink_scale_prop()
    normal_o = hold_visibility([(0, 100), (118, OP_CAST)], OP_CAST) if celebrate_star_eyes else 100

    # Pupil horizontal shift during miss (e.g. Rei's unimpressed side-eye)
    pupil_p = (
        anim_prop(
            [
                (0, (0, 0), "hold"),
                (123, (0, 0), EASE_FAST_OUT),
                (126, (miss_side_eye_x, 0), "hold"),
                (133, (miss_side_eye_x, 0), EASE_SETTLE),
                (135, (0, 0), None),
            ]
        )
        if abs(miss_side_eye_x) > 0.1
        else (0.0, 0.0)
    )

    for tag, sign in (("L", -1.0), ("R", 1.0)):
        cx = sign * eye_dx
        eye_items: list[dict[str, Any]] = []
        if lid_hex and lid_cover > 0.0:
            # Top-most half-lid rectangle (index 0 renders ON TOP in Bodymovin)
            lid_h = sclera_h * lid_cover
            eye_items.append(
                sh_group(
                    [sh_rect(sclera_w + 4, lid_h, 4, 0, -sclera_h * 0.5 + lid_h * 0.45), sh_fill(lid_hex)],
                    name=f"Lid{tag}",
                )
            )
        # Catchlight + Iris + Sclera (top to bottom)
        eye_items.append(
            sh_group(
                [
                    sh_group([sh_ellipse(iris_r * 0.58, iris_r * 0.58, -iris_r * 0.34, -iris_r * 0.34), sh_fill("#FFFFFF")], name=f"Gl{tag}"),
                    sh_group([sh_ellipse(iris_r * 2.0, iris_r * 2.0, 0, 0), sh_fill(iris_hex)], name=f"Ir{tag}"),
                ],
                p=pupil_p,
                name=f"Pupil{tag}",
            )
        )
        eye_items.append(sh_group([sh_ellipse(sclera_w, sclera_h, 0, 0), sh_fill("#FFFFFF")], name=f"Sc{tag}"))

        groups.append(
            sh_group(
                eye_items,
                p=(cx, eye_y),
                s=blink_s,
                o=normal_o,
                name=f"Eye{tag}",
            )
        )

        if celebrate_star_eyes:
            star_o = hold_visibility([(100, 118)], OP_CAST)
            star_s = anim_prop(
                [
                    (99, (40, 40), "hold"),
                    (100, (45, 45), EASE_FAST_OUT),
                    (106, (115, 115), EASE_SETTLE),
                    (112, (100, 100), EASE_SETTLE),
                    (118, (80, 80), None),
                ]
            )
            groups.append(
                sh_group(
                    [
                        sh_star(sclera_w * 0.56, sclera_w * 0.22, points=4, name=f"St{tag}"),
                        sh_fill(star_hex),
                    ],
                    p=(cx, eye_y),
                    s=star_s,
                    o=star_o,
                    name=f"StarEye{tag}",
                )
            )
    return groups


def brow_groups(
    brow_dx: float,
    brow_y: float,
    brow_w: float,
    brow_h: float,
    brow_hex: str,
    idle_tilt: float = 0.0,
    celebrate_lift: float = -6.0,
    asymmetric_smug: bool = False,
) -> list[dict[str, Any]]:
    """Expressive geometric pill brows with celebrate lift/smug raise and miss furrow."""
    out: list[dict[str, Any]] = []
    for tag, sign in (("L", -1.0), ("R", 1.0)):
        lift = celebrate_lift if (not asymmetric_smug or sign > 0) else 1.5
        out.append(
            sh_group(
                [sh_rect(brow_w, brow_h, brow_h * 0.5), sh_fill(brow_hex)],
                p=anim_prop(
                    [
                        (0, (sign * brow_dx, brow_y), "hold"),
                        (72, (sign * brow_dx, brow_y), EASE_DECEL),
                        (78, (sign * brow_dx, brow_y - 3), EASE_SINE),
                        (96, (sign * brow_dx, brow_y), EASE_FAST_OUT),
                        (106, (sign * brow_dx, brow_y + lift), EASE_SETTLE),
                        (123, (sign * brow_dx, brow_y), EASE_FAST_OUT),
                        (125, (sign * brow_dx, brow_y + 4), EASE_SETTLE),
                        (135, (sign * brow_dx, brow_y), None),
                    ]
                ),
                r=anim_prop(
                    [
                        (0, sign * idle_tilt, "hold"),
                        (96, sign * idle_tilt, EASE_FAST_OUT),
                        (106, -sign * 7.0 if lift < 0 else sign * 4.0, EASE_SETTLE),
                        (123, sign * idle_tilt, EASE_FAST_OUT),
                        (125, -sign * 14.0, EASE_SETTLE),
                        (135, sign * idle_tilt, None),
                    ]
                ),
                name=f"Brow{tag}",
            )
        )
    return out


def discrete_mouth_visemes(
    mouth_y: float,
    mouth_hex: str = "#381B1E",
    tongue_hex: str = "#FF7A7A",
    smile_w: float = 28.0,
    deadpan: bool = False,
) -> list[dict[str, Any]]:
    """Zero-ghosting discrete mouth visemes switched via "h": 1 hold keyframes."""
    # Idle mouth (0..72)
    idle_o = hold_visibility([(0, 72)], OP_CAST)
    # Speak visemes (72..96): A (72-78), O (78-84), A (84-90), smile (90-96)
    speak_a_o = hold_visibility([(72, 78), (84, 90)], OP_CAST)
    speak_o_o = hold_visibility([(78, 84)], OP_CAST)
    speak_s_o = hold_visibility([(90, 96)], OP_CAST)
    # Celebrate mouth (96..123)
    celeb_o = hold_visibility([(96, 123)], OP_CAST)
    # Miss mouth (123..135)
    miss_o = hold_visibility([(123, 135)], OP_CAST)

    if deadpan:
        idle_shape = sh_rect(smile_w * 0.72, 4.5, 2.2, 0, mouth_y)
        celeb_shape = sh_path(
            [(-smile_w * 0.40, mouth_y + 1), (smile_w * 0.36, mouth_y - 3), (smile_w * 0.32, mouth_y + 3), (-smile_w * 0.36, mouth_y + 4)],
            [(0, 0), (-4, 2), (0, 0), (4, 0)],
            [(4, 0), (0, 0), (-4, 2), (0, 0)],
            closed=True,
        )
    else:
        # Clean D-shaped Duolingo smile pill
        hw = smile_w * 0.5
        idle_shape = sh_path(
            [(-hw, mouth_y - 2), (hw, mouth_y - 2), (0, mouth_y + 8)],
            [(0, -2), (-4, 0), (hw * 0.65, 0)],
            [(4, 0), (0, -2), (-hw * 0.65, 0)],
            closed=True,
        )
        celeb_shape = sh_path(
            [(-hw * 1.18, mouth_y - 4), (hw * 1.18, mouth_y - 4), (0, mouth_y + 14)],
            [(0, -2), (-5, 0), (hw * 0.75, 0)],
            [(5, 0), (0, -2), (-hw * 0.75, 0)],
            closed=True,
        )

    visemes: list[dict[str, Any]] = [
        sh_group([idle_shape, sh_fill(mouth_hex)], o=idle_o, name="MIdle"),
        sh_group([sh_ellipse(smile_w * 0.66, 15, 0, mouth_y + 2), sh_fill(mouth_hex)], o=speak_a_o, name="MSpeakA"),
        sh_group([sh_ellipse(14, 15, 0, mouth_y + 2), sh_fill(mouth_hex)], o=speak_o_o, name="MSpeakO"),
        sh_group([idle_shape, sh_fill(mouth_hex)], o=speak_s_o, name="MSpeakS"),
        sh_group(
            (
                [sh_group([sh_ellipse(smile_w * 0.55, 7, 0, mouth_y + 9), sh_fill(tongue_hex)], name="Tongue"), celeb_shape, sh_fill(mouth_hex)]
                if not deadpan
                else [celeb_shape, sh_fill(mouth_hex)]
            ),
            o=celeb_o,
            name="MCeleb",
        ),
        sh_group([sh_ellipse(13, 10, 0, mouth_y + 3), sh_fill(mouth_hex)], o=miss_o, name="MMiss"),
    ]
    return visemes
