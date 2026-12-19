"""Cat 16: 10 Sculpted 3D Rank & Mastery Tier Tokens (220x220 RGBA in res/drawable-nodpi/).

Mastery L0-L5 progression:
  1. rank3d_l0_seed.png      - Ceramic stoneware seed pebble
  2. rank3d_l1_sprout.png    - Glossy matcha twin-leaf sprout on ceramic soil pebble
  3. rank3d_l2_wood.png      - Polished hinoki wooden octagon token
  4. rank3d_l3_ceramic.png   - Indigo-glazed porcelain token with white crest
  5. rank3d_l4_gold.png      - Kintsugi 24K gold-veined stoneware medallion
  6. rank3d_l5_jade.png      - Luminous translucent imperial jade magatama seal

JLPT Track Emblems:
  7. rank3d_track_n5.png     - Wakaba leaf badge
  8. rank3d_track_n4.png     - Sora sky cloud crest
  9. rank3d_track_n3.png     - Momiji crimson maple crest
 10. rank3d_track_n2.png     - Aizome indigo wave crest
"""

from __future__ import annotations

import math

import bmesh
import bpy
from mathutils import Vector

from studio_common import (
    DRAWABLE_NODPI,
    add_beveled_cylinder,
    add_capsule,
    add_extruded_poly,
    add_lathe,
    add_rounded_box,
    add_smooth_extruded_shape,
    add_sphere,
    add_torus,
    add_tube_curve,
    frame_and_render,
    mat,
    reset_scene,
)


def build_rank_l0_seed(samples: int = 80) -> dict:
    """L0: Velvety smooth sculpted ceramic stoneware seed pebble with subtle botanical ridge & warm glazed cap."""
    reset_scene(220, 220, samples=samples, exposure=0.10)

    clay = mat("clay_seed")
    terra = mat("clay_terracotta")
    cream = mat("porcelain_warm")
    matcha = mat("enamel_matcha")

    # High-resolution 28-ring smooth organic teardrop stoneware seed pebble (zero faceting!)
    prof = []
    steps = 28
    for k in range(steps + 1):
        t = k / steps  # 0 at bottom, 1 at pointed top
        ang = t * math.pi
        z = -0.82 * math.cos(ang)
        # Plump bottom belly tapering smoothly to a gentle rounded botanical seed tip
        r = 0.72 * math.sin(ang) * (1.0 - 0.32 * (t ** 1.35))
        if k == 0 or k == steps:
            r = 0.0
        prof.append((r, z))
    seed = add_lathe("Seed_Body", prof, clay, loc=(0, 0, 0), rot_deg=(6, -10, 0), segments=56)
    seed.scale = Vector((1.0, 0.84, 1.0))

    # Warm glazed stoneware base cradle ring & subtle curved organic seed contour highlight
    add_sphere("Seed_CapBase", 0.54, terra, loc=(0.04, 0.02, -0.52), rot_deg=(6, -10, 0), scale=(1.08, 0.90, 0.56))
    # Subtle curved botanical groove hugging the smooth belly + tiny emerging matcha germination dot!
    add_tube_curve(
        "Seed_Groove",
        [(-0.08, -0.53, -0.44), (-0.18, -0.59, -0.06), (-0.12, -0.50, 0.36), (0.04, -0.32, 0.66)],
        radius=0.036,
        material=terra,
        radii=[0.5, 1.0, 0.9, 0.45],
    )
    add_sphere("Seed_CreamPearl", 0.11, cream, loc=(0.14, -0.54, -0.18), scale=(0.95, 0.55, 1.25))
    add_sphere("Seed_BudHint", 0.095, matcha, loc=(0.15, -0.12, 0.80), rot_deg=(0, -18, 0), scale=(0.75, 0.75, 1.35))

    return frame_and_render(DRAWABLE_NODPI / "rank3d_l0_seed.png", azimuth_deg=-18.0, elevation_deg=14.0, fill_ratio=0.84)


