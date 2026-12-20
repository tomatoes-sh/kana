"""Five Duolingo-grade Mixed Human + Animal Personality Cast Rigs (320x320, 30fps, 135f, <= 29 KB).

1. cast_hachi_kitsune.json : Sunny Yuzu-Amber flagship Shiba/Kitsune mascot (Duo role)
2. cast_rei_clerk.json     : Stylized Human deadpan konbini clerk (Lily role, slow-clap celebrate)
3. cast_mina_commuter.json : Stylized Human hyper Tokyo commuter (Zari role, star-eye jump)
4. cast_kenji_chef.json    : Stylized Human dramatic ramen chef (Oscar/Eddy role, hachimaki + steam)
5. cast_poko_tanuki.json   : Full Animal scarf-wearing tea tanuki (Falstaff role, smug lean + tea toast)

All rigs strictly obey character-animation-workflow.md (<=12 vertices/path, >=6px joint overlaps,
flat Feather tint + +12% highlight + 18% inverse-scaling ground shadow, 0 black outlines,
0 y>1 handles, 0 linear easing, discrete "h": 1 viseme/state holds).
"""
from __future__ import annotations

from typing import Any

from lottie_core import (
    CAST_MARKERS_30FPS,
    EASE_DECEL,
    EASE_EXIT_ACCEL,
    EASE_FAST_OUT,
    EASE_SETTLE,
    EASE_SINE,
    anim_prop,
    hold_visibility,
    make_lottie,
    rounded_polygon_path,
    sh_ellipse,
    sh_fill,
    sh_group,
    sh_rect,
    sh_star,
    sh_stroke,
    shape_layer,
)
from rig_cast_common import (
    OP_CAST,
    brow_groups,
    build_cast_skeleton,
    discrete_mouth_visemes,
    standard_eyes_groups,
)


def _sh_rounded_poly(pts: list[tuple[float, float]], r: float, nm: str = "Poly") -> dict[str, Any]:
    return {"ty": "sh", "ks": {"a": 0, "k": rounded_polygon_path(pts, r)}, "nm": nm}


