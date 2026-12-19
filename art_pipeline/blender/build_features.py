"""Cat 6: 6 Tactile 3D Feature Icons (256x256 RGBA in res/drawable-nodpi/).

1. ic3d_feat_kanji_block.png      - Carved hinoki woodblock tile with red lacquer '字' seal
2. ic3d_feat_grammar_bridge.png   - Vermilion arched Japanese taiko bridge miniature
3. ic3d_feat_speed_bell.png       - Cream & brushed-brass mechanical pocket stopwatch bell
4. ic3d_feat_deck_box.png         - Dovetailed paulownia wooden flashcard box with stacked cream cards
5. ic3d_feat_lookalike_mirror.png - Twin brass hand-mirror reflecting contrasting coral & indigo tiles
6. ic3d_feat_audio_bell.png       - Ceramic golden-cream suzu shrine bell with braided vermilion cord
"""

from __future__ import annotations

import math
from pathlib import Path

from studio_common import (
    DRAWABLE_NODPI,
    FONT_KAKU_BOLD,
    FONT_MARU_BLACK,
    add_3d_glyph,
    add_beveled_cylinder,
    add_capsule,
    add_extruded_poly,
    add_lathe,
    add_rounded_box,
    add_sphere,
    add_torus,
    add_tube_curve,
    frame_and_render,
    mat,
    reset_scene,
)


def build_feat_kanji_block(samples: int = 80) -> dict:
    """Carved warm hinoki woodblock tile with recessed frame & glossy red lacquer '字' hanko seal."""
    reset_scene(256, 256, samples=samples, exposure=0.10)

    hinoki = mat("wood_hinoki")
    walnut = mat("wood_walnut")
    vermilion = mat("lacquer_vermilion")
    cream = mat("porcelain_warm")
    gold = mat("metal_brass")

    # Chunky softly beveled hinoki woodblock standing at appetizing 3/4 tilt
    add_rounded_box("Woodblock_Base", (1.65, 0.44, 1.65), bevel=0.11, material=hinoki, loc=(0, 0.04, 0), segments=5)
    # Recessed walnut border rim inset on front face
    add_rounded_box("Woodblock_Border", (1.36, 0.08, 1.36), bevel=0.05, material=walnut, loc=(0, -0.175, 0), segments=3)
    # Raised inner hinoki plaque bed
    add_rounded_box("Woodblock_Bed", (1.24, 0.08, 1.24), bevel=0.045, material=hinoki, loc=(0, -0.195, 0), segments=3)

    # Glossy vermilion carved lacquer hanko seal square mounted proudly on front
    add_rounded_box("Seal_Base", (1.02, 0.11, 1.02), bevel=0.055, material=vermilion, loc=(0, -0.255, 0), segments=4)
    # Thin raised cream/porcelain frame ring inside the vermilion seal
    add_rounded_box("Seal_FrameOuter", (0.88, 0.05, 0.88), bevel=0.03, material=cream, loc=(0, -0.305, 0), segments=3)
    add_rounded_box("Seal_FrameInner", (0.78, 0.06, 0.78), bevel=0.025, material=vermilion, loc=(0, -0.315, 0), segments=3)

    # Crisp 3D embossed '字' glyph in warm glazed porcelain standing out sharply from vermilion lacquer
    add_3d_glyph(
        "Seal_Glyph_Ji",
        "字",
        material=cream,
        size=0.68,
        extrude=0.042,
        bevel=0.012,
        font_path=FONT_KAKU_BOLD,
        loc=(0.0, -0.365, -0.01),
        rot_deg=(90, 0, 0),
    )

    # Delicate brass corner pins on woodblock for tactile stationery polish
    for sx in (-0.67, 0.67):
        for sz in (-0.67, 0.67):
            add_sphere(f"Pin_{sx}_{sz}", 0.048, gold, loc=(sx, -0.195, sz), scale=(1.0, 0.55, 1.0))

    return frame_and_render(
        DRAWABLE_NODPI / "ic3d_feat_kanji_block.png",
        azimuth_deg=-22.0,
        elevation_deg=18.0,
        fill_ratio=0.86,
        lens_mm=85.0,
    )


