"""Cat 15: 12 Collectible Gachapon Capsule & Enamel Badges (256x256 RGBA in res/drawable-nodpi/).

Every badge pairs a cohesive sculpted brushed-gold/brass gachapon charm medallion with
a distinct high-relief sculpted miniature centerpiece:
 1. badge3d_first_hanko.png      - Vermilion hanko stamp & raised '初' lacquer seal
 2. badge3d_streak_3.png         - Sculpted glowing 3-layer ember flame & sparks
 3. badge3d_streak_7.png         - Glowing ribbed vermilion/cream chochin paper lantern
 4. badge3d_lookalike_sniper.png - Coral & indigo kana tiles behind brass crosshair reticle
 5. badge3d_sub_2s.png           - Golden lightning bolt over pocket stopwatch bell
 6. badge3d_leech_tamer.png      - Lush matcha twin laurel wreath around golden shield charm
 7. badge3d_hiragana_gate.png    - Vermilion Japanese Torii shrine gate over sunlit sky
 8. badge3d_katakana_clear.png   - Twin plump beveled gold & coral stars + sparkle beads
 9. badge3d_mature_100.png       - Miniature gnarled bonsai tree in glazed indigo pot
10. badge3d_n5_finisher.png      - Two-tone lush wakaba beginner leaf chevron
11. badge3d_n4_n3_finisher.png   - Sculpted 7-lobe crimson momiji Japanese maple leaf
12. badge3d_n2_finisher.png      - Aizome indigo curling Great Wave crest & golden moon
"""

from __future__ import annotations

import math

import bpy
from mathutils import Euler, Vector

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
    add_smooth_extruded_shape,
    add_sphere,
    add_torus,
    add_tube_curve,
    build_medallion_base,
    frame_and_render,
    mat,
    reset_scene,
)


def _star_points(n: int = 5, r_outer: float = 0.52, r_inner: float = 0.24, angle_offset_deg: float = 90.0):
    pts = []
    for i in range(n * 2):
        r = r_outer if (i % 2 == 0) else r_inner
        ang = math.radians(angle_offset_deg + i * (180.0 / n))
        pts.append((r * math.cos(ang), r * math.sin(ang)))
    return pts


def _maple_leaf_points(scale: float = 1.0):
    """Distinctive 7-lobed Japanese Momiji maple leaf silhouette in XY."""
    raw = [
        (0.00, -0.50),
        (0.11, -0.34),
        (0.42, -0.38),
        (0.28, -0.18),
        (0.68, -0.06),
        (0.40, 0.08),
        (0.56, 0.38),
        (0.24, 0.28),
        (0.16, 0.62),
        (0.00, 0.78),
        (-0.16, 0.62),
        (-0.24, 0.28),
        (-0.56, 0.38),
        (-0.40, 0.08),
        (-0.68, -0.06),
        (-0.28, -0.18),
        (-0.42, -0.38),
        (-0.11, -0.34),
    ]
    return [(x * scale, y * scale) for x, y in raw]


def _wakaba_half_points(side: int, scale: float = 1.0):
    """One half of the iconic Japanese Wakaba chevron leaf (side = -1 left, +1 right)."""
    s = float(side)
    pts = [
        (s * 0.03, -0.56),
        (s * 0.56, -0.14),
        (s * 0.56, 0.54),
        (s * 0.03, 0.14),
    ]
    if side < 0:
        pts.reverse()
    return [(x * scale, y * scale) for x, y in pts]