# =============================================================================
# 1. HACHI: Flagship Sunny Yuzu-Amber Shiba / Kitsune Mascot (Duo role)
# =============================================================================
def build_cast_hachi_kitsune() -> dict[str, Any]:
    root, torso, head, shadow = build_cast_skeleton(
        root_y=276.0,
        torso_y_offset=-62.0,
        head_y_offset=-74.0,
        jump_px=24.0,
        celebrate_torso_rot=-3.0,
        celebrate_head_rot=5.0,
        shadow_w=134.0,
    )

    # Continuous curved Shiba/Kitsune plume with smoothly tucked cream tip (+2f lag wag)
    tail = shape_layer(
        ind=18,
        name="tail",
        op=OP_CAST,
        parent=2,
        p=(50, 14),
        a=(-12, 10),
        r=anim_prop(
            [
                (0, -6, EASE_SINE),
                (38, 12, EASE_SINE),
                (72, -6, EASE_DECEL),
                (96, -2, EASE_FAST_OUT),
                (106, 22, EASE_SETTLE),
                (123, -6, EASE_SETTLE),
                (127, -20, EASE_SETTLE),
                (135, -6, None),
            ]
        ),
        shapes=[
            # Cream tip tucked cleanly inside upper tail curl (no floating detached dot)
            sh_group([sh_ellipse(24, 24, 20, -14), sh_fill("#FFF5D6")], name="TailTip"),
            sh_group(
                [_sh_rounded_poly([(-12, 14), (16, -26), (34, -8), (12, 22)], 14, "TailP"), sh_fill("#FFB800")],
                name="TailMain",
            ),
        ],
    )

    # Plump pear-pill Yuzu body + clearly visible Sky collar & gold bell below chin
    body = shape_layer(
        ind=12,
        name="body",
        op=OP_CAST,
        parent=2,
        p=(0, 8),
        shapes=[
            # Visible Sky collar + sculpted gold bell sitting cleanly beneath Hachi's cream chin
            sh_group([sh_ellipse(5, 5, 0, -2), sh_fill("#9E6400")], name="BellSlit"),
            sh_group([sh_ellipse(18, 18, 0, -4), sh_fill("#FFD24D")], name="BellFace"),
            sh_group([sh_rect(76, 13, 6.5, 0, -14), sh_fill("#1CB0F6")], name="Collar"),
            # Cream belly oval
            sh_group([sh_ellipse(70, 70, 0, 18), sh_fill("#FFF6DC")], name="Belly"),
            # Highlight left shoulder (+12%)
            sh_group([sh_ellipse(26, 46, -34, 0), sh_fill("#FFD24D")], name="BodyHi"),
            # Main plump Yuzu torso
            sh_group([sh_rect(116, 108, 52, 0, 6), sh_fill("#FFB800")], name="BodyBase"),
            sh_group([sh_rect(118, 110, 52, 0, 12), sh_fill("#E09600")], name="BodyShade"),
        ],
    )

    # Stubby rounded paws (overlapping shoulders by >=10px, +2f lag cheer wave)
    def paw(ind: int, nm: str, sign: float) -> dict[str, Any]:
        return shape_layer(
            ind=ind,
            name=nm,
            op=OP_CAST,
            parent=2,
            p=(sign * 52, -8),
            a=(-sign * 6, -8),
            r=anim_prop(
                [
                    (0, sign * 10, EASE_SINE),
                    (38, sign * 16, EASE_SINE),
                    (72, sign * 10, EASE_DECEL),
                    (96, sign * 10, EASE_FAST_OUT),
                    (108, -sign * 56, EASE_SETTLE),
                    (123, sign * 10, EASE_SETTLE),
                    (126, sign * 24, EASE_SETTLE),
                    (135, sign * 10, None),
                ]
            ),
            shapes=[
                sh_group([sh_ellipse(20, 16, sign * 6, 20), sh_fill("#FFF6DC")], name="PawTip"),
                sh_group([sh_rect(28, 42, 14, sign * 4, 8), sh_fill("#FFB800")], name="PawBase"),
            ],
        )

    paw_l = paw(10, "arm_L", -1.0)
    paw_r = paw(11, "arm_R", 1.0)

    # Expressive pointed Kitsune/Shiba ears (+2f lag droop on miss, perk on celebrate)
    def ear(ind: int, nm: str, sign: float) -> dict[str, Any]:
        pts = [(0, -42), (24, 14), (-22, 14)] if sign > 0 else [(0, -42), (22, 14), (-24, 14)]
        inner = [(0, -28), (13, 8), (-12, 8)]
        return shape_layer(
            ind=ind,
            name=nm,
            op=OP_CAST,
            parent=3,
            p=(sign * 42, -48),
            a=(0, 12),
            r=anim_prop(
                [
                    (0, sign * 16, EASE_SINE),
                    (38, sign * 20, EASE_SINE),
                    (72, sign * 16, EASE_DECEL),
                    (101, sign * 10, EASE_FAST_OUT),
                    (108, sign * 24, EASE_SETTLE),
                    (123, sign * 16, EASE_FAST_OUT),
                    (126, sign * 42, EASE_SETTLE),
                    (135, sign * 16, None),
                ]
            ),
            shapes=[
                sh_group([_sh_rounded_poly(inner, 6, "EIn"), sh_fill("#FF9E7D")], name="EarIn"),
                sh_group([_sh_rounded_poly(pts, 10, "EOut"), sh_fill("#FFB800")], name="EarOut"),
            ],
        )

    ear_l = ear(8, "ear_L", -1.0)
    ear_r = ear(9, "ear_R", 1.0)

    # Enlarged gleaming eyes matching the Sunny Yuzu launcher icon warmth
    eyes = standard_eyes_groups(
        eye_dx=26,
        eye_y=-5,
        sclera_w=27,
        sclera_h=29,
        iris_r=8.6,
        iris_hex="#1E1714",
        celebrate_star_eyes=True,
        star_hex="#1CB0F6",
    )
    mouths = discrete_mouth_visemes(mouth_y=21, mouth_hex="#3D1C17", tongue_hex="#FF7A7A", smile_w=26)
    maro_brows = brow_groups(brow_dx=24, brow_y=-28, brow_w=17, brow_h=9, brow_hex="#FFF5D6", idle_tilt=4.0, celebrate_lift=-5.0)
    sweat = sh_group(
        [sh_ellipse(10, 15, 52, -26), sh_fill("#58C8FF")],
        o=hold_visibility([(124, 134)], OP_CAST),
        name="MissSweat",
    )

    head_face = shape_layer(
        ind=5,
        name="head_face",
        op=OP_CAST,
        parent=3,
        p=(0, 0),
        shapes=[
            sweat,
            *maro_brows,
            *eyes,
            sh_group([sh_ellipse(14, 10, 0, 9), sh_fill("#261915")], name="Nose"),
            *mouths,
            sh_group([sh_ellipse(16, 10, -40, 12), sh_ellipse(16, 10, 40, 12), sh_fill("#FFB09E")], name="Blush"),
            sh_group(
                [sh_ellipse(56, 40, -24, 19), sh_ellipse(56, 40, 24, 19), sh_ellipse(64, 40, 0, 20), sh_fill("#FFF6DC")],
                name="Urajiro",
            ),
            sh_group([sh_ellipse(68, 20, -6, -42), sh_fill("#FFD24D")], name="CrownHi"),
            sh_group([sh_ellipse(134, 110, 0, -3), sh_fill("#FFB800")], name="HeadBase"),
            sh_group([sh_ellipse(134, 108, 0, 3), sh_fill("#E09600")], name="HeadShade"),
        ],
    )

    layers = [head_face, ear_l, ear_r, paw_l, paw_r, body, tail, shadow, head, torso, root]
    return make_lottie("cast_hachi_kitsune", layers, op=OP_CAST, fr=30, w=320, h=320, markers=CAST_MARKERS_30FPS)