def build_feat_grammar_bridge(samples: int = 80) -> dict:
    """Vermilion arched Japanese taiko-bashi (drum bridge) miniature over indigo water base."""
    reset_scene(256, 256, samples=samples, exposure=0.10)

    vermilion = mat("lacquer_vermilion")
    hinoki = mat("wood_hinoki")
    brass = mat("metal_gold")
    granite = mat("stone_granite")
    water = mat("porcelain_indigo")
    foam = mat("porcelain_white")

    # Sculpted compact water pebble diorama base
    add_beveled_cylinder("Water_Base", 1.18, 0.16, 0.06, water, loc=(0, 0, -0.56), verts=56)
    # Gentle white wave curl accent rings on water
    add_torus("Water_Ripple1", 0.56, 0.028, foam, loc=(-0.22, -0.32, -0.48), scale=(1.2, 0.55, 0.6))
    add_torus("Water_Ripple2", 0.44, 0.025, foam, loc=(0.28, -0.26, -0.48), scale=(1.1, 0.50, 0.6))

    # Twin stone abutments on left and right banks
    for side in (-1, 1):
        add_rounded_box(f"Bank_{side}", (0.42, 0.88, 0.28), 0.06, granite, loc=(side * 0.96, 0, -0.40))

    # Arched taiko bridge curve helper: z(t) parabolic arch
    def arch_z(x: float) -> float:
        return 0.48 * (1.0 - (x / 1.02) ** 2) - 0.24

    def arch_slope_deg(x: float) -> float:
        dz_dx = -0.96 * x / (1.02 ** 2)
        return math.degrees(math.atan(dz_dx))

    # 13 warm hinoki wooden deck planks stepping gracefully along the arch
    num_planks = 13
    for i in range(num_planks):
        t = -0.92 + (1.84 * i / (num_planks - 1))
        z = arch_z(t)
        ang = arch_slope_deg(t)
        add_rounded_box(
            f"DeckPlank_{i}",
            (0.145, 0.78, 0.075),
            0.022,
            hinoki,
            loc=(t, 0, z),
            rot_deg=(0, -ang, 0),
        )

    # Twin arched vermilion structural girder beams under front & back edge of deck
    beam_xs = [-1.02 + 2.04 * i / 8 for i in range(9)]
    for side_y in (-0.39, 0.39):
        pts_beam = [(x, side_y, arch_z(x) - 0.04) for x in beam_xs]
        add_tube_curve(f"ArchBeam_{side_y}", pts_beam, radius=0.062, material=vermilion)

        # Curved top handrail & mid rail (vermilion lacquer)
        pts_top = [(x, side_y, arch_z(x) + 0.36) for x in beam_xs]
        pts_mid = [(x, side_y, arch_z(x) + 0.18) for x in beam_xs]
        add_tube_curve(f"HandrailTop_{side_y}", pts_top, radius=0.045, material=vermilion)
        add_tube_curve(f"HandrailMid_{side_y}", pts_mid, radius=0.028, material=vermilion)

        # 5 vertical balustrade posts with iconic brushed-brass giboshi onion finials!
        for k, px in enumerate((-0.94, -0.47, 0.0, 0.47, 0.94)):
            pz = arch_z(px)
            add_beveled_cylinder(
                f"Post_{side_y}_{k}",
                0.042,
                0.44,
                0.012,
                vermilion,
                loc=(px, side_y, pz + 0.19),
                verts=20,
            )
            # Brass giboshi onion finial cap
            add_beveled_cylinder(
                f"GiboshiCollar_{side_y}_{k}",
                0.056,
                0.045,
                0.012,
                brass,
                loc=(px, side_y, pz + 0.41),
                verts=20,
            )
            add_sphere(
                f"GiboshiOrb_{side_y}_{k}",
                0.068,
                brass,
                loc=(px, side_y, pz + 0.48),
                scale=(0.95, 0.95, 1.25),
            )

    return frame_and_render(
        DRAWABLE_NODPI / "ic3d_feat_grammar_bridge.png",
        azimuth_deg=-24.0,
        elevation_deg=22.0,
        fill_ratio=0.88,
        lens_mm=85.0,
    )