def build_badge_first_hanko(samples: int = 80) -> dict:
    """1. First Hanko: Sculpted vermilion wax seal with '初' + tilted wooden hanko stamp cylinder."""
    reset_scene(256, 256, samples=samples, exposure=0.10)
    build_medallion_base("enamel_cream", rim_key="metal_gold", scallops=0)

    vermilion = mat("lacquer_vermilion")
    cream = mat("porcelain_warm")
    hinoki = mat("wood_hinoki")
    walnut = mat("wood_walnut")
    gold = mat("metal_gold")

    # Glossy vermilion stamped hanko seal disc seated flush on lower-left face of medallion
    add_beveled_cylinder("Seal_Disc", 0.48, 0.12, 0.035, vermilion, loc=(-0.14, -0.20, -0.10), rot_deg=(90, 0, 0), verts=48)
    add_torus("Seal_Ring", 0.41, 0.025, cream, loc=(-0.14, -0.255, -0.10), rot_deg=(90, 0, 0), major_seg=44, minor_seg=12)
    add_3d_glyph("Seal_Char", "初", cream, size=0.46, extrude=0.028, bevel=0.008, font_path=FONT_KAKU_BOLD, loc=(-0.14, -0.28, -0.11), rot_deg=(90, 0, 0))

    # Sculpted miniature wooden hanko stamp cylinder hovering dynamically to upper-right!
    stamp_root = bpy.data.objects.new("HankoRoot", None)
    bpy.context.scene.collection.objects.link(stamp_root)
    stamp_root.location = Vector((0.36, -0.30, 0.24))
    stamp_root.rotation_euler = Euler((math.radians(-22), math.radians(-32), math.radians(14)), "XYZ")

    parts = [
        add_beveled_cylinder("Hanko_Handle", 0.16, 0.68, 0.055, hinoki, loc=(0, 0, 0.10), verts=32),
        add_beveled_cylinder("Hanko_Band", 0.168, 0.09, 0.015, gold, loc=(0, 0, -0.14), verts=32),
        add_beveled_cylinder("Hanko_Tip", 0.175, 0.12, 0.025, vermilion, loc=(0, 0, -0.25), verts=32),
        add_sphere("Hanko_Crown", 0.155, walnut, loc=(0, 0, 0.42), scale=(1.0, 1.0, 0.65)),
    ]
    for p in parts:
        p.parent = stamp_root

    return frame_and_render(DRAWABLE_NODPI / "badge3d_first_hanko.png", azimuth_deg=-15.0, elevation_deg=12.0, fill_ratio=0.86)


def build_badge_streak_3(samples: int = 80) -> dict:
    """2. 3-Day Ember: Sculpted 3-layer glossy Japanese ember flame & floating golden sparks."""
    reset_scene(256, 256, samples=samples, exposure=0.10)
    build_medallion_base("enamel_navy", rim_key="metal_gold")

    vermilion = mat("lacquer_vermilion")
    tangerine = mat("lacquer_tangerine")
    core = mat("glow_ember_core")
    gold = mat("metal_gold")

    # Outer bold vermilion sculpted teardrop flame (smooth organic curve + lathe-like plumpness)
    outer_pts = [
        (0.00, -0.58),
        (0.36, -0.44),
        (0.50, -0.10),
        (0.38, 0.28),
        (0.16, 0.56),
        (0.02, 0.72),
        (-0.14, 0.46),
        (-0.28, 0.52),
        (-0.46, 0.14),
        (-0.46, -0.28),
        (-0.28, -0.50),
    ]
    add_smooth_extruded_shape("Flame_Outer", outer_pts, 0.20, 0.09, vermilion, loc=(0.0, -0.22, -0.02), rot_deg=(90, 0, 0))

    # Middle vibrant tangerine tongue
    mid_pts = [(x * 0.68, y * 0.68 - 0.08) for x, y in outer_pts]
    add_smooth_extruded_shape("Flame_Mid", mid_pts, 0.18, 0.075, tangerine, loc=(0.02, -0.31, -0.04), rot_deg=(90, 0, 0))

    # Luminous golden-cream glowing ember core
    add_sphere("Flame_Core", 0.22, core, loc=(0.0, -0.39, -0.16), scale=(0.88, 0.62, 1.28))

    # 3 floating miniature spark beads around top of flame
    add_sphere("Spark_1", 0.072, core, loc=(0.40, -0.30, 0.46))
    add_sphere("Spark_2", 0.055, gold, loc=(-0.44, -0.28, 0.48))
    add_sphere("Spark_3", 0.048, tangerine, loc=(0.24, -0.32, 0.62))

    return frame_and_render(DRAWABLE_NODPI / "badge3d_streak_3.png", azimuth_deg=-15.0, elevation_deg=12.0, fill_ratio=0.86)