# =============================================================================
# 2. REI: Stylized Human Deadpan Konbini Night Clerk (Lily role)
# =============================================================================
def build_cast_rei_clerk() -> dict[str, Any]:
    root, torso, head, shadow = build_cast_skeleton(
        root_y=278.0,
        torso_y_offset=-60.0,
        head_y_offset=-80.0,
        jump_px=6.0,
        celebrate_torso_rot=2.0,
        celebrate_head_rot=-4.0,
        shadow_w=138.0,
    )

    # Sculpted waist-up human hoodie bust (tapered shoulders + narrower neck, zero bowling-pin pill)
    hoodie = shape_layer(
        ind=12,
        name="torso_hoodie",
        op=OP_CAST,
        parent=2,
        p=(0, 12),
        shapes=[
            # Crisp drawstrings + hood cowl opening
            sh_group([sh_rect(4.5, 32, 2.2, -13, -6), sh_fill("#E5DFFA")], name="StrL"),
            sh_group([sh_rect(4.5, 32, 2.2, 13, -6), sh_fill("#E5DFFA")], name="StrR"),
            sh_group([sh_rect(76, 22, 11, 0, -30), sh_fill("#8373C2")], name="HoodCollar"),
            # Tapered human neck
            sh_group([sh_rect(24, 34, 10, 0, -46), sh_fill("#E6B89E")], name="Neck"),
            # Sculpted shoulder trapezoid silhouette
            sh_group(
                [_sh_rounded_poly([(-58, -22), (58, -22), (72, 54), (-72, 54)], 24, "HdHi"), sh_fill("#7A6BB8")],
                name="HoodHi",
            ),
            sh_group(
                [_sh_rounded_poly([(-58, -18), (58, -18), (74, 54), (-74, 54)], 24, "HdMain"), sh_fill("#6B5CA8")],
                name="HoodBase",
            ),
            sh_group(
                [_sh_rounded_poly([(-56, -14), (56, -14), (74, 58), (-74, 58)], 24, "HdSh"), sh_fill("#504287")],
                name="HoodShade",
            ),
        ],
    )

    # Distinct darker violet sleeves + lavender cuff bands so slow-clap arms read 100% connected!
    def rei_arm(ind: int, nm: str, sign: float) -> dict[str, Any]:
        return shape_layer(
            ind=ind,
            name=nm,
            op=OP_CAST,
            parent=2,
            p=anim_prop(
                [
                    (0, (sign * 62, 6), "hold"),
                    (96, (sign * 62, 6), EASE_DECEL),
                    (101, (sign * 34, 0), EASE_FAST_OUT),
                    (106, (sign * 20, -2), EASE_SETTLE),
                    (111, (sign * 34, 0), EASE_FAST_OUT),
                    (116, (sign * 20, -2), EASE_SETTLE),
                    (123, (sign * 62, 6), None),
                ]
            ),
            r=anim_prop(
                [
                    (0, sign * 14, "hold"),
                    (96, sign * 14, EASE_DECEL),
                    (106, -sign * 40, EASE_SETTLE),
                    (116, -sign * 40, EASE_SETTLE),
                    (123, sign * 14, None),
                ]
            ),
            shapes=[
                sh_group([sh_ellipse(22, 22, 0, 24), sh_fill("#FBD7C2")], name="Hand"),
                sh_group([sh_rect(28, 8, 4, 0, 12), sh_fill("#9C8EDB")], name="Cuff"),
                sh_group([sh_rect(28, 48, 14, 0, -6), sh_fill("#4D3E85")], name="Sleeve"),
            ],
        )

    arm_l = rei_arm(9, "arm_L", -1.0)
    arm_r = rei_arm(10, "arm_R", 1.0)

    # Flared asymmetrical bob hair back (luminous plum-violet rim for OLED Dark separation)
    hair_back = shape_layer(
        ind=14,
        name="hair_back",
        op=OP_CAST,
        parent=3,
        p=(0, 6),
        shapes=[
            sh_group(
                [_sh_rounded_poly([(-58, -56), (58, -56), (72, 40), (46, 54), (-46, 54), (-70, 38)], 22, "HbM"), sh_fill("#3A2E63")],
                name="HairBackMain",
            ),
            sh_group(
                [_sh_rounded_poly([(-62, -59), (62, -59), (76, 42), (48, 56), (-48, 56), (-74, 40)], 24, "HbR"), sh_fill("#5B4A99")],
                name="HairBackRim",
            ),
        ],
    )

    eyes = standard_eyes_groups(
        eye_dx=21,
        eye_y=4,
        sclera_w=24,
        sclera_h=22,
        iris_r=6.8,
        iris_hex="#1D172B",
        lid_hex="#EBBBA2",
        lid_cover=0.45,
        celebrate_star_eyes=False,
        miss_side_eye_x=5.0,
    )
    # Raised clearly above half-lids so Miss furrow never collides with eyes
    brows = brow_groups(brow_dx=21, brow_y=-17, brow_w=21, brow_h=5.0, brow_hex="#2D2250", idle_tilt=0.0, celebrate_lift=-4.0)
    mouths = discrete_mouth_visemes(mouth_y=33, mouth_hex="#5A333E", smile_w=24, deadpan=True)

    head_face = shape_layer(
        ind=5,
        name="head_face",
        op=OP_CAST,
        parent=3,
        p=(0, 0),
        shapes=[
            # Asymmetric Lily-style swept plum bangs + glossy sheen
            sh_group([sh_ellipse(52, 11, -12, -46), sh_fill("#6352A6")], name="BangSheen"),
            sh_group(
                [_sh_rounded_poly([(-56, -12), (-48, -58), (48, -58), (56, -24), (16, -24)], 15, "BangP"), sh_fill("#362A5E")],
                name="Bangs",
            ),
            # Soft jaw-framing bob locks
            sh_group([_sh_rounded_poly([(-58, -16), (-42, -16), (-46, 48), (-62, 34)], 10, "SdL"), sh_fill("#362A5E")], name="SideL"),
            sh_group([_sh_rounded_poly([(42, -16), (58, -16), (62, 34), (46, 48)], 10, "SdR"), sh_fill("#362A5E")], name="SideR"),
            *brows,
            *eyes,
            sh_group([sh_ellipse(8, 10, 0, 17), sh_fill("#E6B499")], name="Nose"),
            *mouths,
            sh_group([sh_ellipse(14, 8, -31, 21), sh_fill("#F2A2A8", 60)], name="BlushL"),
            sh_group([sh_ellipse(14, 8, 31, 21), sh_fill("#F2A2A8", 60)], name="BlushR"),
            # Tapered human jaw + ears
            sh_group([sh_rect(98, 108, 44, 0, 4), sh_fill("#FBD7C2")], name="FaceBase"),
            sh_group([sh_ellipse(16, 20, -49, 10), sh_fill("#EBBBA2")], name="EarL"),
            sh_group([sh_ellipse(16, 20, 49, 10), sh_fill("#EBBBA2")], name="EarR"),
        ],
    )

    layers = [head_face, arm_l, arm_r, hoodie, hair_back, shadow, head, torso, root]
    return make_lottie("cast_rei_clerk", layers, op=OP_CAST, fr=30, w=320, h=320, markers=CAST_MARKERS_30FPS)