def build_rank_l1_sprout(samples: int = 80) -> dict:
    """L1: Glossy glazed matcha twin pointed leaves curling up from a cute miniature ceramic terracotta cup."""
    reset_scene(220, 220, samples=samples, exposure=0.10)

    terra = mat("clay_terracotta")
    soil = mat("wood_walnut")
    matcha = mat("enamel_matcha")
    lime = mat("enamel_lime")
    cream = mat("porcelain_warm")

    # Adorable rounded Japanese miniature ceramic pot dish + glazed warm cream lip + rich soil mound
    pot_prof = [
        (0.00, -0.78),
        (0.36, -0.76),
        (0.54, -0.62),
        (0.60, -0.42),
        (0.56, -0.30),
        (0.48, -0.30),
    ]
    add_lathe("Sprout_Pot", pot_prof, terra, loc=(0, 0, 0), segments=48)
    add_torus("Sprout_PotRim", 0.54, 0.068, cream, loc=(0, 0, -0.32), major_seg=48, minor_seg=18)
    add_sphere("Sprout_Soil", 0.48, soil, loc=(0, 0, -0.32), scale=(1.0, 1.0, 0.34))

    # Graceful curved glossy matcha stem
    add_tube_curve(
        "Sprout_Stem",
        [(0.0, 0.0, -0.26), (-0.04, -0.02, 0.04), (0.00, -0.02, 0.36)],
        radius=0.088,
        material=matcha,
        radii=[1.15, 0.92, 0.80],
    )

    # Sculpted pointed ceramic leaf silhouette via smooth curved teardrop profile!
    def leaf_pts(scale_x=1.0, scale_y=1.0):
        raw = [
            (0.00, 0.00),
            (0.24, 0.22),
            (0.56, 0.26),
            (0.84, 0.08),
            (0.96, -0.08),
            (0.68, -0.26),
            (0.30, -0.24),
        ]
        return [(x * scale_x, y * scale_y) for x, y in raw]

    add_smooth_extruded_shape("Sprout_LeafL", leaf_pts(-0.92, 0.92), 0.14, 0.065, matcha, loc=(-0.02, -0.03, 0.36), rot_deg=(76, 18, 10))
    add_smooth_extruded_shape("Sprout_LeafR", leaf_pts(0.84, 0.84), 0.14, 0.062, lime, loc=(0.02, -0.05, 0.42), rot_deg=(78, -24, -10))
    # Crisp glossy dewdrop pearl on right leaf
    add_sphere("Sprout_Dew", 0.085, cream, loc=(0.44, -0.18, 0.56))

    return frame_and_render(DRAWABLE_NODPI / "rank3d_l1_sprout.png", azimuth_deg=-16.0, elevation_deg=16.0, fill_ratio=0.86)


def build_rank_l2_wood(samples: int = 80) -> dict:
    """L2: Polished hinoki wooden octagon token with carved recessed frame & brass center diamond."""
    reset_scene(220, 220, samples=samples, exposure=0.10)

    hinoki = mat("wood_hinoki")
    walnut = mat("wood_walnut")
    brass = mat("metal_brass")

    # Chunky beveled 8-sided hinoki wooden octagon medallion facing -Y
    add_beveled_cylinder("Wood_OctOuter", 0.98, 0.32, 0.085, hinoki, loc=(0, 0.02, 0), rot_deg=(90, 22.5, 0), verts=8, segments=4)
    # Recessed walnut inner octagon border
    add_beveled_cylinder("Wood_OctBorder", 0.78, 0.12, 0.035, walnut, loc=(0, -0.11, 0), rot_deg=(90, 22.5, 0), verts=8, segments=3)
    # Raised central hinoki inner pad
    add_beveled_cylinder("Wood_OctInner", 0.68, 0.12, 0.035, hinoki, loc=(0, -0.135, 0), rot_deg=(90, 22.5, 0), verts=8, segments=3)
    # Carved warm walnut + brushed-brass diamond crest in center
    add_beveled_cylinder("Wood_CrestOuter", 0.40, 0.10, 0.03, walnut, loc=(0, -0.185, 0), rot_deg=(90, 0, 0), verts=4, segments=3)
    add_beveled_cylinder("Wood_CrestGold", 0.24, 0.10, 0.028, brass, loc=(0, -0.225, 0), rot_deg=(90, 0, 0), verts=4, segments=3)

    return frame_and_render(DRAWABLE_NODPI / "rank3d_l2_wood.png", azimuth_deg=-20.0, elevation_deg=14.0, fill_ratio=0.86)