def build_badge_streak_7(samples: int = 80) -> dict:
    """3. 7-Day Lantern: Glowing ribbed vermilion & warm cream chochin paper lantern with tassel."""
    reset_scene(256, 256, samples=samples, exposure=0.10)
    build_medallion_base("enamel_navy", rim_key="metal_gold")

    vermilion = mat("lacquer_vermilion")
    glow = mat("glow_lantern")
    charcoal = mat("lacquer_charcoal")
    gold = mat("metal_gold")

    ly = -0.32
    lz = 0.06
    # Sculpted plump high-relief chochin lantern (compressed slightly in Y so back stays 100% seated inside medallion!)
    lantern_root = bpy.data.objects.new("LanternRoot", None)
    bpy.context.scene.collection.objects.link(lantern_root)
    lantern_root.location = Vector((0, ly, lz))
    lantern_root.scale = Vector((1.0, 0.56, 1.0))

    prof = [
        (0.24, -0.44),
        (0.36, -0.34),
        (0.45, -0.20),
        (0.49, 0.00),
        (0.45, 0.20),
        (0.36, 0.34),
        (0.24, 0.44),
    ]
    l_parts = [add_lathe("Lantern_Body", prof, glow, loc=(0, 0, 0), segments=40)]

    # Red lacquer upper & lower decorative bands + raised horizontal bamboo ribs
    for rz, rr, m, rad in [
        (-0.31, 0.39, vermilion, 0.048),
        (-0.15, 0.47, vermilion, 0.036),
        (0.00, 0.495, vermilion, 0.036),
        (0.15, 0.47, vermilion, 0.036),
        (0.31, 0.39, vermilion, 0.048),
    ]:
        l_parts.append(add_torus(f"Lantern_Rib_{rz}", rr, rad, m, loc=(0, 0, rz), major_seg=44, minor_seg=14))

    # Glossy charcoal lacquer top & bottom lantern rims
    l_parts.append(add_beveled_cylinder("Lantern_TopCap", 0.28, 0.11, 0.03, charcoal, loc=(0, 0, 0.47), verts=32))
    l_parts.append(add_beveled_cylinder("Lantern_BotCap", 0.26, 0.10, 0.03, charcoal, loc=(0, 0, -0.46), verts=32))
    # Brushed gold top wire arch & bottom hanging tassel
    l_parts.append(add_torus("Lantern_Wire", 0.16, 0.025, gold, loc=(0, 0, 0.56), rot_deg=(90, 0, 0), major_seg=28, minor_seg=10))
    l_parts.append(add_beveled_cylinder("Lantern_TasselCap", 0.075, 0.07, 0.02, gold, loc=(0, 0, -0.56), verts=20))
    l_parts.append(add_lathe("Lantern_Tassel", [(0.095, -0.18), (0.08, -0.08), (0.055, 0.0), (0, 0.01)], vermilion, loc=(0, 0, -0.60), segments=24))
    for p in l_parts:
        p.parent = lantern_root

    return frame_and_render(DRAWABLE_NODPI / "badge3d_streak_7.png", azimuth_deg=-15.0, elevation_deg=12.0, fill_ratio=0.86)


def build_badge_lookalike_sniper(samples: int = 80) -> dict:
    """4. Lookalike Sniper: Contrasting coral & indigo porcelain tiles framed in a brass crosshair reticle."""
    reset_scene(256, 256, samples=samples, exposure=0.10)
    build_medallion_base("enamel_cream", rim_key="metal_brass")

    coral = mat("porcelain_coral")
    indigo = mat("porcelain_indigo")
    cream = mat("porcelain_white")
    gold = mat("metal_gold")
    vermilion = mat("lacquer_vermilion")

    # Twin angled contrasting kana tiles seated cleanly on medallion dish
    add_rounded_box("Sniper_TileCoral", (0.56, 0.11, 0.64), 0.05, coral, loc=(-0.24, -0.20, 0.05), rot_deg=(0, -8, 10))
    add_rounded_box("Sniper_TileIndigo", (0.56, 0.11, 0.64), 0.05, indigo, loc=(0.24, -0.24, -0.05), rot_deg=(0, 8, -10))

    # Crisp white highlight bars inside tiles so they read instantly as contrasting character cards
    add_rounded_box("Sniper_BarL", (0.28, 0.04, 0.08), 0.02, cream, loc=(-0.24, -0.26, 0.10), rot_deg=(0, -8, 10))
    add_rounded_box("Sniper_BarR", (0.28, 0.04, 0.08), 0.02, cream, loc=(0.24, -0.30, 0.00), rot_deg=(0, 8, -10))

    # Gleaming brushed-gold precision crosshair reticle hovering tightly in front!
    ry = -0.34
    add_torus("Crosshair_Ring", 0.50, 0.045, gold, loc=(0, ry, 0), rot_deg=(90, 0, 0), major_seg=48, minor_seg=16)
    for ang_deg in (0, 90, 180, 270):
        ang = math.radians(ang_deg)
        cx, cz = math.cos(ang) * 0.48, math.sin(ang) * 0.48
        add_rounded_box(
            f"Crosshair_Tick_{ang_deg}",
            (0.28, 0.06, 0.055),
            0.018,
            gold,
            loc=(cx, ry - 0.01, cz),
            rot_deg=(0, -ang_deg, 0),
        )
    # Vermilion sniper bullseye ruby bead at exact center
    add_sphere("Crosshair_Dot", 0.095, vermilion, loc=(0, ry - 0.03, 0), scale=(1.0, 0.72, 1.0))

    return frame_and_render(DRAWABLE_NODPI / "badge3d_lookalike_sniper.png", azimuth_deg=-15.0, elevation_deg=12.0, fill_ratio=0.86)


