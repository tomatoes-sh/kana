"""Cat 24: Native Blender 5.3.1 EEVEE 3D Celebration Video Loops (H.264 MP4).

Renders two crisp 3-second seamless 24fps (72-frame) 854x480 H.264 MP4 loops directly
to app/src/main/assets/videos/:
  1. celebrate_koko.mp4 - Playful 3D gachapon capsule popping open with a bouncing
                          golden '済' Hanko seal & orbiting 3D enamel stars over
                          a solid flat medium-blue (#4A78D6) studio backdrop.
  2. celebrate_cast.mp4 - Festive 3D gachapon capsule popping open with a bouncing
                          golden 'あ' Hanko seal, quirky matte-blue penguin charm,
                          vermilion mini-Torii & orbiting 3D enamel stars over
                          a solid flat sage (#6FA35B) studio backdrop.
"""

from __future__ import annotations

import math
import time
from pathlib import Path

import bmesh
import bpy
from mathutils import Euler, Vector

from studio_common import (
    FONT_KAKU_BOLD,
    FONT_MARU_BLACK,
    REPO_ROOT,
    _link_and_style,
    add_3d_glyph,
    add_beveled_cylinder,
    add_extruded_poly,
    add_lathe,
    add_rounded_box,
    add_sphere,
    add_torus,
    add_tube_curve,
    clear_scene_safely,
    hex_rgba,
    mat,
)

VIDEOS_DIR = REPO_ROOT / "app" / "src" / "main" / "assets" / "videos"


def _add_hemisphere(
    name: str,
    radius: float,
    material: bpy.types.Material,
    upper: bool = True,
    loc=(0, 0, 0),
    segments: int = 48,
    rings: int = 20,
) -> bpy.types.Object:
    """Smooth rounded-lip gachapon capsule half-shell (upper or lower hemisphere)."""
    prof = []
    if upper:
        # Slight inner thickened lip + smooth upper dome
        prof.append((radius * 0.90, 0.0))
        prof.append((radius, 0.0))
        for k in range(1, rings + 1):
            ang = (math.pi * 0.5) * (k / rings)
            r = radius * math.cos(ang)
            z = radius * 1.06 * math.sin(ang)
            prof.append((0.0 if k == rings else r, z))
    else:
        for k in range(0, rings + 1):
            ang = -math.pi * 0.5 + (math.pi * 0.5) * (k / rings)
            r = radius * math.cos(ang)
            z = radius * 1.06 * math.sin(ang)
            prof.append((0.0 if k == 0 else r, z))
        prof.append((radius * 0.90, 0.0))
    return add_lathe(name, prof, material, loc=loc, segments=segments, cap_bottom=False, cap_top=False)


def _star_points(n: int = 5, r_outer: float = 0.28, r_inner: float = 0.13):
    pts = []
    for i in range(n * 2):
        r = r_outer if (i % 2 == 0) else r_inner
        ang = math.radians(90.0 + i * (180.0 / n))
        pts.append((r * math.cos(ang), r * math.sin(ang)))
    return pts


