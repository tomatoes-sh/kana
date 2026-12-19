"""Cat 1: Stylized 3D Studio App Icon Emblem (432x432 RGBA).

A thick beveled matte-porcelain cream mechanical keycap tile embossed with crisp
vermilion 'あ' + a quirky stylized chubby matte-blue penguin charm (long orange beak,
tiny dot eyes) peeking cleanly over the top corner, lit by crisp overhead studio light,
framed cleanly inside Android's central 66% adaptive-icon circular safe zone.
"""

from __future__ import annotations

import math
from pathlib import Path

import bmesh
import bpy
from mathutils import Euler, Vector

from studio_common import (
    FONT_MARU_BLACK,
    RES_DIR,
    _link_and_style,
    add_3d_glyph,
    add_beveled_cylinder,
    add_capsule,
    add_lathe,
    add_rounded_box,
    add_sphere,
    frame_and_render,
    hex_rgba,
    mat,
    reset_scene,
)


def _add_sculpted_keycap(
    name: str,
    base_w: float,
    top_w: float,
    depth: float,
    bevel: float,
    material: bpy.types.Material,
    loc=(0, 0, 0),
    rot_deg=(0, 0, 0),
) -> bpy.types.Object:
    """Create an authentic tapered Japanese PBT keycap block facing -Y (front top face at -depth/2)."""
    bm = bmesh.new()
    hb = base_w * 0.5
    ht = top_w * 0.5
    hd = depth * 0.5

    # Back base (+Y) is wider, front keycap face (-Y) tapers inward smoothly like a real tactile keycap!
    v_back = [
        bm.verts.new((-hb, hd, -hb)),
        bm.verts.new((hb, hd, -hb)),
        bm.verts.new((hb, hd, hb)),
        bm.verts.new((-hb, hd, hb)),
    ]
    v_front = [
        bm.verts.new((-ht, -hd, -ht)),
        bm.verts.new((ht, -hd, -ht)),
        bm.verts.new((ht, -hd, ht)),
        bm.verts.new((-ht, -hd, ht)),
    ]
    bm.faces.new(list(reversed(v_back)))
    bm.faces.new(v_front)
    for i in range(4):
        ni = (i + 1) % 4
        bm.faces.new((v_back[i], v_back[ni], v_front[ni], v_front[i]))

    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    bmesh.ops.bevel(
        bm,
        geom=list(bm.edges),
        offset=bevel,
        offset_type="OFFSET",
        segments=6,
        profile=0.55,
        affect="EDGES",
        clamp_overlap=True,
    )
    mesh = bpy.data.meshes.new(name)
    bm.to_mesh(mesh)
    bm.free()
    return _link_and_style(bpy.data.objects.new(name, mesh), material, loc, rot_deg)


def _add_overhead_hero_key(scene: bpy.types.Scene) -> None:
    """Add crisp overhead studio top-light specifically sculpting the keycap crown & penguin head."""
    ldata = bpy.data.lights.new(name="Studio_TopCrown", type="AREA")
    ldata.energy = 260.0
    ldata.color = hex_rgba("#FFFDF8")[:3]
    ldata.shape = "DISK"
    ldata.size = 2.6
    lobj = bpy.data.objects.new("Studio_TopCrown", ldata)
    scene.collection.objects.link(lobj)
    lobj.location = Vector((-0.6, -1.6, 5.2))
    lobj.rotation_euler = (Vector((0, 0, 0)) - lobj.location).to_track_quat("-Z", "Y").to_euler()