def build_badge_sub_2s(samples: int = 80) -> dict:
    """5. Sub-2s Reflex: Chunky golden lightning bolt slashing across a miniature porcelain stopwatch."""
    reset_scene(256, 256, samples=samples, exposure=0.10)
    build_medallion_base("enamel_navy", rim_key="metal_gold")

    cream = mat("porcelain_warm")
    gold = mat("metal_gold")
    amber = mat("lacquer_amber")
    vermilion = mat("lacquer_vermilion")
    ink = mat("lacquer_ink")

    # Miniature stopwatch dial resting seated on medallion face
    add_beveled_cylinder("MiniWatch_Rim", 0.52, 0.14, 0.04, gold, loc=(-0.10, -0.20, -0.06), rot_deg=(90, 0, 0), verts=48)
    add_beveled_cylinder("MiniWatch_Face", 0.43, 0.08, 0.02, cream, loc=(-0.10, -0.245, -0.06), rot_deg=(90, 0, 0), verts=48)
    add_beveled_cylinder("MiniWatch_Crown", 0.10, 0.15, 0.025, gold, loc=(-0.10, -0.20, 0.50), verts=24)
    # Hands on watch
    add_rounded_box("MiniWatch_H1", (0.045, 0.03, 0.24), 0.01, ink, loc=(-0.10, -0.29, 0.04))
    add_rounded_box("MiniWatch_H2", (0.035, 0.03, 0.28), 0.01, vermilion, loc=(0.02, -0.30, 0.00), rot_deg=(0, 62, 0))

    # Bold sculpted golden-amber lightning bolt leaping diagonally across the right foreground!
    bolt_pts = [
        (0.06, 0.64),
        (0.46, 0.64),
        (0.24, 0.12),
        (0.50, 0.12),
        (-0.08, -0.62),
        (0.06, -0.08),
        (-0.18, -0.08),
    ]
    add_extruded_poly("Reflex_Bolt", bolt_pts, 0.16, 0.038, amber, loc=(0.14, -0.36, 0.02), rot_deg=(90, 0, 0))

    return frame_and_render(DRAWABLE_NODPI / "badge3d_sub_2s.png", azimuth_deg=-15.0, elevation_deg=12.0, fill_ratio=0.86)