def build_rank_l3_ceramic(samples: int = 80) -> dict:
    """L3: Deep indigo-glazed porcelain token with crisp white porcelain rim & floral mon crest."""
    reset_scene(220, 220, samples=samples, exposure=0.10)

    indigo = mat("porcelain_indigo")
    white = mat("porcelain_white")
    sky = mat("porcelain_sky")

    # Plump pillowy glazed indigo porcelain disc
    add_beveled_cylinder("Cer_Body", 0.96, 0.30, 0.11, indigo, loc=(0, 0.02, 0), rot_deg=(90, 0, 0), verts=64, segments=5)
    # Crisp glazed white porcelain raised outer bezel ring
    add_torus("Cer_WhiteRim", 0.84, 0.068, white, loc=(0, -0.11, 0), rot_deg=(90, 0, 0), major_seg=64, minor_seg=20)
    # Delicate sky-blue inner wave ring
    add_torus("Cer_SkyRing", 0.68, 0.026, sky, loc=(0, -0.14, 0), rot_deg=(90, 0, 0), major_seg=56, minor_seg=14)

    # Raised glazed white ceramic 5-petal sakura/plum blossom mon crest at center!
    for i in range(5):
        ang = math.radians(90 + i * 72)
        px = math.cos(ang) * 0.27
        pz = math.sin(ang) * 0.27
        add_sphere(f"Cer_Petal_{i}", 0.18, white, loc=(px, -0.17, pz), scale=(1.0, 0.55, 1.0))
    add_sphere("Cer_Center", 0.14, sky, loc=(0, -0.20, 0), scale=(1.0, 0.62, 1.0))

    return frame_and_render(DRAWABLE_NODPI / "rank3d_l3_ceramic.png", azimuth_deg=-18.0, elevation_deg=14.0, fill_ratio=0.86)


def build_rank_l4_gold(samples: int = 80) -> dict:
    """L4: Kintsugi 24K gold-veined dark stoneware medallion with thick brushed-gold bezel rim."""
    reset_scene(220, 220, samples=samples, exposure=0.10)

    stone = mat("stone_kintsugi")
    cream = mat("porcelain_warm")
    gold = mat("metal_kintsugi")

    # Thick gleaming brushed-gold outer rim housing
    add_beveled_cylinder("Kint_RimBack", 1.00, 0.30, 0.08, gold, loc=(0, 0.04, 0), rot_deg=(90, 0, 0), verts=64)
    add_torus("Kint_FrontLip", 0.93, 0.082, gold, loc=(0, -0.10, 0), rot_deg=(90, 0, 0), major_seg=64, minor_seg=22)

    # Dark stoneware ceramic center disc + warm ivory ceramic upper-right repaired fragment
    add_beveled_cylinder("Kint_Stone", 0.87, 0.22, 0.04, stone, loc=(0, -0.05, 0), rot_deg=(90, 0, 0), verts=64)
    # Contrasting warm porcelain fragment wedge in upper-right quadrant (classic kintsugi mended bowl!)
    wedge_pts = [
        (0.06, 0.08),
        (0.76, 0.14),
        (0.68, 0.50),
        (0.42, 0.72),
        (0.08, 0.80),
        (-0.04, 0.44),
    ]
    add_extruded_poly("Kint_IvoryShard", wedge_pts, 0.10, 0.025, cream, loc=(0, -0.125, 0), rot_deg=(90, 0, 0))

    # Raised organic gleaming 24K liquid-gold kintsugi fracture veins crossing the medallion!
    veins = [
        [(-0.82, -0.175, -0.22), (-0.34, -0.185, -0.08), (0.04, -0.195, 0.08), (0.44, -0.19, 0.12), (0.84, -0.175, 0.16)],
        [(0.04, -0.195, 0.08), (-0.04, -0.195, 0.44), (0.08, -0.18, 0.84)],
        [(-0.34, -0.185, -0.08), (-0.22, -0.19, -0.44), (-0.08, -0.175, -0.82)],
        [(0.04, -0.195, 0.08), (0.28, -0.188, -0.28), (0.58, -0.175, -0.60)],
    ]
    for idx, pts in enumerate(veins):
        add_tube_curve(f"Kint_Vein_{idx}", pts, radius=0.056 if idx < 2 else 0.042, material=gold)

    # Central gleaming gold kintsugi pool knot at the main intersection
    add_sphere("Kint_Pool", 0.135, gold, loc=(0.04, -0.195, 0.08), scale=(1.15, 0.55, 1.0))

    return frame_and_render(DRAWABLE_NODPI / "rank3d_l4_gold.png", azimuth_deg=-18.0, elevation_deg=14.0, fill_ratio=0.86)