def build_feat_speed_bell(samples: int = 80) -> dict:
    """Cream porcelain & brushed-brass mechanical pocket stopwatch bell."""
    reset_scene(256, 256, samples=samples, exposure=0.10)

    cream = mat("porcelain_warm")
    white = mat("porcelain_white")
    brass = mat("metal_brass")
    gold = mat("metal_gold")
    vermilion = mat("lacquer_vermilion")
    indigo = mat("porcelain_indigo")
    ink = mat("lacquer_ink")

    # Plump porcelain drum body facing -Y
    add_beveled_cylinder("Clock_Body", 0.92, 0.56, 0.14, cream, loc=(0, 0.04, -0.06), rot_deg=(90, 0, 0), verts=64)
    # Chunky brushed-brass front bezel ring
    add_torus("Clock_Bezel", 0.88, 0.095, brass, loc=(0, -0.22, -0.06), rot_deg=(90, 0, 0), major_seg=64, minor_seg=22)
    # Crisp porcelain dial face
    add_beveled_cylinder("Clock_Dial", 0.82, 0.06, 0.015, white, loc=(0, -0.22, -0.06), rot_deg=(90, 0, 0), verts=64)

    # 12 raised clock hour ticks (vermilion cardinal ticks at 12/3/6/9, ink minor ticks)
    for i in range(12):
        ang = math.radians(i * 30.0)
        is_card = (i % 3 == 0)
        r = 0.65
        tx = math.sin(ang) * r
        tz = -0.06 + math.cos(ang) * r
        add_rounded_box(
            f"Tick_{i}",
            (0.055 if is_card else 0.032, 0.04, 0.15 if is_card else 0.09),
            0.012,
            vermilion if is_card else ink,
            loc=(tx, -0.26, tz),
            rot_deg=(0, i * 30.0, 0),
        )

    # Subtle colored speed-zone arc (first 15 seconds / fast reflex zone in matcha/vermilion dots)
    for k in range(5):
        ang = math.radians(15.0 + k * 15.0)
        r = 0.49
        add_sphere(f"ZoneDot_{k}", 0.028, mat("enamel_matcha"), loc=(math.sin(ang) * r, -0.258, -0.06 + math.cos(ang) * r))

    # Indigo minute hand (pointing 10 o'clock) & bright vermilion stopwatch sweep hand (pointing 2 o'clock)
    add_rounded_box("Hand_Min", (0.075, 0.04, 0.46), 0.016, indigo, loc=(-0.15, -0.285, 0.08), rot_deg=(0, -48, 0))
    add_rounded_box("Hand_Sec", (0.045, 0.04, 0.62), 0.012, vermilion, loc=(0.17, -0.31, 0.11), rot_deg=(0, 44, 0))
    add_sphere("Hand_Hub", 0.095, gold, loc=(0, -0.32, -0.06), scale=(1.0, 0.6, 1.0))

    # Top stopwatch stem, knurled crown plunger & hanging ring bail
    add_beveled_cylinder("Crown_Stem", 0.13, 0.24, 0.03, brass, loc=(0, 0.0, 0.94), verts=28)
    add_beveled_cylinder("Crown_Plunger", 0.22, 0.14, 0.045, gold, loc=(0, 0.0, 1.10), verts=32)
    add_torus("Crown_Ring", 0.24, 0.042, gold, loc=(0, 0.0, 1.15), rot_deg=(90, 0, 0), major_seg=36, minor_seg=14)

    # Twin classic mechanical alarm/stopwatch bells angled at 42 degrees left & right!
    for side in (-1, 1):
        ang_z = side * 40.0
        sx = side * 0.68
        sz = 0.64
        # Support stem
        add_beveled_cylinder(f"BellStem_{side}", 0.055, 0.26, 0.015, brass, loc=(sx * 0.86, 0.0, sz - 0.08), rot_deg=(0, ang_z, 0), verts=20)
        # Dome bell cap (lathed smooth hemispherical bell)
        bell_prof = [
            (0.32, -0.06),
            (0.34, 0.00),
            (0.30, 0.12),
            (0.21, 0.21),
            (0.08, 0.26),
            (0.0, 0.27),
        ]
        add_lathe(f"BellDome_{side}", bell_prof, gold, loc=(sx, 0.0, sz), rot_deg=(0, ang_z, 0), segments=36)
        add_sphere(f"BellNut_{side}", 0.055, vermilion, loc=(sx + side * 0.18, 0.0, sz + 0.21))

    # Twin cute brass stub feet underneath so it sits solidly
    for side in (-1, 1):
        add_sphere(f"ClockFoot_{side}", 0.13, brass, loc=(side * 0.56, 0.0, -0.92), scale=(0.9, 0.9, 1.15))

    return frame_and_render(
        DRAWABLE_NODPI / "ic3d_feat_speed_bell.png",
        azimuth_deg=-18.0,
        elevation_deg=14.0,
        fill_ratio=0.86,
        lens_mm=85.0,
    )