def build_badge_leech_tamer(samples: int = 80) -> dict:
    """6. Leech Tamer: Glossy matcha twin laurel wreath curving around a golden-and-coral shield emblem."""
    reset_scene(256, 256, samples=samples, exposure=0.10)
    build_medallion_base("enamel_cream", rim_key="metal_gold")

    matcha = mat("enamel_matcha")
    lime = mat("enamel_lime")
    gold = mat("metal_gold")
    vermilion = mat("lacquer_vermilion")
    cream = mat("porcelain_white")

    # Twin curved matcha laurel branches (left & right arcs with sculpted plump leaves)
    for side in (-1, 1):
        branch_pts = []
        for k in range(6):
            ang = math.radians(-70 + k * 28)
            bx = side * (0.56 * math.cos(ang))
            bz = 0.56 * math.sin(ang) - 0.02
            branch_pts.append((bx, -0.185, bz))
        add_tube_curve(f"LaurelStem_{side}", branch_pts, 0.030, matcha)

        for k in range(5):
            ang = math.radians(-52 + k * 26)
            lx = side * (0.58 * math.cos(ang))
            lz = 0.58 * math.sin(ang) - 0.02
            tilt = side * (32 - k * 14)
            add_sphere(
                f"LaurelLeafOut_{side}_{k}",
                0.115,
                matcha if (k % 2 == 0) else lime,
                loc=(lx + side * 0.07, -0.21, lz + 0.03),
                rot_deg=(0, tilt, side * 12),
                scale=(1.45, 0.42, 0.72),
            )
            add_sphere(
                f"LaurelLeafIn_{side}_{k}",
                0.095,
                lime if (k % 2 == 0) else matcha,
                loc=(lx - side * 0.08, -0.22, lz - 0.02),
                rot_deg=(0, -tilt * 0.7, -side * 10),
                scale=(1.32, 0.40, 0.68),
            )

    # Crimson ribbon bow tying the laurel stems at bottom
    add_sphere("Ribbon_Knot", 0.11, vermilion, loc=(0, -0.24, -0.56))
    for side in (-1, 1):
        add_sphere(f"Ribbon_Wing_{side}", 0.11, vermilion, loc=(side * 0.16, -0.23, -0.57), rot_deg=(0, side * 18, 0), scale=(1.35, 0.45, 0.78))

    # Central gleaming gold & vermilion miniature shield emblem seated tightly on medallion!
    shield_pts = [
        (0.00, 0.42),
        (0.32, 0.30),
        (0.28, -0.08),
        (0.00, -0.38),
        (-0.28, -0.08),
        (-0.32, 0.30),
    ]
    add_extruded_poly("Tamer_ShieldGold", shield_pts, 0.15, 0.045, gold, loc=(0, -0.23, 0.04), rot_deg=(90, 0, 0))
    inner_pts = [(x * 0.72, y * 0.72) for x, y in shield_pts]
    add_extruded_poly("Tamer_ShieldFace", inner_pts, 0.12, 0.03, vermilion, loc=(0, -0.29, 0.04), rot_deg=(90, 0, 0))
    add_extruded_poly("Tamer_Star", _star_points(5, 0.15, 0.07), 0.08, 0.018, cream, loc=(0, -0.35, 0.06), rot_deg=(90, 0, 0))

    return frame_and_render(DRAWABLE_NODPI / "badge3d_leech_tamer.png", azimuth_deg=-15.0, elevation_deg=12.0, fill_ratio=0.86)


def build_badge_hiragana_gate(samples: int = 80) -> dict:
    """7. Hiragana Gatekeeper: Sculpted vermilion Japanese Torii shrine gate on sunlit sky & cream medallion."""
    reset_scene(256, 256, samples=samples, exposure=0.10)
    build_medallion_base("enamel_sky_soft", rim_key="metal_gold")

    vermilion = mat("lacquer_vermilion")
    charcoal = mat("lacquer_charcoal")
    gold = mat("metal_gold")
    granite = mat("stone_granite")
    cream = mat("porcelain_warm")

    ty = -0.25
    # Warm sunlit porcelain sun disc rising behind the Torii gate
    add_beveled_cylinder("Torii_Sun", 0.38, 0.05, 0.02, cream, loc=(0, -0.175, 0.10), rot_deg=(90, 0, 0), verts=44)

    # Twin stout vermilion pillars with stone nemaki bases
    for side in (-1, 1):
        px = side * 0.34
        add_beveled_cylinder(f"Torii_Pillar_{side}", 0.082, 1.02, 0.02, vermilion, loc=(px, ty, -0.06), rot_deg=(0, side * -4, 0), verts=28)
        add_beveled_cylinder(f"Torii_Base_{side}", 0.115, 0.18, 0.03, charcoal, loc=(px + side * 0.03, ty, -0.50), verts=28)

    # Lower horizontal nuki tie beam
    add_rounded_box("Torii_Nuki", (1.02, 0.13, 0.11), 0.03, vermilion, loc=(0, ty, 0.24))
    # Central gakuzuka plaque with gold trim
    add_rounded_box("Torii_Plaque", (0.20, 0.14, 0.22), 0.025, charcoal, loc=(0, ty - 0.03, 0.36))
    add_rounded_box("Torii_PlaqueGold", (0.12, 0.05, 0.14), 0.015, gold, loc=(0, ty - 0.09, 0.36))

    # Iconic upward-sweeping kasagi top lintel + dark charcoal cap roof beam
    kasagi_pts = [
        (-0.66, ty, 0.54),
        (-0.34, ty, 0.45),
        (0.00, ty, 0.43),
        (0.34, ty, 0.45),
        (0.66, ty, 0.54),
    ]
    add_tube_curve("Torii_Kasagi", kasagi_pts, 0.072, vermilion, radii=[0.95, 1.0, 1.05, 1.0, 0.95])
    cap_pts = [(x, ty - 0.01, z + 0.07) for x, _, z in kasagi_pts]
    add_tube_curve("Torii_Cap", cap_pts, 0.055, charcoal, radii=[1.05, 1.0, 1.02, 1.0, 1.05])

    return frame_and_render(DRAWABLE_NODPI / "badge3d_hiragana_gate.png", azimuth_deg=-15.0, elevation_deg=12.0, fill_ratio=0.86)