def build_rank_l5_jade(samples: int = 96) -> dict:
    """L5: Seamless luminous translucent imperial jade magatama seal with gold eyelet & crimson silk cord."""
    reset_scene(220, 220, samples=samples, exposure=0.12)

    jade = mat("jade_luminous")
    gold = mat("metal_gold")
    vermilion = mat("lacquer_vermilion")
    charcoal = mat("lacquer_charcoal")

    # Seamless single-stone sacred Japanese Magatama carved from a smooth 2D comma silhouette!
    # Head centered around (0.08, 0.38), sweeping around left belly and curling smoothly into tapered lower tail!
    mag_xy = [
        (0.18, 0.82),
        (-0.24, 0.78),
        (-0.62, 0.46),
        (-0.74, -0.04),
        (-0.56, -0.58),
        (-0.08, -0.86),
        (0.42, -0.74),
        (0.62, -0.38),
        (0.48, -0.18),
        (0.24, -0.34),
        (-0.08, -0.38),
        (-0.24, -0.12),
        (-0.14, 0.10),
        (0.18, 0.08),
        (0.46, 0.28),
        (0.46, 0.62),
    ]
    add_smooth_extruded_shape("Jade_Magatama", mag_xy, thickness=0.28, bevel=0.165, material=jade, loc=(0, 0, 0), rot_deg=(90, 0, 0), resolution=24, bevel_res=8)

    # Crisp gold-lined sacred perforation hole cleanly centered in the plump magatama head!
    hx, hz = 0.04, 0.44
    add_beveled_cylinder("Jade_HoleDark", 0.12, 0.66, 0.015, charcoal, loc=(hx, 0.0, hz), rot_deg=(90, 0, 0), verts=36)
    add_torus("Jade_HoleRimF", 0.145, 0.045, gold, loc=(hx, -0.29, hz), rot_deg=(90, 0, 0), major_seg=36, minor_seg=14)
    add_torus("Jade_HoleRimB", 0.145, 0.045, gold, loc=(hx, 0.29, hz), rot_deg=(90, 0, 0), major_seg=36, minor_seg=14)

    # Braided crimson silk cord & brushed gold charm bead looping gracefully out of the top eyelet!
    add_tube_curve(
        "Jade_CordLoop",
        [(hx, -0.24, hz), (0.28, -0.18, 0.78), (0.48, 0.0, 0.96), (0.26, 0.18, 0.78), (hx, 0.24, hz)],
        radius=0.042,
        material=vermilion,
        cyclic=True,
    )
    add_sphere("Jade_GoldBead", 0.105, gold, loc=(0.30, -0.04, 0.80))

    return frame_and_render(DRAWABLE_NODPI / "rank3d_l5_jade.png", azimuth_deg=-15.0, elevation_deg=12.0, fill_ratio=0.86)


def build_rank_track_n5(samples: int = 80) -> dict:
    """Track N5: Freestanding sculpted Wakaba fresh-leaf chevron badge with brushed-gold rim."""
    reset_scene(220, 220, samples=samples, exposure=0.10)

    matcha = mat("enamel_matcha")
    lime = mat("enamel_lime")
    gold = mat("metal_gold")

    outer = [
        (0.00, -0.84),
        (0.84, -0.20),
        (0.84, 0.84),
        (0.00, 0.28),
        (-0.84, 0.84),
        (-0.84, -0.20),
    ]
    left_half = [(-0.04, -0.68), (-0.04, 0.16), (-0.70, 0.66), (-0.70, -0.14)]
    right_half = [(0.04, -0.68), (0.70, -0.14), (0.70, 0.66), (0.04, 0.16)]

    add_extruded_poly("N5_GoldFrame", outer, 0.26, 0.075, gold, loc=(0, 0.02, 0), rot_deg=(90, 0, 0))
    add_extruded_poly("N5_LeftLeaf", left_half, 0.24, 0.068, matcha, loc=(0, -0.09, 0), rot_deg=(90, 0, 0))
    add_extruded_poly("N5_RightLeaf", right_half, 0.24, 0.068, lime, loc=(0, -0.09, 0), rot_deg=(90, 0, 0))
    add_capsule("N5_Spine", 0.048, 0.86, gold, loc=(0, -0.14, -0.24))

    return frame_and_render(DRAWABLE_NODPI / "rank3d_track_n5.png", azimuth_deg=-18.0, elevation_deg=14.0, fill_ratio=0.86)