def build_feat_deck_box(samples: int = 80) -> dict:
    """Dovetailed paulownia wooden flashcard box with stacked rounded cream index cards & colored tabs."""
    reset_scene(256, 256, samples=samples, exposure=0.10)

    paulownia = mat("wood_paulownia")
    hinoki = mat("wood_hinoki")
    walnut = mat("wood_walnut")
    card = mat("card_paper")
    vermilion = mat("lacquer_vermilion")
    matcha = mat("enamel_matcha")
    indigo = mat("porcelain_indigo")
    brass = mat("metal_brass")

    # Box dimensions: open-top horizontal index card file box
    w, d, h, t = 1.62, 1.24, 0.88, 0.11
    # Bottom floor
    add_rounded_box("Box_Floor", (w, d, t), 0.025, paulownia, loc=(0, 0, -h * 0.5 + t * 0.5))
    # Front wall (slightly lower scalloped front lip so cards peek warmly!)
    add_rounded_box("Box_Front", (w - 0.04, t, h * 0.86), 0.028, paulownia, loc=(0, -d * 0.5 + t * 0.5, -0.06))
    # Back wall
    add_rounded_box("Box_Back", (w - 0.04, t, h), 0.028, paulownia, loc=(0, d * 0.5 - t * 0.5, 0))
    # Left & Right walls
    for side in (-1, 1):
        add_rounded_box(f"Box_Side_{side}", (t, d - 0.04, h), 0.028, hinoki, loc=(side * (w * 0.5 - t * 0.5), 0, 0))

    # Visible contrasting walnut/hinoki dovetail finger-joint pins on all 4 vertical corners!
    for sx in (-1, 1):
        for sy in (-1, 1):
            for k in range(3):
                pz = -0.26 + k * 0.26
                add_rounded_box(
                    f"Dovetail_{sx}_{sy}_{k}",
                    (0.13, 0.13, 0.125),
                    0.018,
                    walnut if (k % 2 == 0) else hinoki,
                    loc=(sx * (w * 0.5 - 0.055), sy * (d * 0.5 - 0.055), pz),
                )

    # Brass label-holder pull plate on the front center of the box
    add_rounded_box("Front_BrassPlate", (0.58, 0.045, 0.26), 0.02, brass, loc=(0, -d * 0.5 - 0.01, -0.08))
    add_rounded_box("Front_LabelCard", (0.44, 0.048, 0.16), 0.012, card, loc=(0, -d * 0.5 - 0.015, -0.08))

    # Stacked crisp cream index cards peeking out with vibrant Japanese stationery divider tabs!
    tab_specs = [
        (-0.34, vermilion, -0.44, 1.04),
        (-0.18, card, 0.0, 0.96),
        (-0.02, matcha, 0.0, 1.06),
        (0.14, card, 0.0, 0.96),
        (0.30, indigo, 0.44, 1.08),
    ]
    for idx, (cy, tab_mat, tab_x, card_h) in enumerate(tab_specs):
        # Card body tilted slightly backward for lively stacked feel
        add_rounded_box(
            f"Flashcard_{idx}",
            (1.36, 0.075, card_h),
            0.032,
            card,
            loc=(0, cy, 0.22 + idx * 0.025),
            rot_deg=(6, 0, 0),
        )
        # Colored top index tab on divider cards
        if tab_mat != card:
            add_rounded_box(
                f"CardTab_{idx}",
                (0.42, 0.082, 0.18),
                0.03,
                tab_mat,
                loc=(tab_x, cy - 0.045, 0.22 + idx * 0.025 + card_h * 0.5 + 0.04),
                rot_deg=(6, 0, 0),
            )
    # Crisp ruled accent stripe on the frontmost card so it instantly reads as a flashcard!
    add_rounded_box("FrontCard_Line1", (0.76, 0.02, 0.055), 0.01, vermilion, loc=(-0.18, -0.39, 0.54), rot_deg=(6, 0, 0))
    add_rounded_box("FrontCard_Line2", (0.52, 0.02, 0.042), 0.01, indigo, loc=(-0.30, -0.38, 0.42), rot_deg=(6, 0, 0))

    return frame_and_render(
        DRAWABLE_NODPI / "ic3d_feat_deck_box.png",
        azimuth_deg=-26.0,
        elevation_deg=26.0,
        fill_ratio=0.86,
        lens_mm=85.0,
    )