def _setup_eevee_video_scene(
    out_path: Path,
    backdrop_hex: str,
    res_x: int = 854,
    res_y: int = 480,
    fps: int = 24,
    frames: int = 72,
) -> bpy.types.Scene:
    """Configure Blender 5.3.1 EEVEE + FFMPEG H.264 MP4 + flat studio camera-ray backdrop."""
    clear_scene_safely()
    scene = bpy.context.scene

    # Engine: fast local EEVEE
    for eng in ("BLENDER_EEVEE", "BLENDER_EEVEE_NEXT"):
        try:
            scene.render.engine = eng
            break
        except TypeError:
            continue

    if hasattr(scene, "eevee"):
        if hasattr(scene.eevee, "taa_render_samples"):
            scene.eevee.taa_render_samples = 24
        if hasattr(scene.eevee, "use_shadows"):
            scene.eevee.use_shadows = True

    scene.render.resolution_x = res_x
    scene.render.resolution_y = res_y
    scene.render.resolution_percentage = 100
    scene.render.fps = fps
    scene.frame_start = 1
    scene.frame_end = frames
    scene.frame_current = 1
    scene.render.film_transparent = False
    scene.render.use_file_extension = False

    # Color management: crisp vibrant Standard or AgX
    for vt in ("AgX", "Standard"):
        try:
            scene.view_settings.view_transform = vt
            break
        except TypeError:
            continue
    for lk in ("AgX - Medium High Contrast", "None"):
        try:
            scene.view_settings.look = lk
            break
        except TypeError:
            continue
    scene.view_settings.exposure = 0.05

    # FFMPEG H.264 MP4 output (Blender 5.x media_type + file_format safe)
    img_s = scene.render.image_settings
    if hasattr(img_s, "media_type"):
        try:
            img_s.media_type = "VIDEO"
        except Exception:
            pass
    try:
        img_s.file_format = "FFMPEG"
    except Exception:
        pass
    img_s.color_mode = "RGB"

    ff = scene.render.ffmpeg
    ff.format = "MPEG4"
    ff.codec = "H264"
    ff.constant_rate_factor = "MEDIUM"
    ff.ffmpeg_preset = "GOOD"
    ff.gopsize = 12
    ff.audio_codec = "NONE"

    out_path.parent.mkdir(parents=True, exist_ok=True)
    scene.render.filepath = str(out_path)

    # World: flat solid studio backdrop for Camera rays, warm neutral studio reflection for 3D objects!
    world = bpy.data.worlds.new("VideoWorld")
    scene.world = world
    world.use_nodes = True
    nt = world.node_tree
    nt.nodes.clear()

    out = nt.nodes.new("ShaderNodeOutputWorld")
    lp = nt.nodes.new("ShaderNodeLightPath")
    mix = nt.nodes.new("ShaderNodeMixShader")
    bg_cam = nt.nodes.new("ShaderNodeBackground")
    bg_env = nt.nodes.new("ShaderNodeBackground")

    # Slight luminance lift compensates AgX roll-off so backdrop reads crisp & clean!
    bg_cam.inputs["Color"].default_value = hex_rgba(backdrop_hex)
    bg_cam.inputs["Strength"].default_value = 1.15
    bg_env.inputs["Color"].default_value = hex_rgba("#FFF7EC")
    bg_env.inputs["Strength"].default_value = 0.72

    nt.links.new(lp.outputs["Is Camera Ray"], mix.inputs["Fac"])
    nt.links.new(bg_env.outputs["Background"], mix.inputs[1])
    nt.links.new(bg_cam.outputs["Background"], mix.inputs[2])
    nt.links.new(mix.outputs["Shader"], out.inputs["Surface"])

    # Studio 3-point lights (crisp overhead key + warm front fill + bright rim)
    def add_light(name, loc, target, energy, color_hex, size):
        ld = bpy.data.lights.new(name=name, type="AREA")
        ld.energy = energy
        ld.color = hex_rgba(color_hex)[:3]
        ld.shape = "DISK"
        ld.size = size
        lo = bpy.data.objects.new(name, ld)
        scene.collection.objects.link(lo)
        lo.location = Vector(loc)
        lo.rotation_euler = (Vector(target) - Vector(loc)).to_track_quat("-Z", "Y").to_euler()

    add_light("Vid_Key", (-3.2, -4.6, 5.2), (0, 0, 0.3), 480.0, "#FFF6E8", 3.6)
    add_light("Vid_Fill", (4.4, -3.6, 2.4), (0, 0, 0.2), 200.0, "#ECF4FF", 4.5)
    add_light("Vid_Rim", (0.8, 4.6, 4.8), (0, 0, 0.4), 340.0, "#FFFFFF", 4.0)
    add_light("Vid_Bounce", (0.0, -2.0, -4.0), (0, 0, 0.0), 95.0, "#FFF2DF", 5.0)

    # Framing camera (16:9 widescreen hero shot with generous studio margin for popped lid & orbiting stars!)
    cam_d = bpy.data.cameras.new("VidCam")
    cam_d.lens = 48.0
    cam_o = bpy.data.objects.new("VidCam", cam_d)
    scene.collection.objects.link(cam_o)
    cam_o.location = Vector((0.0, -8.8, 1.65))
    cam_o.rotation_euler = (Vector((0.0, 0.0, 0.25)) - cam_o.location).to_track_quat("-Z", "Y").to_euler()
    scene.camera = cam_o
    return scene