# =============================================================================
# 3. MINA: Stylized Human Hyper Tokyo Commuter (Zari role)
# =============================================================================
def build_cast_mina_commuter() -> dict[str, Any]:
    root, torso, head, shadow = build_cast_skeleton(
        root_y=278.0,
        torso_y_offset=-60.0,
        head_y_offset=-78.0,
        jump_px=26.0,
        celebrate_torso_rot=-3.5,
        celebrate_head_rot=6.0,
        shadow_w=132.0,
    )

    # Tailored Sky varsity jacket with crisp V-neck white tee + Yuzu trim collar
    jacket = shape_layer(
        ind=12,
        name="torso_jacket",
        op=OP_CAST,
        parent=2,
        p=(0, 12),
        shapes=[
            # Crisp V-neck white tee + Yuzu varsity collar edge
            sh_group([_sh_rounded_poly([(-24, -26), (24, -26), (0, 22)], 5, "TeeV"), sh_fill("#FFFFFF")], name="TeeCenter"),
            sh_group([_sh_rounded_poly([(-30, -28), (30, -28), (0, 28)], 6, "TrimV"), sh_fill("#FFB800")], name="CollarTrim"),
            # Tapered neck
            sh_group([sh_rect(24, 30, 10, 0, -44), sh_fill("#E0AC87")], name="Neck"),
            # Varsity shoulder bust
            sh_group(
                [_sh_rounded_poly([(-54, -24), (54, -24), (66, 52), (-66, 52)], 22, "JkHi"), sh_fill("#45C0FA")],
                name="JackHi",
            ),
            sh_group(
                [_sh_rounded_poly([(-54, -20), (54, -20), (66, 52), (-66, 52)], 22, "JkBase"), sh_fill("#1CB0F6")],
                name="JackBase",
            ),
            sh_group(
                [_sh_rounded_poly([(-52, -16), (52, -16), (66, 56), (-66, 56)], 22, "JkSh"), sh_fill("#1185C2")],
                name="JackShade",
            ),
        ],
    )

    # Distinct darker varsity sleeves + natural downward slump on Miss (zero Playmobil T-pose!)
    def mina_arm(ind: int, nm: str, sign: float) -> dict[str, Any]:
        return shape_layer(
            ind=ind,
            name=nm,
            op=OP_CAST,
            parent=2,
            p=(sign * 56, -4),
            a=(-sign * 6, -12),
            r=anim_prop(
                [
                    (0, sign * 16, EASE_SINE),
                    (38, sign * 22, EASE_SINE),
                    (72, sign * 16, EASE_DECEL),
                    (80, -sign * 18, EASE_SINE),
                    (96, sign * 16, EASE_FAST_OUT),
                    (101, sign * 22, EASE_FAST_OUT),
                    (108, -sign * 134, EASE_SETTLE),
                    (116, -sign * 114, EASE_SETTLE),
                    (123, sign * 16, EASE_FAST_OUT),
                    (126, sign * 28, EASE_SETTLE),
                    (135, sign * 16, None),
                ]
            ),
            shapes=[
                sh_group([sh_ellipse(23, 23, sign * 2, 30), sh_fill("#F6C7A3")], name="Fist"),
                sh_group([sh_rect(26, 9, 4.5, sign * 2, 16), sh_fill("#FFFFFF")], name="Cuff"),
                sh_group([sh_rect(28, 46, 14, sign * 2, 0), sh_fill("#1392D4")], name="Sleeve"),
            ],
        )

    arm_l = mina_arm(9, "arm_L", -1.0)
    arm_r = mina_arm(10, "arm_R", 1.0)

    # Soft rounded chestnut bob back hair
    hair_back = shape_layer(
        ind=14,
        name="hair_back",
        op=OP_CAST,
        parent=3,
        p=(0, 6),
        shapes=[
            sh_group([sh_ellipse(140, 128, 0, -2), sh_fill("#6B3B2A")], name="BobBack"),
            sh_group([sh_ellipse(146, 132, 0, -4), sh_fill("#8A503B")], name="BobRim"),
        ],
    )

    # High-contrast deep cobalt-sky star eyes (>= 5.0:1 on #F6C7A3 peach skin!)
    eyes = standard_eyes_groups(
        eye_dx=22,
        eye_y=0,
        sclera_w=26,
        sclera_h=28,
        iris_r=8.2,
        iris_hex="#261812",
        celebrate_star_eyes=True,
        star_hex="#0A54A6",
    )
    brows = brow_groups(brow_dx=22, brow_y=-22, brow_w=20, brow_h=5.5, brow_hex="#5A3021", idle_tilt=-3.0, celebrate_lift=-7.0)
    mouths = discrete_mouth_visemes(mouth_y=30, mouth_hex="#4A1D22", tongue_hex="#FF8080", smile_w=28)

    head_face = shape_layer(
        ind=5,
        name="head_face",
        op=OP_CAST,
        parent=3,
        p=(0, 0),
        shapes=[
            # Iconic Yuzu 4-point star hairclip
            sh_group([sh_star(14, 6, points=4, cx=34, cy=-34, rot=14), sh_fill("#FFB800")], name="StarClip"),
            # Smooth swept chestnut bangs + rounded cheek-framing side-locks
            sh_group([sh_ellipse(50, 11, -10, -46), sh_fill("#9C5D46")], name="HairSheen"),
            sh_group([sh_ellipse(84, 34, -18, -42), sh_fill("#6B3B2A")], r=-10, name="BangL"),
            sh_group([sh_ellipse(64, 28, 28, -42), sh_fill("#6B3B2A")], r=14, name="BangR"),
            sh_group([sh_ellipse(22, 54, -54, 4), sh_fill("#6B3B2A")], name="LockL"),
            sh_group([sh_ellipse(22, 54, 54, 4), sh_fill("#6B3B2A")], name="LockR"),
            *brows,
            *eyes,
            sh_group([sh_ellipse(8, 10, 0, 14), sh_fill("#E0A67F")], name="Nose"),
            *mouths,
            sh_group([sh_ellipse(16, 10, -34, 18), sh_fill("#FF9494", 72)], name="BlushL"),
            sh_group([sh_ellipse(16, 10, 34, 18), sh_fill("#FF9494", 72)], name="BlushR"),
            sh_group([sh_ellipse(108, 108, 0, 4), sh_fill("#F6C7A3")], name="FaceBase"),
            sh_group([sh_ellipse(18, 22, -53, 8), sh_fill("#E3AE88")], name="EarL"),
            sh_group([sh_ellipse(18, 22, 53, 8), sh_fill("#E3AE88")], name="EarR"),
        ],
    )

    layers = [head_face, arm_l, arm_r, jacket, hair_back, shadow, head, torso, root]
    return make_lottie("cast_mina_commuter", layers, op=OP_CAST, fr=30, w=320, h=320, markers=CAST_MARKERS_30FPS)