def build_feat_lookalike_mirror(samples: int = 80) -> dict:
    """Twin brushed-brass hand-mirror reflecting contrasting coral ('ぬ') & indigo ('め') tiles."""
    reset_scene(256, 256, samples=samples, exposure=0.10)

    brass = mat("metal_brass")
    gold = mat("metal_gold")
    mirror = mat("mirror_glass")
    coral = mat("porcelain_coral")
    indigo = mat("porcelain_indigo")
    cream = mat("porcelain_warm")
    vermilion = mat("lacquer_vermilion")

    # Twin Japanese round hand-mirrors angled gently toward each other like a precision comparison pair
    mirror_specs = [
        ("L", -0.60, 0.04, 0.14, 16.0, coral, "ぬ"),
        ("R", 0.60, -0.04, 0.04, -16.0, indigo, "め"),
    ]
    import bpy
    from mathutils import Euler, Vector

    for tag, mx, my, mz, yaw_deg, tile_mat, glyph_ch in mirror_specs:
        root = bpy.data.objects.new(f"MirrorRoot_{tag}", None)
        bpy.context.scene.collection.objects.link(root)
        root.location = Vector((mx, my, mz))
        root.rotation_euler = Euler((0.0, 0.0, math.radians(yaw_deg)), "XYZ")

        parts = [
            add_beveled_cylinder(f"MirrorBack_{tag}", 0.68, 0.14, 0.045, brass, loc=(0, 0.04, 0.24), rot_deg=(90, 0, 0), verts=56),
            add_torus(f"MirrorRim_{tag}", 0.66, 0.068, gold, loc=(0, -0.02, 0.24), rot_deg=(90, 0, 0), major_seg=56, minor_seg=18),
            add_beveled_cylinder(f"MirrorGlass_{tag}", 0.60, 0.03, 0.008, mirror, loc=(0, -0.025, 0.24), rot_deg=(90, 0, 0), verts=56),
            add_rounded_box(f"RefTile_{tag}", (0.66, 0.09, 0.66), 0.055, tile_mat, loc=(0, -0.08, 0.24), segments=4),
            add_3d_glyph(f"RefGlyph_{tag}", glyph_ch, material=cream, size=0.45, extrude=0.032, bevel=0.010, font_path=FONT_MARU_BLACK, loc=(0, -0.14, 0.23), rot_deg=(90, 0, 0)),
        ]
        # Sculpted tapered hand-mirror handle cleanly joined to collar & pommel!
        h_tilt = -12 if tag == "L" else 12
        sx = 1.0 if tag == "L" else -1.0
        parts.extend([
            add_beveled_cylinder(f"HandleCollar_{tag}", 0.11, 0.14, 0.025, gold, loc=(sx * 0.04, 0.02, -0.44), rot_deg=(0, h_tilt, 0), verts=24),
            add_capsule(f"HandleGrip_{tag}", 0.095, 0.58, vermilion if tag == "L" else mat("lacquer_charcoal"), loc=(sx * 0.12, 0.02, -0.78), rot_deg=(0, h_tilt, 0)),
            add_sphere(f"HandlePommel_{tag}", 0.115, gold, loc=(sx * 0.19, 0.02, -1.07)),
        ])
        for p in parts:
            p.parent = root

    # Central brushed-brass hinge bridge linking the twin mirrors
    add_beveled_cylinder("BridgeHinge", 0.11, 0.26, 0.03, gold, loc=(0, 0.02, 0.20), rot_deg=(0, 90, 0), verts=24)

    return frame_and_render(
        DRAWABLE_NODPI / "ic3d_feat_lookalike_mirror.png",
        azimuth_deg=-14.0,
        elevation_deg=14.0,
        fill_ratio=0.86,
        lens_mm=85.0,
    )