def _build_hanko_seal_root(
    scene: bpy.types.Scene,
    glyph_text: str,
    accent_mat: bpy.types.Material,
    font_path: Path,
) -> bpy.types.Object:
    """Sculpted gleaming 24K gold & lacquer celebratory Hanko seal coin facing camera."""
    root = bpy.data.objects.new("HankoSealRoot", None)
    scene.collection.objects.link(root)

    gold = mat("metal_gold")
    cream = mat("porcelain_warm")

    parts = [
        add_beveled_cylinder("Seal_GoldBody", 0.56, 0.22, 0.055, gold, loc=(0, 0, 0), rot_deg=(90, 0, 0), verts=56),
        add_torus("Seal_GoldRimF", 0.52, 0.055, gold, loc=(0, -0.09, 0), rot_deg=(90, 0, 0), major_seg=56, minor_seg=18),
        add_torus("Seal_GoldRimB", 0.52, 0.055, gold, loc=(0, 0.09, 0), rot_deg=(90, 0, 0), major_seg=56, minor_seg=18),
        add_beveled_cylinder("Seal_FaceF", 0.48, 0.04, 0.015, accent_mat, loc=(0, -0.105, 0), rot_deg=(90, 0, 0), verts=56),
        add_beveled_cylinder("Seal_FaceB", 0.48, 0.04, 0.015, accent_mat, loc=(0, 0.105, 0), rot_deg=(90, 0, 0), verts=56),
        add_3d_glyph("Seal_GlyphF", glyph_text, cream, size=0.52, extrude=0.032, bevel=0.010, font_path=font_path, loc=(0, -0.135, -0.01), rot_deg=(90, 0, 0)),
        add_3d_glyph("Seal_GlyphB", glyph_text, cream, size=0.52, extrude=0.032, bevel=0.010, font_path=font_path, loc=(0, 0.135, -0.01), rot_deg=(90, 0, 180)),
    ]
    for p in parts:
        p.parent = root
    return root


def _build_mini_penguin(scene: bpy.types.Scene) -> bpy.types.Object:
    """Cute miniature chubby matte-blue penguin charm for cast celebration loop."""
    root = bpy.data.objects.new("CastPenguinRoot", None)
    scene.collection.objects.link(root)

    p_blue = mat("vinyl_penguin_blue")
    p_deep = mat("vinyl_penguin_deep")
    belly = mat("vinyl_cream")
    beak_m = mat("vinyl_beak_orange")
    eye_m = mat("vinyl_eye")

    prof = []
    for k in range(21):
        t = k / 20.0
        ang = t * math.pi
        z = -0.34 * math.cos(ang)
        r = 0.30 * math.sin(ang) * (1.12 - 0.20 * t)
        prof.append((0.0 if k in (0, 20) else r, z))

    parts = [
        add_lathe("MiniPeng_Body", prof, p_blue, loc=(0, 0, 0), segments=32),
        add_sphere("MiniPeng_Belly", 0.24, belly, loc=(0, -0.12, -0.09), scale=(0.88, 0.65, 0.90)),
        add_sphere("MiniPeng_EyeL", 0.036, eye_m, loc=(-0.12, -0.25, 0.11)),
        add_sphere("MiniPeng_EyeR", 0.036, eye_m, loc=(0.12, -0.25, 0.11)),
        add_lathe("MiniPeng_Beak", [(0, 0), (0.08, 0.03), (0.045, 0.22), (0, 0.34)], beak_m, loc=(0, -0.24, 0.05), rot_deg=(96, 0, 0), segments=24),
        add_sphere("MiniPeng_WingL", 0.11, p_deep, loc=(-0.29, -0.04, -0.04), rot_deg=(10, 32, 0), scale=(0.55, 0.8, 1.4)),
        add_sphere("MiniPeng_WingR", 0.11, p_deep, loc=(0.29, -0.04, -0.04), rot_deg=(10, -32, 0), scale=(0.55, 0.8, 1.4)),
    ]
    for p in parts:
        p.parent = root
    return root