def build_koko_app_icon(out_path: Path | None = None, samples: int = 96) -> dict:
    """Build stylized cream porcelain 'あ' keycap + quirky chubby matte-blue penguin charm."""
    scene = reset_scene(res_x=432, res_y=432, samples=samples, exposure=0.10)
    _add_overhead_hero_key(scene)

    keycap_mat = mat("keycap_cream")
    keycap_base = mat("keycap_base_sand")
    vermilion = mat("lacquer_vermilion")
    gold = mat("metal_gold")
    p_blue = mat("vinyl_penguin_blue")
    p_deep = mat("vinyl_penguin_deep")
    p_belly = mat("vinyl_cream")
    beak_mat = mat("vinyl_beak_orange")
    eye_mat = mat("vinyl_eye")
    shine_mat = mat("vinyl_white_shine")
    blush_mat = mat("vinyl_blush")

    # ---- Unified Tilted Hero Assembly ----
    hero_root = bpy.data.objects.new("EmblemRoot", None)
    scene.collection.objects.link(hero_root)
    hero_root.location = Vector((0.0, 0.0, 0.0))
    hero_root.rotation_euler = Euler((math.radians(-6), math.radians(4), math.radians(-8)), "XYZ")

    # 1. Thick beveled matte-porcelain cream mechanical keycap tile (shifted slightly down-left so penguin crowns top-right!)
    kx, ky, kz = -0.10, 0.0, -0.14
    keycap = _add_sculpted_keycap(
        "Keycap_Body",
        base_w=1.42,
        top_w=1.18,
        depth=0.52,
        bevel=0.115,
        material=keycap_mat,
        loc=(kx, ky, kz),
    )
    keycap.parent = hero_root

    # Subtle stepped warm sand-porcelain underside collar lip for tactile mechanical keycap depth
    skirt = add_rounded_box(
        "Keycap_Skirt",
        (1.46, 0.14, 1.46),
        bevel=0.055,
        material=keycap_base,
        loc=(kx, ky + 0.24, kz),
        segments=4,
    )
    skirt.parent = hero_root

    # Delicate inlaid brushed-gold recessed hairline border framing the keycap top face
    trim_outer = add_rounded_box(
        "Keycap_GoldLine",
        (1.00, 0.035, 1.00),
        bevel=0.045,
        material=gold,
        loc=(kx, ky - 0.252, kz),
        segments=4,
    )
    trim_outer.parent = hero_root
    trim_inner = add_rounded_box(
        "Keycap_FacePad",
        (0.93, 0.038, 0.93),
        bevel=0.042,
        material=keycap_mat,
        loc=(kx, ky - 0.258, kz),
        segments=4,
    )
    trim_inner.parent = hero_root

    # Crisp bold embossed vermilion lacquer 'あ' centered proudly on the cream keycap face!
    glyph = add_3d_glyph(
        "Keycap_Glyph_A",
        "あ",
        material=vermilion,
        size=0.76,
        extrude=0.046,
        bevel=0.015,
        font_path=FONT_MARU_BLACK,
        loc=(kx, ky - 0.305, kz - 0.01),
        rot_deg=(90, 0, 0),
    )
    glyph.parent = hero_root

    # 2. Quirky Stylized Chubby Matte-Blue Penguin Charm perched playfully over the top-right corner!
    peng_root = bpy.data.objects.new("PenguinRoot", None)
    scene.collection.objects.link(peng_root)
    peng_root.parent = hero_root
    peng_root.location = Vector((0.36, 0.14, 0.72))
    peng_root.rotation_euler = Euler((math.radians(8), math.radians(-14), math.radians(14)), "XYZ")

    # Smooth 28-ring seamless chubby egg/pear designer-toy penguin silhouette (ZERO stacked sphere seams!)
    p_prof = []
    steps = 28
    for k in range(steps + 1):
        t = k / steps  # 0 bottom -> 1 crown
        ang = t * math.pi
        z = -0.46 * math.cos(ang)
        # Extra chubby plump lower cheeks/belly tapering gracefully to a soft round crown
        r = 0.42 * math.sin(ang) * (1.12 - 0.22 * t)
        if k == 0 or k == steps:
            r = 0.0
        p_prof.append((r, z))
    p_body = add_lathe("Penguin_Body", p_prof, p_blue, loc=(0, 0, 0), segments=52)
    p_body.scale = Vector((1.04, 0.92, 1.02))
    p_body.parent = peng_root

    # Quirky tiny sculpted top cowlick tuft on penguin's crown
    tuft = add_sphere("Penguin_Tuft", 0.095, p_deep, loc=(-0.03, -0.02, 0.45), rot_deg=(0, -24, 0), scale=(0.65, 0.65, 1.35))
    tuft.parent = peng_root

    # Smooth cream tummy/bib patch nestled seamlessly on front belly
    belly = add_sphere("Penguin_Belly", 0.34, p_belly, loc=(0.0, -0.16, -0.14), scale=(0.88, 0.66, 0.92))
    belly.parent = peng_root

    # Cute tiny glossy jet-black dot eyes (wide-set quirky Japanese vinyl charm spacing!) + tiny catchlight
    for side in (-1, 1):
        ex = side * 0.175
        ey = -0.340
        ez = 0.15
        eye = add_sphere(f"Penguin_Eye_{side}", 0.052, eye_mat, loc=(ex, ey, ez), scale=(0.95, 0.80, 1.05))
        eye.parent = peng_root
        dot = add_sphere(f"Penguin_EyeShine_{side}", 0.016, shine_mat, loc=(ex - 0.016, ey - 0.042, ez + 0.019))
        dot.parent = peng_root
        cheek = add_sphere(f"Penguin_Cheek_{side}", 0.068, blush_mat, loc=(side * 0.245, -0.295, 0.06), scale=(1.15, 0.42, 0.72))
        cheek.parent = peng_root

    # Signature quirky LONG tapered glossy tangerine-orange penguin beak pointing cheerfully forward!
    beak_prof = [
        (0.00, 0.00),
        (0.115, 0.03),
        (0.110, 0.12),
        (0.085, 0.26),
        (0.052, 0.40),
        (0.022, 0.48),
        (0.00, 0.50),
    ]
    # Rotate beak +98 around X so +Z tip points cleanly forward toward -Y with slight cheeky dip!
    beak = add_lathe("Penguin_Beak", beak_prof, beak_mat, loc=(0.0, -0.31, 0.065), rot_deg=(98, 0, -6), segments=36)
    beak.scale = Vector((1.05, 0.72, 1.0))
    beak.parent = peng_root

    # Cute chubby matte-blue flipper wings resting right over the top beveled rim of the keycap!
    wing_l = add_sphere("Penguin_WingL", 0.155, p_deep, loc=(-0.36, -0.22, -0.18), rot_deg=(28, 36, 26), scale=(0.55, 0.85, 1.48))
    wing_l.parent = peng_root
    wing_r = add_sphere("Penguin_WingR", 0.155, p_deep, loc=(0.39, -0.10, -0.14), rot_deg=(14, -38, -18), scale=(0.55, 0.82, 1.45))
    wing_r.parent = peng_root

    dest = out_path or (RES_DIR / "mipmap-xxxhdpi" / "ic_launcher_foreground.png")
    # Fill ratio 0.59 keeps every pixel of the keycap + penguin 100% inside the 66% Android safe circle!
    return frame_and_render(
        dest,
        azimuth_deg=-10.0,
        elevation_deg=16.0,
        fill_ratio=0.59,
        lens_mm=85.0,
    )


if __name__ == "__main__":
    print(build_koko_app_icon())