def build_rank_track_n4(samples: int = 80) -> dict:
    """Track N4: Sculpted Sora sky auspicious Japanese cloud crest with gleaming gold sun halo & zuiun curls."""
    reset_scene(220, 220, samples=samples, exposure=0.10)

    sky = mat("porcelain_sky")
    white = mat("porcelain_white")
    gold = mat("metal_gold")
    indigo = mat("porcelain_indigo")

    # Gleaming brushed-gold auspicious sun crest behind the cloud
    add_beveled_cylinder("N4_SunDisc", 0.66, 0.14, 0.05, gold, loc=(0.16, 0.12, 0.26), rot_deg=(90, 0, 0), verts=56)
    add_torus("N4_SunHalo", 0.76, 0.048, gold, loc=(0.16, 0.10, 0.26), rot_deg=(90, 0, 0), major_seg=56, minor_seg=14)

    # Crisp sculpted Sora sky-blue & snowy porcelain-white Japanese cloud puffs
    puffs = [
        (-0.56, -0.04, -0.14, 0.34, sky),
        (-0.14, -0.08, 0.08, 0.44, white),
        (0.32, -0.06, -0.04, 0.38, sky),
        (0.62, -0.03, -0.18, 0.28, white),
        (-0.26, -0.09, -0.22, 0.33, white),
        (0.18, -0.09, -0.22, 0.33, white),
    ]
    for idx, (cx, cy, cz, cr, cm) in enumerate(puffs):
        add_sphere(f"N4_Puff_{idx}", cr, cm, loc=(cx, cy, cz), scale=(1.12, 0.64, 0.94))

    # Crisp stylized Japanese zuiun cloud swirl trim curving proudly along bottom in indigo & gold!
    add_tube_curve(
        "N4_CloudScroll",
        [(-0.78, -0.32, -0.12), (-0.72, -0.34, -0.32), (-0.28, -0.36, -0.44), (0.28, -0.36, -0.44), (0.72, -0.34, -0.32), (0.78, -0.32, -0.14)],
        radius=0.056,
        material=indigo,
    )
    add_tube_curve(
        "N4_GoldTrim",
        [(-0.62, -0.37, -0.34), (0.0, -0.39, -0.48), (0.62, -0.37, -0.34)],
        radius=0.028,
        material=gold,
    )

    return frame_and_render(DRAWABLE_NODPI / "rank3d_track_n4.png", azimuth_deg=-16.0, elevation_deg=14.0, fill_ratio=0.86)


def build_rank_track_n3(samples: int = 80) -> dict:
    """Track N3: Sculpted freestanding Momiji crimson Japanese maple crest with beveled gold rim & raised gold veins."""
    reset_scene(220, 220, samples=samples, exposure=0.10)

    crimson = mat("lacquer_crimson")
    vermilion = mat("lacquer_vermilion")
    gold = mat("metal_gold")

    raw = [
        (0.00, -0.60),
        (0.13, -0.40),
        (0.50, -0.45),
        (0.34, -0.20),
        (0.84, -0.06),
        (0.48, 0.10),
        (0.68, 0.46),
        (0.28, 0.34),
        (0.18, 0.74),
        (0.00, 0.94),
        (-0.18, 0.74),
        (-0.28, 0.34),
        (-0.68, 0.46),
        (-0.48, 0.10),
        (-0.84, -0.06),
        (-0.34, -0.20),
        (-0.50, -0.45),
        (-0.13, -0.40),
    ]
    gold_pts = [(x * 1.07, y * 1.07) for x, y in raw]
    add_extruded_poly("N3_GoldRim", gold_pts, 0.22, 0.055, gold, loc=(0, 0.03, 0), rot_deg=(90, 0, 0))
    add_extruded_poly("N3_MapleBody", raw, 0.22, 0.06, crimson, loc=(0, -0.07, 0), rot_deg=(90, 0, 0))

    # Gleaming 24K gold radiating cloisonne veins seated cleanly proud of front face (y = -0.245)!
    for idx, (vx, vz) in enumerate([(0, 0.72), (0.48, 0.35), (-0.48, 0.35), (0.60, -0.05), (-0.60, -0.05)]):
        add_tube_curve(f"N3_Vein_{idx}", [(0.0, -0.242, -0.28), (vx * 0.5, -0.252, -0.28 + (vz + 0.28) * 0.5), (vx, -0.240, vz)], 0.030, gold)
    add_tube_curve("N3_Stem", [(0.0, -0.05, -0.52), (-0.08, -0.05, -0.78), (-0.20, -0.04, -0.90)], 0.048, gold)
    add_sphere("N3_Hub", 0.085, gold, loc=(0, -0.255, -0.28), scale=(1.0, 0.65, 1.0))

    return frame_and_render(DRAWABLE_NODPI / "rank3d_track_n3.png", azimuth_deg=-18.0, elevation_deg=14.0, fill_ratio=0.86)