def build_badge_katakana_clear(samples: int = 80) -> dict:
    """8. Katakana Clear: Twin plump beveled gold & coral stars + sparkle beads over teal medallion."""
    reset_scene(256, 256, samples=samples, exposure=0.10)
    build_medallion_base("porcelain_teal", rim_key="metal_gold")

    gold = mat("metal_gold")
    coral = mat("porcelain_coral")
    cream = mat("porcelain_white")

    # Primary plump gleaming brushed-gold star seated cleanly on medallion
    add_extruded_poly("Star_Gold", _star_points(5, 0.54, 0.25, 90.0), 0.18, 0.065, gold, loc=(-0.14, -0.24, -0.06), rot_deg=(90, 10, 0))
    # Secondary vibrant glossy coral star (upper-right overlapping companion)
    add_extruded_poly("Star_Coral", _star_points(5, 0.38, 0.18, 74.0), 0.16, 0.055, coral, loc=(0.30, -0.31, 0.24), rot_deg=(90, -14, 0))
    # Tiny crisp pearl starlight sparkle accents
    add_extruded_poly("Star_Mini1", _star_points(4, 0.14, 0.045, 45.0), 0.07, 0.018, cream, loc=(-0.44, -0.23, 0.38), rot_deg=(90, 0, 0))
    add_sphere("Star_Bead1", 0.055, cream, loc=(0.44, -0.23, -0.30))
    add_sphere("Star_Bead2", 0.045, gold, loc=(-0.46, -0.22, -0.38))

    return frame_and_render(DRAWABLE_NODPI / "badge3d_katakana_clear.png", azimuth_deg=-15.0, elevation_deg=12.0, fill_ratio=0.86)


def build_badge_mature_100(samples: int = 80) -> dict:
    """9. 100 Mature Cards: Miniature sculpted Japanese bonsai tree in a glazed indigo ceramic dish."""
    reset_scene(256, 256, samples=samples, exposure=0.10)
    build_medallion_base("enamel_cream", rim_key="metal_gold")

    pot = mat("porcelain_indigo")
    soil = mat("wood_walnut")
    bark = mat("wood_bonsai")
    matcha = mat("enamel_matcha")
    lime = mat("enamel_lime")
    forest = mat("enamel_forest")
    gold = mat("metal_gold")

    by = -0.26
    # Glazed indigo bonsai ceramic tray pot with beveled lip
    add_rounded_box("Bonsai_Pot", (0.76, 0.28, 0.22), 0.06, pot, loc=(0.0, by, -0.42))
    add_rounded_box("Bonsai_PotRim", (0.82, 0.31, 0.06), 0.025, pot, loc=(0.0, by, -0.31))
    add_rounded_box("Bonsai_Soil", (0.66, 0.22, 0.06), 0.025, soil, loc=(0.0, by, -0.28))

    # Gnarled S-curve bonsai trunk + 2 graceful spreading branches
    add_tube_curve(
        "Bonsai_Trunk",
        [(-0.04, by, -0.28), (-0.18, by - 0.02, -0.06), (0.14, by - 0.04, 0.16), (0.04, by - 0.02, 0.36)],
        radius=0.075,
        material=bark,
        radii=[1.35, 1.0, 0.80, 0.55],
    )
    add_tube_curve("Bonsai_BranchL", [(-0.10, by - 0.02, 0.02), (-0.34, by - 0.04, 0.14)], radius=0.05, material=bark, radii=[1.0, 0.65])
    add_tube_curve("Bonsai_BranchR", [(0.12, by - 0.03, 0.12), (0.38, by - 0.03, 0.18)], radius=0.05, material=bark, radii=[1.0, 0.65])

    # Three lush, pillowy, Nintendo-toy sculpted matcha cloud-foliage pads!
    clouds = [
        # Left pad
        (-0.38, by - 0.05, 0.22, 0.26, matcha, (1.30, 0.72, 0.76)),
        (-0.48, by - 0.04, 0.18, 0.17, forest, (1.10, 0.68, 0.70)),
        (-0.26, by - 0.07, 0.26, 0.16, lime, (1.15, 0.68, 0.70)),
        # Top crown pad
        (0.02, by - 0.06, 0.45, 0.28, matcha, (1.35, 0.72, 0.74)),
        (-0.14, by - 0.07, 0.48, 0.18, lime, (1.12, 0.68, 0.70)),
        (0.18, by - 0.06, 0.44, 0.18, forest, (1.10, 0.68, 0.70)),
        # Right pad
        (0.40, by - 0.05, 0.22, 0.24, matcha, (1.28, 0.72, 0.74)),
        (0.48, by - 0.06, 0.26, 0.15, lime, (1.10, 0.68, 0.68)),
    ]
    for idx, (cx, cy, cz, cr, cm, cs) in enumerate(clouds):
        add_sphere(f"Bonsai_Cloud_{idx}", cr, cm, loc=(cx, cy, cz), scale=cs)

    # Tiny gold accent stripe on pot front
    add_rounded_box("Bonsai_PotBand", (0.52, 0.03, 0.04), 0.012, gold, loc=(0, by - 0.135, -0.42))

    return frame_and_render(DRAWABLE_NODPI / "badge3d_mature_100.png", azimuth_deg=-15.0, elevation_deg=12.0, fill_ratio=0.86)