def build_feat_audio_bell(samples: int = 80) -> dict:
    """Ceramic golden-cream suzu shrine bell with braided vermilion silk cord & twin tassels."""
    reset_scene(256, 256, samples=samples, exposure=0.10)

    butter = mat("porcelain_butter")
    gold = mat("metal_gold")
    brass = mat("metal_brass")
    cord = mat("cord_vermilion")
    vermilion = mat("lacquer_vermilion")
    cream = mat("porcelain_warm")
    ink = mat("lacquer_charcoal")

    # Plump glossy ceramic golden-cream suzu sphere
    add_sphere("Suzu_Body", 0.80, butter, loc=(0, 0, -0.16), scale=(1.04, 1.0, 0.96), segments=56, rings=36)
    # Iconic raised equatorial brushed-gold band around middle of suzu bell
    add_torus("Suzu_Equator", 0.815, 0.068, gold, loc=(0, 0, -0.14), major_seg=64, minor_seg=18)
    add_torus("Suzu_EquatorThin1", 0.81, 0.022, vermilion, loc=(0, 0, -0.07), major_seg=64, minor_seg=12)
    add_torus("Suzu_EquatorThin2", 0.81, 0.022, vermilion, loc=(0, 0, -0.21), major_seg=64, minor_seg=12)

    # Signature suzu lower sound-slit mouth & twin side circular holes showcased prominently on lower front belly!
    add_capsule("Suzu_MouthSlit", 0.068, 0.50, ink, loc=(0, -0.735, -0.44), rot_deg=(24, 90, 0))
    for side in (-1, 1):
        add_sphere(f"Suzu_SoundHole_{side}", 0.135, ink, loc=(side * 0.32, -0.695, -0.40), scale=(1.0, 0.55, 1.0))
        add_torus(f"Suzu_HoleRim_{side}", 0.14, 0.026, gold, loc=(side * 0.32, -0.715, -0.40), rot_deg=(65, side * -22, 0), major_seg=28, minor_seg=12)

    # Top ceramic-and-brass bell crown eyelet loop
    add_beveled_cylinder("Suzu_CrownBase", 0.24, 0.12, 0.03, gold, loc=(0, 0, 0.57), verts=32)
    add_torus("Suzu_Eyelet", 0.19, 0.055, gold, loc=(0, 0, 0.72), rot_deg=(90, 0, 0), major_seg=32, minor_seg=14)

    # Braided vermilion & cream kumihimo silk cord looping through the top eyelet + decorative agemaki knot!
    add_torus("Cord_TopLoop", 0.30, 0.078, cord, loc=(0, 0.02, 0.96), rot_deg=(90, 0, 0), scale=(0.86, 1.0, 1.08), major_seg=40, minor_seg=16)
    # Twist accent coils wrapping the loop
    for k in range(6):
        ang = math.radians(30 + k * 24)
        cx = math.cos(ang) * 0.26
        cz = 0.96 + math.sin(ang) * 0.32
        add_sphere(f"Cord_Braid_{k}", 0.058, cream if (k % 2 == 0) else vermilion, loc=(cx, -0.05, cz))

    # Decorative decorative bow knot seated right above the eyelet
    add_sphere("Knot_Center", 0.135, vermilion, loc=(0, -0.09, 0.68), scale=(1.15, 0.85, 0.95))
    for side in (-1, 1):
        add_torus(
            f"Knot_Ear_{side}",
            0.16,
            0.055,
            cord,
            loc=(side * 0.22, -0.08, 0.70),
            rot_deg=(88, side * 18, 0),
            scale=(1.15, 0.85, 0.85),
            major_seg=28,
            minor_seg=14,
        )
        # Dangling vermilion silk cord & fluffy golden-capped tassel curving gracefully beside the bell
        add_tube_curve(
            f"Cord_Tail_{side}",
            [
                (side * 0.14, -0.08, 0.64),
                (side * 0.56, -0.14, 0.36),
                (side * 0.84, -0.10, -0.04),
                (side * 0.88, -0.06, -0.34),
            ],
            radius=0.042,
            material=cord,
        )
        add_beveled_cylinder(f"Tassel_Cap_{side}", 0.085, 0.10, 0.025, gold, loc=(side * 0.88, -0.06, -0.38), verts=24)
        tassel_prof = [(0.115, -0.24), (0.105, -0.12), (0.075, 0.0), (0.0, 0.02)]
        add_lathe(f"Tassel_Skirt_{side}", tassel_prof, vermilion, loc=(side * 0.88, -0.06, -0.43), segments=28)

    return frame_and_render(
        DRAWABLE_NODPI / "ic3d_feat_audio_bell.png",
        azimuth_deg=-14.0,
        elevation_deg=8.0,
        fill_ratio=0.86,
        lens_mm=85.0,
    )


FEATURE_BUILDERS = {
    "ic3d_feat_kanji_block": build_feat_kanji_block,
    "ic3d_feat_grammar_bridge": build_feat_grammar_bridge,
    "ic3d_feat_speed_bell": build_feat_speed_bell,
    "ic3d_feat_deck_box": build_feat_deck_box,
    "ic3d_feat_lookalike_mirror": build_feat_lookalike_mirror,
    "ic3d_feat_audio_bell": build_feat_audio_bell,
}