def _build_mini_torii(scene: bpy.types.Scene) -> bpy.types.Object:
    """Cute sculpted miniature vermilion Torii charm for cast celebration loop."""
    root = bpy.data.objects.new("CastToriiRoot", None)
    scene.collection.objects.link(root)

    vermilion = mat("lacquer_vermilion")
    charcoal = mat("lacquer_charcoal")
    gold = mat("metal_gold")

    parts = [
        add_beveled_cylinder("MTorii_PL", 0.055, 0.66, 0.015, vermilion, loc=(-0.21, 0, 0.0), verts=20),
        add_beveled_cylinder("MTorii_PR", 0.055, 0.66, 0.015, vermilion, loc=(0.21, 0, 0.0), verts=20),
        add_rounded_box("MTorii_Nuki", (0.64, 0.09, 0.08), 0.02, vermilion, loc=(0, 0, 0.18)),
        add_rounded_box("MTorii_Plaque", (0.14, 0.10, 0.15), 0.02, gold, loc=(0, -0.01, 0.25)),
        add_tube_curve("MTorii_Top", [(-0.44, 0, 0.38), (0, 0, 0.32), (0.44, 0, 0.38)], 0.052, vermilion),
        add_tube_curve("MTorii_Cap", [(-0.46, 0, 0.43), (0, 0, 0.37), (0.46, 0, 0.43)], 0.038, charcoal),
    ]
    for p in parts:
        p.parent = root
    return root


def _smoothstep(edge0: float, edge1: float, x: float) -> float:
    t = max(0.0, min(1.0, (x - edge0) / (edge1 - edge0)))
    return t * t * (3.0 - 2.0 * t)