# =============================================================================
# 4. KENJI: Stylized Human Dramatic Ramen Chef (Oscar / Eddy role)
# =============================================================================
def build_cast_kenji_chef() -> dict[str, Any]:
    root, torso, head, shadow = build_cast_skeleton(
        root_y=278.0,
        torso_y_offset=-62.0,
        head_y_offset=-80.0,
        jump_px=14.0,
        celebrate_torso_rot=-5.0,
        celebrate_head_rot=-6.0,
        shadow_w=146.0,
    )

    # Broad navy samue chef coat with authentic overlapping crossed white kimono wrap
    samue = shape_layer(
        ind=12,
        name="torso_samue",
        op=OP_CAST,
        parent=2,
        p=(0, 12),
        shapes=[
            # Overlapping diagonal samue collar wrap anchored cleanly to the neck base
            sh_group(
                [_sh_rounded_poly([(-32, -32), (-14, -32), (18, 26), (4, 32)], 5, "WrapL"), sh_fill("#F7F5F0")],
                name="LapelL",
            ),
            sh_group(
                [_sh_rounded_poly([(14, -32), (32, -32), (-4, 24), (-16, 18)], 5, "WrapR"), sh_fill("#E2DDD2")],
                name="LapelR",
            ),
            # Under-tee dark navy V shadow
            sh_group([_sh_rounded_poly([(-16, -32), (16, -32), (0, 6)], 4, "NeckV"), sh_fill("#162542")], name="UnderV"),
            # Sturdy neck
            sh_group([sh_rect(34, 32, 12, 0, -46), sh_fill("#CC8B60")], name="Neck"),
            # Broad sculpted chef shoulders
            sh_group(
                [_sh_rounded_poly([(-64, -24), (64, -24), (76, 54), (-76, 54)], 24, "CtHi"), sh_fill("#324F82")],
                name="CoatHi",
            ),
            sh_group(
                [_sh_rounded_poly([(-64, -20), (64, -20), (76, 54), (-76, 54)], 24, "CtBase"), sh_fill("#26406E")],
                name="CoatBase",
            ),
            sh_group(
                [_sh_rounded_poly([(-62, -16), (62, -16), (76, 58), (-76, 58)], 24, "CtSh"), sh_fill("#182B4D")],
                name="CoatShade",
            ),
        ],
    )

    def kenji_arm(ind: int, nm: str, sign: float) -> dict[str, Any]:
        return shape_layer(
            ind=ind,
            name=nm,
            op=OP_CAST,
            parent=2,
            p=(sign * 64, -2),
            a=(-sign * 8, -10),
            r=anim_prop(
                [
                    (0, sign * 14, EASE_SINE),
                    (38, sign * 18, EASE_SINE),
                    (72, sign * 14, EASE_DECEL),
                    (82, -sign * 16, EASE_SINE),
                    (96, sign * 14, EASE_FAST_OUT),
                    (106, -sign * 52, EASE_SETTLE),
                    (118, -sign * 34, EASE_SETTLE),
                    (123, sign * 14, EASE_FAST_OUT),
                    (126, sign * 28, EASE_SETTLE),
                    (135, sign * 14, None),
                ]
            ),
            shapes=[
                sh_group([sh_ellipse(26, 24, sign * 4, 28), sh_fill("#E5A97C")], name="Fist"),
                sh_group([sh_rect(34, 46, 15, sign * 2, 0), sh_fill("#1F355C")], name="Sleeve"),
            ],
        )

    arm_l = kenji_arm(9, "arm_L", -1.0)
    arm_r = kenji_arm(10, "arm_R", 1.0)

    steam = shape_layer(
        ind=4,
        name="chef_steam",
        op=OP_CAST,
        parent=3,
        p=anim_prop([(98, (64, -46), EASE_FAST_OUT), (118, (72, -74), None)]),
        o=anim_prop([(0, 0, "hold"), (98, 0, EASE_FAST_OUT), (104, 100, "hold"), (114, 100, EASE_EXIT_ACCEL), (122, 0, None)]),
        shapes=[
            sh_group([sh_star(14, 6, points=4, cx=0, cy=0), sh_fill("#FFB800")], name="ChefSpark"),
        ],
    )

    eyes = standard_eyes_groups(
        eye_dx=23,
        eye_y=0,
        sclera_w=22,
        sclera_h=22,
        iris_r=7.0,
        iris_hex="#1B191C",
    )
    brows = brow_groups(brow_dx=23, brow_y=-16, brow_w=26, brow_h=8.0, brow_hex="#231F20", idle_tilt=2.0, celebrate_lift=-7.0)
    # Clean peach upper-lip gap between Mustache (y=20) and open Celebrate mouth (top y=33)
    mouths = discrete_mouth_visemes(mouth_y=37, mouth_hex="#3E1D1B", tongue_hex="#FF7A7A", smile_w=26)

    head_face = shape_layer(
        ind=5,
        name="head_face",
        op=OP_CAST,
        parent=3,
        p=(0, 0),
        shapes=[
            # Iconic twisted white hachimaki headband + red knot accent
            sh_group([sh_ellipse(16, 16, 52, -34), sh_fill("#D92626")], name="HachiKnot"),
            sh_group([sh_rect(116, 6, 3, 0, -27), sh_fill("#E2DFD7")], name="HachiShade"),
            sh_group([sh_rect(120, 20, 10, 0, -34), sh_fill("#FFFFFF")], name="Hachimaki"),
            # Tidy charcoal chef hair tuft above headband
            sh_group([sh_ellipse(54, 14, -12, -58), sh_fill("#44414B")], name="HairHi"),
            sh_group([sh_ellipse(104, 42, 0, -50), sh_fill("#262429")], name="ChefHair"),
            *brows,
            *eyes,
            sh_group([sh_ellipse(11, 12, 0, 11), sh_fill("#CC8B60")], name="Nose"),
            sh_group([sh_rect(36, 7.5, 3.8, 0, 21), sh_fill("#262429")], name="Mustache"),
            *mouths,
            sh_group([sh_rect(108, 116, 38, 0, 4), sh_fill("#E5A97C")], name="FaceBase"),
            sh_group([sh_rect(108, 114, 38, 0, 9), sh_fill("#CC8B60")], name="FaceShade"),
            sh_group([sh_ellipse(18, 24, -56, 8), sh_fill("#D4956A")], name="EarL"),
            sh_group([sh_ellipse(18, 24, 56, 8), sh_fill("#D4956A")], name="EarR"),
        ],
    )

    layers = [steam, head_face, arm_l, arm_r, samue, shadow, head, torso, root]
    return make_lottie("cast_kenji_chef", layers, op=OP_CAST, fr=30, w=320, h=320, markers=CAST_MARKERS_30FPS)