def build_badge_n5_finisher(samples: int = 80) -> dict:
    """10. N5 Wakaba: Sculpted two-tone fresh emerald & spring-lime Wakaba chevron on gold-rimmed medallion."""
    reset_scene(256, 256, samples=samples, exposure=0.10)
    build_medallion_base("enamel_cream", rim_key="metal_gold", scallops=24)

    matcha = mat("enamel_matcha")
    lime = mat("enamel_lime")
    gold = mat("metal_gold")

    # Gold outer cloisonne cradle frame behind wakaba chevron
    outer_w = [
        (0.00, -0.66),
        (0.64, -0.18),
        (0.64, 0.63),
        (0.00, 0.22),
        (-0.64, 0.63),
        (-0.64, -0.18),
    ]
    add_extruded_poly("Wakaba_GoldBase", outer_w, 0.16, 0.045, gold, loc=(0, -0.22, 0.0), rot_deg=(90, 0, 0))
    # Left glossy emerald leaf half & Right glossy spring-lime leaf half!
    add_extruded_poly("Wakaba_Left", _wakaba_half_points(-1, 0.96), 0.16, 0.048, matcha, loc=(0, -0.29, 0.0), rot_deg=(90, 0, 0))
    add_extruded_poly("Wakaba_Right", _wakaba_half_points(1, 0.96), 0.16, 0.048, lime, loc=(0, -0.29, 0.0), rot_deg=(90, 0, 0))
    # Gleaming center gold spine
    add_capsule("Wakaba_Spine", 0.036, 0.68, gold, loc=(0, -0.34, -0.19))

    return frame_and_render(DRAWABLE_NODPI / "badge3d_n5_finisher.png", azimuth_deg=-15.0, elevation_deg=12.0, fill_ratio=0.86)


def build_badge_n4_n3_finisher(samples: int = 80) -> dict:
    """11. N4-N3 Wayfarer: Sculpted glossy crimson Momiji maple leaf with delicate raised gold veins."""
    reset_scene(256, 256, samples=samples, exposure=0.10)
    build_medallion_base("enamel_blush", rim_key="metal_gold", scallops=24)

    crimson = mat("lacquer_crimson")
    vermilion = mat("lacquer_vermilion")
    gold = mat("metal_gold")

    # Gold border backing silhouette slightly larger than maple leaf
    add_extruded_poly("Momiji_GoldBack", _maple_leaf_points(1.06), 0.14, 0.038, gold, loc=(0, -0.22, -0.02), rot_deg=(90, 0, 0))
    # Sculpted glossy crimson-vermilion 7-lobed maple leaf in high relief
    add_extruded_poly("Momiji_Leaf", _maple_leaf_points(0.96), 0.16, 0.045, vermilion, loc=(0, -0.29, -0.02), rot_deg=(90, 0, 0))
    # Curved stem at bottom
    add_tube_curve("Momiji_Stem", [(0.0, -0.28, -0.44), (-0.06, -0.28, -0.62), (-0.16, -0.27, -0.72)], 0.035, gold)

    # Raised radiating gleaming 24K gold leaf veins sitting cleanly proud of the crimson leaf face!
    vein_tips = [
        (0.0, 0.58),
        (0.40, 0.28),
        (-0.40, 0.28),
        (0.50, -0.06),
        (-0.50, -0.06),
    ]
    for idx, (vx, vz) in enumerate(vein_tips):
        add_tube_curve(f"Momiji_Vein_{idx}", [(0.0, -0.415, -0.22), (vx * 0.52, -0.425, -0.22 + (vz + 0.22) * 0.52), (vx, -0.412, vz)], 0.024, gold)
    add_sphere("Momiji_CenterBead", 0.062, gold, loc=(0, -0.425, -0.22), scale=(1.0, 0.65, 1.0))

    return frame_and_render(DRAWABLE_NODPI / "badge3d_n4_n3_finisher.png", azimuth_deg=-15.0, elevation_deg=12.0, fill_ratio=0.86)