def build_rank_track_n2(samples: int = 80) -> dict:
    """Track N2: Sculpted Aizome indigo wave crest framed in a gleaming circular gold mon ring."""
    reset_scene(220, 220, samples=samples, exposure=0.10)

    indigo = mat("porcelain_indigo")
    deep_indigo = mat("porcelain_indigo_deep")
    sky = mat("porcelain_sky")
    white = mat("porcelain_white")
    gold = mat("metal_gold")

    # Gleaming circular gold kamon (Japanese heraldic crest) outer ring
    add_torus("N2_MonRing", 0.90, 0.11, gold, loc=(0, 0.0, 0), rot_deg=(90, 0, 0), major_seg=64, minor_seg=22)
    # Recessed deep indigo ceramic background disc inside crest
    add_beveled_cylinder("N2_BackDisc", 0.84, 0.14, 0.03, deep_indigo, loc=(0, 0.05, 0), rot_deg=(90, 0, 0), verts=64)

    # Bold sweeping royal indigo wave crest curling dynamically inside the ring
    add_tube_curve(
        "N2_WaveBody",
        [
            (0.68, -0.08, -0.34),
            (0.24, -0.13, -0.52),
            (-0.34, -0.14, -0.38),
            (-0.62, -0.13, 0.06),
            (-0.42, -0.12, 0.50),
            (0.06, -0.12, 0.54),
            (0.26, -0.12, 0.24),
        ],
        radius=0.155,
        material=indigo,
        radii=[0.85, 1.25, 1.32, 1.15, 0.95, 0.72, 0.45],
    )
    add_tube_curve(
        "N2_WaveAccent",
        [(0.58, -0.18, -0.44), (0.08, -0.20, -0.58), (-0.42, -0.19, -0.32), (-0.50, -0.17, 0.10)],
        radius=0.075,
        material=sky,
    )
    # Snowy porcelain-white breaking wave curl foam droplets
    for idx, (fx, fy, fz, fr) in enumerate([
        (0.10, -0.18, 0.58, 0.115),
        (0.28, -0.18, 0.42, 0.105),
        (-0.14, -0.19, 0.60, 0.10),
        (0.36, -0.18, 0.22, 0.085),
        (0.12, -0.20, 0.26, 0.075),
    ]):
        add_sphere(f"N2_Foam_{idx}", fr, white, loc=(fx, fy, fz))
    # Tiny golden moon bead resting in the open curve on the right
    add_sphere("N2_GoldOrb", 0.14, gold, loc=(0.42, -0.12, -0.02), scale=(1.0, 0.65, 1.0))

    return frame_and_render(DRAWABLE_NODPI / "rank3d_track_n2.png", azimuth_deg=-16.0, elevation_deg=14.0, fill_ratio=0.86)


RANK_BUILDERS = {
    "rank3d_l0_seed": build_rank_l0_seed,
    "rank3d_l1_sprout": build_rank_l1_sprout,
    "rank3d_l2_wood": build_rank_l2_wood,
    "rank3d_l3_ceramic": build_rank_l3_ceramic,
    "rank3d_l4_gold": build_rank_l4_gold,
    "rank3d_l5_jade": build_rank_l5_jade,
    "rank3d_track_n5": build_rank_track_n5,
    "rank3d_track_n4": build_rank_track_n4,
    "rank3d_track_n3": build_rank_track_n3,
    "rank3d_track_n2": build_rank_track_n2,
}