def _animate_celebration_loop(
    out_path: Path,
    backdrop_hex: str,
    shell_color_key: str,
    glyph_text: str,
    font_path: Path,
    include_cast_charms: bool = False,
    frames: int = 72,
) -> dict:
    t0 = time.time()
    scene = _setup_eevee_video_scene(out_path, backdrop_hex=backdrop_hex, frames=frames)

    gold = mat("metal_gold")
    vermilion = mat("lacquer_vermilion")
    cream = mat("porcelain_warm")
    coral = mat("porcelain_coral")
    matcha = mat("enamel_matcha")
    sky = mat("porcelain_sky")
    dome_mat = mat("gachapon_dome")
    # In EEVEE, crisp glossy translucent acrylic reads best via gentle Alpha + Coat Weight = 1.0
    bsdf_d = next(n for n in dome_mat.node_tree.nodes if n.type == "BSDF_PRINCIPLED")
    if "Alpha" in bsdf_d.inputs:
        bsdf_d.inputs["Alpha"].default_value = 0.62
    if "Transmission Weight" in bsdf_d.inputs:
        bsdf_d.inputs["Transmission Weight"].default_value = 0.0
    if hasattr(dome_mat, "surface_render_method"):
        try:
            dome_mat.surface_render_method = "BLENDED"
        except Exception:
            pass
    shell_mat = mat(shell_color_key)

    # ---- Gachapon Capsule Root (bottom shell + gold band + hinged popping upper dome!) ----
    cap_root = bpy.data.objects.new("CapsuleRoot", None)
    scene.collection.objects.link(cap_root)

    bot_shell = _add_hemisphere("Cap_Bottom", 0.92, shell_mat, upper=False)
    bot_shell.parent = cap_root
    bot_rim = add_torus("Cap_BotRim", 0.91, 0.065, gold, loc=(0, 0, 0.01), major_seg=56, minor_seg=18)
    bot_rim.parent = cap_root

    # Upper capsule lid pivots gracefully open & bounces back shut cleanly at end of loop
    lid_root = bpy.data.objects.new("CapsuleLidRoot", None)
    scene.collection.objects.link(lid_root)
    lid_root.parent = cap_root
    top_dome = _add_hemisphere("Cap_TopDome", 0.92, dome_mat, upper=True)
    top_dome.parent = lid_root
    top_rim = add_torus("Cap_TopRim", 0.91, 0.048, cream, loc=(0, 0, 0.02), major_seg=56, minor_seg=16)
    top_rim.parent = lid_root
    top_knob = add_sphere("Cap_TopKnob", 0.14, gold, loc=(0, 0, 0.98), scale=(1.1, 1.1, 0.72))
    top_knob.parent = lid_root

    # ---- Center Hero: Bouncing Golden Hanko Seal ----
    hanko_root = _build_hanko_seal_root(scene, glyph_text, vermilion, font_path)

    # Optional Cast Charms (penguin + mini torii) springing joyfully beside the capsule
    peng_root = _build_mini_penguin(scene) if include_cast_charms else None
    torii_root = _build_mini_torii(scene) if include_cast_charms else None

    # ---- Orbiting 3D Enamel Stars & Festive Confetti Pearls ----
    star_mats = [gold, coral, cream, matcha, sky, gold, coral, cream]
    n_stars = 8 if include_cast_charms else 6
    stars = []
    for i in range(n_stars):
        st = add_extruded_poly(
            f"OrbitStar_{i}",
            _star_points(5, 0.24 if i % 2 == 0 else 0.18, 0.11 if i % 2 == 0 else 0.085),
            thickness=0.10,
            bevel=0.032,
            material=star_mats[i % len(star_mats)],
            rot_deg=(90, 0, 0),
        )
        stars.append(st)

    # ---- Bake Silky 72-Frame Periodic Choreography (frame 1 == frame 73 -> 100% seamless loop!) ----
    for f in range(1, frames + 1):
        u = (f - 1) / float(frames)  # [0, 1)
        tau = 2.0 * math.pi * u

        # Envelope `open_k`: 0 at start/end, pops crisply open around u=0.14..0.82, closes smoothly by u=0.96
        open_up = _smoothstep(0.08, 0.24, u)
        close_dn = 1.0 - _smoothstep(0.76, 0.94, u)
        open_k = open_up * close_dn
        # Elastic spring overshoot right as capsule pops open!
        pop_overshoot = math.exp(-((u - 0.24) * 14.0) ** 2) * 0.24 * math.sin((u - 0.16) * 28.0)
        pop_k = max(0.0, open_k + pop_overshoot)

        # Anticipation wiggle right before popping (u in 0..0.12)
        wiggle = math.sin(u * 2.0 * math.pi * 6.0) * math.exp(-((u - 0.06) * 22.0) ** 2) * 0.18

        # Capsule base squash-and-stretch + playful hop
        cap_root.location = Vector((0.0, 0.0, -0.44 - 0.08 * pop_k + 0.06 * math.sin(tau * 2.0) * (1.0 - open_k)))
        cap_root.rotation_euler = Euler((0.0, wiggle, 0.18 * math.sin(tau)), "XYZ")
        sq = 1.0 + 0.08 * math.exp(-((u - 0.14) * 20.0) ** 2)
        cap_root.scale = Vector((sq, sq, 1.0 / sq))
        cap_root.keyframe_insert("location", frame=f)
        cap_root.keyframe_insert("rotation_euler", frame=f)
        cap_root.keyframe_insert("scale", frame=f)

        # Top translucent dome pops cheerfully upward & back-right!
        lid_root.location = Vector((0.68 * pop_k, 0.42 * pop_k, 1.15 * pop_k))
        lid_root.rotation_euler = Euler((math.radians(-18.0 * pop_k), math.radians(38.0 * pop_k), 0.0), "XYZ")
        lid_root.keyframe_insert("location", frame=f)
        lid_root.keyframe_insert("rotation_euler", frame=f)

        # Golden Hanko Seal springs out of capsule, hovers with cheerful bob & does 1 full 360° celebratory spin!
        hanko_z = -0.35 + 1.28 * pop_k + 0.10 * math.sin(tau * 2.0) * open_k
        hanko_s = 0.30 + 0.78 * pop_k
        hanko_root.location = Vector((0.0, -0.10 * pop_k, hanko_z))
        hanko_root.rotation_euler = Euler((math.radians(8.0 * math.sin(tau)), 0.0, tau * 1.0), "XYZ")
        hanko_root.scale = Vector((hanko_s, hanko_s, hanko_s))
        hanko_root.keyframe_insert("location", frame=f)
        hanko_root.keyframe_insert("rotation_euler", frame=f)
        hanko_root.keyframe_insert("scale", frame=f)

        # Optional cast side charms springing out left & right on celebrate_cast
        if peng_root is not None and torii_root is not None:
            cs = 0.05 + 0.95 * open_k
            peng_root.location = Vector((-1.45 * pop_k, -0.15, 0.15 + 0.38 * pop_k + 0.12 * math.sin(tau * 2.0 + 0.8) * open_k))
            peng_root.rotation_euler = Euler((0.0, math.radians(-10.0 * math.sin(tau * 2.0)), math.radians(18.0)), "XYZ")
            peng_root.scale = Vector((cs, cs, cs))
            peng_root.keyframe_insert("location", frame=f)
            peng_root.keyframe_insert("rotation_euler", frame=f)
            peng_root.keyframe_insert("scale", frame=f)

            torii_root.location = Vector((1.48 * pop_k, -0.10, 0.12 + 0.36 * pop_k + 0.12 * math.cos(tau * 2.0) * open_k))
            torii_root.rotation_euler = Euler((0.0, math.radians(8.0 * math.sin(tau * 2.0)), math.radians(-16.0)), "XYZ")
            torii_root.scale = Vector((cs, cs, cs))
            torii_root.keyframe_insert("location", frame=f)
            torii_root.keyframe_insert("rotation_euler", frame=f)
            torii_root.keyframe_insert("scale", frame=f)

        # Orbiting 3D Enamel Stars bursting smoothly into a 3D celebratory ring & tucking back cleanly!
        for i, st in enumerate(stars):
            base_ang = (2.0 * math.pi * i / n_stars) + tau
            rad_x = (1.68 if not include_cast_charms else 2.05) * pop_k
            rad_y = 0.72 * pop_k
            sx = math.cos(base_ang) * rad_x
            sy = math.sin(base_ang) * rad_y - 0.15
            sz = 0.65 * pop_k + 0.38 * math.sin(base_ang * 2.0) * pop_k
            ss = max(0.01, (0.95 + 0.18 * math.sin(tau * 3.0 + i)) * open_k)
            st.location = Vector((sx, sy, sz))
            st.rotation_euler = Euler((math.radians(90.0 + 18.0 * math.sin(tau + i)), math.radians(24.0 * math.cos(tau + i)), base_ang), "XYZ")
            st.scale = Vector((ss, ss, ss))
            st.keyframe_insert("location", frame=f)
            st.keyframe_insert("rotation_euler", frame=f)
            st.keyframe_insert("scale", frame=f)

    # Render full 72-frame animation directly to H.264 MP4!
    bpy.ops.render.render(animation=True)

    # Defensively normalize filename if Blender appended frame range suffix
    if not out_path.exists():
        matches = sorted(out_path.parent.glob(f"{out_path.stem}*.mp4"))
        if matches:
            matches[-1].replace(out_path)

    # Also write a single mid-pop QC still (frame 36) inside art_pipeline/blender/ for instant visual QC!
    preview_path = Path(__file__).resolve().parent / f"preview_{out_path.stem}.png"
    scene.frame_set(36)
    img_s = scene.render.image_settings
    if hasattr(img_s, "media_type"):
        try:
            img_s.media_type = "IMAGE"
        except Exception:
            pass
    img_s.file_format = "PNG"
    img_s.color_mode = "RGB"
    scene.render.use_file_extension = True
    scene.render.filepath = str(preview_path)
    bpy.ops.render.render(write_still=True)

    size_kb = round(out_path.stat().st_size / 1024.0, 1) if out_path.exists() else 0.0
    return {
        "file": out_path.name,
        "exists": out_path.exists(),
        "size_kb": size_kb,
        "preview": preview_path.name,
        "sec": round(time.time() - t0, 2),
        "frames": frames,
        "res": [scene.render.resolution_x, scene.render.resolution_y],
    }


def build_celebrate_koko() -> dict:
    return _animate_celebration_loop(
        out_path=VIDEOS_DIR / "celebrate_koko.mp4",
        backdrop_hex="#4A78D6",
        shell_color_key="lacquer_vermilion",
        glyph_text="済",
        font_path=FONT_KAKU_BOLD,
        include_cast_charms=False,
        frames=72,
    )


def build_celebrate_cast() -> dict:
    return _animate_celebration_loop(
        out_path=VIDEOS_DIR / "celebrate_cast.mp4",
        backdrop_hex="#6FA35B",
        shell_color_key="lacquer_amber",
        glyph_text="あ",
        font_path=FONT_MARU_BLACK,
        include_cast_charms=True,
        frames=72,
    )


def render_celebration_videos() -> dict:
    """Render both celebrate_koko.mp4 and celebrate_cast.mp4 locally in Blender 5.3.1 EEVEE."""
    import importlib
    import studio_common
    importlib.reload(studio_common)
    res = {
        "celebrate_koko": build_celebrate_koko(),
        "celebrate_cast": build_celebrate_cast(),
    }
    print("CELEBRATION_VIDEOS_DONE:", res, flush=True)
    return res


if __name__ == "__main__":
    render_celebration_videos()