def build_badge_n2_finisher(samples: int = 80) -> dict:
    """12. N2 Aizome: Royal indigo curling Great Wave scroll wrapping a gleaming golden moon."""
    reset_scene(256, 256, samples=samples, exposure=0.10)
    build_medallion_base("enamel_cream", rim_key="metal_gold", scallops=24)

    indigo = mat("porcelain_indigo")
    deep_indigo = mat("porcelain_indigo_deep")
    sky = mat("porcelain_sky")
    white = mat("porcelain_white")
    gold = mat("metal_gold")

    # Gleaming brushed-gold full moon orb seated cleanly on upper-right of enamel dish
    add_sphere("Aizome_Moon", 0.28, gold, loc=(0.24, -0.21, 0.24), scale=(1.0, 0.55, 1.0))

    # Sweeping deep-indigo curling wave crest arc wrapping bottom & left!
    add_tube_curve(
        "Aizome_WaveMain",
        [
            (0.60, -0.26, -0.34),
            (0.22, -0.30, -0.48),
            (-0.28, -0.31, -0.36),
            (-0.54, -0.30, 0.04),
            (-0.36, -0.30, 0.44),
            (0.02, -0.29, 0.46),
            (0.14, -0.29, 0.24),
        ],
        radius=0.125,
        material=indigo,
        radii=[0.85, 1.25, 1.30, 1.15, 0.92, 0.68, 0.42],
    )
    # Inner lighter sky-blue & deep-indigo seigaiha accent wave ribbon
    add_tube_curve(
        "Aizome_WaveInner",
        [
            (0.50, -0.33, -0.42),
            (0.08, -0.35, -0.52),
            (-0.34, -0.35, -0.32),
            (-0.44, -0.34, 0.06),
            (-0.24, -0.33, 0.28),
        ],
        radius=0.072,
        material=sky,
        radii=[0.75, 1.15, 1.10, 0.85, 0.48],
    )
    add_tube_curve(
        "Aizome_WaveShadow",
        [(0.48, -0.22, -0.54), (0.0, -0.24, -0.62), (-0.42, -0.24, -0.46)],
        radius=0.095,
        material=deep_indigo,
    )
    # Snowy porcelain-white sea-spray foam pearls cresting off the wave curl!
    foam_locs = [
        (0.04, -0.34, 0.50, 0.09),
        (0.16, -0.34, 0.36, 0.08),
        (-0.14, -0.35, 0.52, 0.085),
        (0.24, -0.34, 0.20, 0.065),
        (-0.32, -0.35, 0.46, 0.07),
        (0.02, -0.36, 0.24, 0.06),
    ]
    for idx, (fx, fy, fz, fr) in enumerate(foam_locs):
        add_sphere(f"Aizome_Foam_{idx}", fr, white, loc=(fx, fy, fz))

    return frame_and_render(DRAWABLE_NODPI / "badge3d_n2_finisher.png", azimuth_deg=-15.0, elevation_deg=12.0, fill_ratio=0.86)


BADGE_BUILDERS = {
    "badge3d_first_hanko": build_badge_first_hanko,
    "badge3d_streak_3": build_badge_streak_3,
    "badge3d_streak_7": build_badge_streak_7,
    "badge3d_lookalike_sniper": build_badge_lookalike_sniper,
    "badge3d_sub_2s": build_badge_sub_2s,
    "badge3d_leech_tamer": build_badge_leech_tamer,
    "badge3d_hiragana_gate": build_badge_hiragana_gate,
    "badge3d_katakana_clear": build_badge_katakana_clear,
    "badge3d_mature_100": build_badge_mature_100,
    "badge3d_n5_finisher": build_badge_n5_finisher,
    "badge3d_n4_n3_finisher": build_badge_n4_n3_finisher,
    "badge3d_n2_finisher": build_badge_n2_finisher,
}