# =============================================================================
# 5. POKO: Full Animal Regular Scarf-Wearing Tea Tanuki (Falstaff role)
# =============================================================================
def build_cast_poko_tanuki() -> dict[str, Any]:
    root, torso, head, shadow = build_cast_skeleton(
        root_y=276.0,
        torso_y_offset=-62.0,
        head_y_offset=-70.0,
        jump_px=10.0,
        celebrate_torso_rot=-6.0,
        celebrate_head_rot=-9.0,
        shadow_w=150.0,
    )

    body = shape_layer(
        ind=12,
        name="body_tanuki",
        op=OP_CAST,
        parent=2,
        p=(0, 8),
        shapes=[
            # Knit striped scarf + dangling tail (stripes drawn on top!)
            sh_group([sh_rect(22, 10, 3, -32, 4), sh_fill("#FFB800")], r=8, name="ScarfStripe"),
            sh_group([sh_rect(22, 46, 8, -32, -8), sh_fill("#FF9600")], r=8, name="ScarfTail"),
            sh_group([sh_rect(20, 24, 6, 18, -32), sh_fill("#FFB800")], name="ScarfBand"),
            sh_group([sh_rect(108, 24, 12, 0, -32), sh_fill("#FF9600")], name="ScarfWrap"),
            sh_group([sh_ellipse(84, 78, 0, 14), sh_fill("#FAF0DD")], name="Belly"),
            sh_group([sh_ellipse(30, 52, -44, -2), sh_fill("#875F47")], name="BodyHi"),
            sh_group([sh_ellipse(144, 118, 0, 4), sh_fill("#6E4A35")], name="BodyBase"),
            sh_group([sh_ellipse(144, 118, 0, 10), sh_fill("#523424")], name="BodyShade"),
        ],
    )

    paw_l = shape_layer(
        ind=10,
        name="arm_L",
        op=OP_CAST,
        parent=2,
        p=(-64, -2),
        a=(6, -6),
        r=anim_prop([(0, 14, EASE_SINE), (38, 18, EASE_SINE), (72, 14, EASE_SETTLE), (108, 6, EASE_SETTLE), (135, 14, None)]),
        shapes=[sh_group([sh_rect(30, 48, 15, 0, 8), sh_fill("#5A3B29")], name="PawL")],
    )

    # Tea arm placed IN FRONT of head_face + angled slightly outward so matcha cup & steam shine unobstructed!
    tea_arm = shape_layer(
        ind=9,
        name="arm_R_tea",
        op=OP_CAST,
        parent=2,
        p=anim_prop(
            [
                (0, (66, 0), EASE_SINE),
                (38, (66, 3), EASE_SINE),
                (72, (66, 0), EASE_DECEL),
                (96, (66, 0), EASE_FAST_OUT),
                (108, (72, -18), EASE_SETTLE),
                (118, (70, -10), EASE_SETTLE),
                (123, (66, 0), None),
            ]
        ),
        r=anim_prop(
            [
                (0, -10, EASE_SINE),
                (96, -10, EASE_FAST_OUT),
                (108, -22, EASE_SETTLE),
                (123, -10, None),
            ]
        ),
        shapes=[
            sh_group([sh_ellipse(13, 13, 6, -34), sh_fill("#FFF8E8", 80)], name="TeaSteam"),
            sh_group([sh_rect(26, 6, 3, 4, -22), sh_fill("#FAF0DD")], name="CupRim"),
            sh_group([sh_rect(26, 28, 7, 4, -11), sh_fill("#2D8A5E")], name="TeaCup"),
            sh_group([sh_rect(30, 42, 15, -2, 12), sh_fill("#5A3B29")], name="PawR"),
        ],
    )

    ears = shape_layer(
        ind=8,
        name="ears",
        op=OP_CAST,
        parent=3,
        p=(0, -44),
        shapes=[
            sh_group([sh_ellipse(18, 18, -46, 0), sh_fill("#FAF0DD")], name="EarInL"),
            sh_group([sh_ellipse(32, 32, -46, 0), sh_fill("#5A3B29")], name="EarOutL"),
            sh_group([sh_ellipse(18, 18, 46, 0), sh_fill("#FAF0DD")], name="EarInR"),
            sh_group([sh_ellipse(32, 32, 46, 0), sh_fill("#5A3B29")], name="EarOutR"),
        ],
    )

    eyes = standard_eyes_groups(
        eye_dx=24,
        eye_y=-1,
        sclera_w=22,
        sclera_h=22,
        iris_r=6.8,
        iris_hex="#1B130F",
    )
    # Raised cleanly above spectacles top rim (-18) so smug celebrate & furrowed miss read unmistakably
    brows = brow_groups(
        brow_dx=24,
        brow_y=-27,
        brow_w=23,
        brow_h=6.0,
        brow_hex="#3A2318",
        idle_tilt=1.0,
        celebrate_lift=-8.0,
        asymmetric_smug=True,
    )
    mouths = discrete_mouth_visemes(mouth_y=27, mouth_hex="#381E17", smile_w=24, deadpan=True)

    head_face = shape_layer(
        ind=5,
        name="head_face",
        op=OP_CAST,
        parent=3,
        p=(0, 0),
        shapes=[
            sh_group([sh_ellipse(34, 34, -24, -1), sh_stroke("#FFD166", 4.0)], name="SpecL"),
            sh_group([sh_ellipse(34, 34, 24, -1), sh_stroke("#FFD166", 4.0)], name="SpecR"),
            sh_group([sh_rect(14, 4, 2, 0, -1), sh_fill("#FFD166")], name="SpecBridge"),
            *brows,
            *eyes,
            sh_group([sh_ellipse(40, 34, -26, -1), sh_fill("#42291C")], name="MaskL"),
            sh_group([sh_ellipse(40, 34, 26, -1), sh_fill("#42291C")], name="MaskR"),
            sh_group([sh_ellipse(14, 10, 0, 13), sh_fill("#261710")], name="Nose"),
            *mouths,
            sh_group([sh_ellipse(64, 44, 0, 23), sh_fill("#FAF0DD")], name="Snout"),
            sh_group([sh_ellipse(64, 20, -6, -38), sh_fill("#875F47")], name="CrownHi"),
            sh_group([sh_ellipse(134, 108, 0, -2), sh_fill("#6E4A35")], name="HeadBase"),
            sh_group([sh_ellipse(134, 106, 0, 5), sh_fill("#523424")], name="HeadShade"),
        ],
    )

    # tea_arm ON TOP of head_face so Celebrate toast cup & steam never clip behind Poko's cheek!
    layers = [tea_arm, head_face, ears, paw_l, body, shadow, head, torso, root]
    return make_lottie("cast_poko_tanuki", layers, op=OP_CAST, fr=30, w=320, h=320, markers=CAST_MARKERS_30FPS)
