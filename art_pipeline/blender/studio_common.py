"""Shared Blender 5.3.1 studio lighting, camera auto-framing, materials, and modeling helpers.

Art direction: "Nintendo Switch / Gachapon Charm meets Japanese Stationery"
- Warm vinyl, clay, porcelain, hinoki/paulownia wood, cloisonne enamel, brushed brass/gold, translucent jade.
- 100% local Cycles CPU + OpenImageDenoise, pure film_transparent RGBA PNG output.
"""

from __future__ import annotations

import math
from pathlib import Path
from typing import Iterable, Optional, Sequence, Tuple

import bmesh
import bpy
from mathutils import Euler, Matrix, Vector

REPO_ROOT = Path(r"c:\Users\gpart\Downloads\antigravity\kana-app")
RES_DIR = REPO_ROOT / "app" / "src" / "main" / "res"
DRAWABLE_NODPI = RES_DIR / "drawable-nodpi"
FONT_DIR = RES_DIR / "font"
FONT_MARU_BLACK = FONT_DIR / "zen_maru_gothic_black.ttf"
FONT_MARU_BOLD = FONT_DIR / "zen_maru_gothic_bold.ttf"
FONT_KAKU_BOLD = FONT_DIR / "zen_kaku_gothic_new_bold.ttf"


def srgb_to_linear(c: float) -> float:
    if c <= 0.04045:
        return c / 12.92
    return ((c + 0.055) / 1.055) ** 2.4


def hex_rgba(hex_str: str, alpha: float = 1.0) -> Tuple[float, float, float, float]:
    h = hex_str.lstrip("#")
    r = srgb_to_linear(int(h[0:2], 16) / 255.0)
    g = srgb_to_linear(int(h[2:4], 16) / 255.0)
    b = srgb_to_linear(int(h[4:6], 16) / 255.0)
    return (r, g, b, alpha)


def get_bsdf(mat: bpy.types.Material) -> bpy.types.ShaderNode:
    return next(n for n in mat.node_tree.nodes if n.type == "BSDF_PRINCIPLED")


def set_input(node: bpy.types.ShaderNode, name: str, value) -> None:
    if name in node.inputs:
        node.inputs[name].default_value = value


def clear_scene_safely() -> None:
    """Clear only scene data-blocks cleanly without calling read_factory_settings (safe for live Blender MCP!)."""
    scene = bpy.context.scene
    scene.camera = None
    scene.world = None
    # Remove all objects cleanly
    for obj in list(bpy.data.objects):
        bpy.data.objects.remove(obj, do_unlink=True)
    # Remove orphan data-blocks so materials/meshes/lights never accumulate across 29 renders
    for coll in (
        bpy.data.meshes,
        bpy.data.curves,
        bpy.data.materials,
        bpy.data.lights,
        bpy.data.cameras,
        bpy.data.worlds,
    ):
        for item in list(coll):
            if item.users == 0:
                coll.remove(item)
    # Also remove any extra collections under master scene collection
    for col in list(scene.collection.children):
        scene.collection.children.unlink(col)
    for col in list(bpy.data.collections):
        if col.users == 0:
            bpy.data.collections.remove(col)


def reset_scene(
    res_x: int = 256,
    res_y: int = 256,
    samples: int = 72,
    exposure: float = 0.08,
) -> bpy.types.Scene:
    """Reset scene objects/data safely for local Cycles transparent RGBA rendering (live MCP compatible)."""
    clear_scene_safely()
    scene = bpy.context.scene

    # Engine: local Cycles with OpenImageDenoise (0.5-1.5s per icon, real SSS + clearcoat + AO)
    scene.render.engine = "CYCLES"
    scene.cycles.device = "CPU"
    scene.cycles.samples = samples
    scene.cycles.use_adaptive_sampling = True
    scene.cycles.adaptive_threshold = 0.015
    scene.cycles.use_denoising = True
    scene.cycles.max_bounces = 8
    scene.cycles.diffuse_bounces = 4
    scene.cycles.glossy_bounces = 4
    scene.cycles.transmission_bounces = 6
    scene.cycles.transparent_max_bounces = 6
    scene.cycles.sample_clamp_indirect = 8.0

    scene.render.resolution_x = res_x
    scene.render.resolution_y = res_y
    scene.render.resolution_percentage = 100
    scene.render.film_transparent = True
    scene.render.filter_size = 1.35

    scene.render.image_settings.file_format = "PNG"
    scene.render.image_settings.color_mode = "RGBA"
    scene.render.image_settings.color_depth = "8"
    scene.render.image_settings.compression = 15

    # Color management: vibrant tactile AgX with slight warm punch
    for vt in ("AgX", "Filmic", "Standard"):
        try:
            scene.view_settings.view_transform = vt
            break
        except TypeError:
            continue
    for lk in ("AgX - Punchy", "AgX - Medium High Contrast", "None"):
        try:
            scene.view_settings.look = lk
            break
        except TypeError:
            continue
    scene.view_settings.exposure = exposure
    scene.view_settings.gamma = 1.0

    setup_studio_world_and_lights(scene)
    return scene


def setup_studio_world_and_lights(scene: bpy.types.Scene) -> None:
    """Warm sunlit 3-point Japanese stationery / Nintendo gachapon product studio rig."""
    world = bpy.data.worlds.new("StudioWorld")
    scene.world = world
    world.use_nodes = True
    nt = world.node_tree
    nt.nodes.clear()

    out = nt.nodes.new("ShaderNodeOutputWorld")
    bg = nt.nodes.new("ShaderNodeBackground")
    tex_coord = nt.nodes.new("ShaderNodeTexCoord")
    sep = nt.nodes.new("ShaderNodeSeparateXYZ")
    ramp = nt.nodes.new("ShaderNodeValToRGB")
    ramp.color_ramp.elements[0].position = 0.0
    ramp.color_ramp.elements[0].color = hex_rgba("#D8CEBE")
    ramp.color_ramp.elements[1].position = 0.72
    ramp.color_ramp.elements[1].color = hex_rgba("#FFF9F0")

    # Gentle warm studio skylight so dark recesses stay creamy & readable on both Light & Dark UI
    bg.inputs["Strength"].default_value = 0.62

    nt.links.new(tex_coord.outputs["Generated"], sep.inputs["Vector"])
    nt.links.new(sep.outputs["Z"], ramp.inputs["Fac"])
    nt.links.new(ramp.outputs["Color"], bg.inputs["Color"])
    nt.links.new(bg.outputs["Background"], out.inputs["Surface"])

    def add_area_light(
        name: str,
        loc: Tuple[float, float, float],
        target: Tuple[float, float, float],
        energy: float,
        color_hex: str,
        size: float,
        size_y: Optional[float] = None,
        shape: str = "DISK",
    ) -> bpy.types.Object:
        ldata = bpy.data.lights.new(name=name, type="AREA")
        ldata.energy = energy
        ldata.color = hex_rgba(color_hex)[:3]
        ldata.shape = shape
        ldata.size = size
        if size_y is not None and shape == "RECTANGLE":
            ldata.size_y = size_y
        lobj = bpy.data.objects.new(name, ldata)
        scene.collection.objects.link(lobj)
        lobj.location = Vector(loc)
        direction = Vector(target) - Vector(loc)
        lobj.rotation_euler = direction.to_track_quat("-Z", "Y").to_euler()
        return lobj

    # 1. Warm Sunlit Key (front-left-high)
    add_area_light("Studio_Key", (-3.8, -4.2, 4.8), (0, 0, 0), energy=390.0, color_hex="#FFF4E4", size=3.4, shape="DISK")
    # 2. Soft Cream-Sky Fill (front-right-mid)
    add_area_light("Studio_Fill", (4.5, -3.5, 2.2), (0, 0, 0), energy=155.0, color_hex="#EBF3FF", size=4.6, shape="DISK")
    # 3. Crisp Back-Top Rim Highlight (separates silhouette crisply on Kyoto Lantern dark #10131C)
    add_area_light("Studio_RimTop", (1.6, 4.4, 4.5), (0, 0, 0), energy=290.0, color_hex="#FFFDF8", size=4.2, size_y=1.6, shape="RECTANGLE")
    # 4. Subtle Opposite Rim Kicker (left-back edge glint)
    add_area_light("Studio_RimLeft", (-4.2, 3.2, 2.0), (0, 0, 0), energy=125.0, color_hex="#FFEEDB", size=2.8, shape="DISK")
    # 5. Soft Under-Bounce Card (keeps undersides warm vinyl instead of muddy charcoal)
    add_area_light("Studio_Bounce", (0.0, -2.5, -4.2), (0, 0, 0), energy=75.0, color_hex="#FFF3E0", size=5.0, shape="DISK")


# ---------------------------------------------------------------------------
# Material Library (cached per scene)
# ---------------------------------------------------------------------------

def _make_principled(
    name: str,
    color_hex: str,
    roughness: float = 0.35,
    metallic: float = 0.0,
    subsurface: float = 0.0,
    subsurface_scale: float = 0.08,
    coat: float = 0.0,
    coat_roughness: float = 0.05,
    transmission: float = 0.0,
    ior: float = 1.48,
    emission_hex: Optional[str] = None,
    emission_strength: float = 0.0,
    spec_ior: float = 0.5,
    sheen: float = 0.0,
    noise_bump: float = 0.0,
    noise_scale: float = 18.0,
    noise_color_mix: float = 0.0,
    noise_color2_hex: Optional[str] = None,
) -> bpy.types.Material:
    if name in bpy.data.materials:
        return bpy.data.materials[name]

    mat = bpy.data.materials.new(name=name)
    mat.use_nodes = True
    nt = mat.node_tree
    bsdf = get_bsdf(mat)

    base_col = hex_rgba(color_hex)
    set_input(bsdf, "Base Color", base_col)
    set_input(bsdf, "Metallic", metallic)
    set_input(bsdf, "Roughness", roughness)
    set_input(bsdf, "IOR", ior)
    set_input(bsdf, "Specular IOR Level", spec_ior)
    set_input(bsdf, "Subsurface Weight", subsurface)
    set_input(bsdf, "Subsurface Scale", subsurface_scale)
    set_input(bsdf, "Coat Weight", coat)
    set_input(bsdf, "Coat Roughness", coat_roughness)
    set_input(bsdf, "Transmission Weight", transmission)
    set_input(bsdf, "Sheen Weight", sheen)
    if emission_hex and emission_strength > 0.0:
        set_input(bsdf, "Emission Color", hex_rgba(emission_hex))
        set_input(bsdf, "Emission Strength", emission_strength)

    if noise_bump > 0.0 or noise_color_mix > 0.0:
        tc = nt.nodes.new("ShaderNodeTexCoord")
        noise = nt.nodes.new("ShaderNodeTexNoise")
        noise.inputs["Scale"].default_value = noise_scale
        noise.inputs["Detail"].default_value = 6.0
        noise.inputs["Roughness"].default_value = 0.58
        nt.links.new(tc.outputs["Object"], noise.inputs["Vector"])

        if noise_bump > 0.0:
            bump = nt.nodes.new("ShaderNodeBump")
            bump.inputs["Strength"].default_value = noise_bump
            bump.inputs["Distance"].default_value = 0.015
            nt.links.new(noise.outputs["Fac"], bump.inputs["Height"])
            nt.links.new(bump.outputs["Normal"], bsdf.inputs["Normal"])

        if noise_color_mix > 0.0 and noise_color2_hex:
            mix = nt.nodes.new("ShaderNodeMix")
            mix.data_type = "RGBA"
            rgba_ins = [s for s in mix.inputs if s.type == "RGBA"]
            rgba_outs = [s for s in mix.outputs if s.type == "RGBA"]
            rgba_ins[0].default_value = base_col
            rgba_ins[1].default_value = hex_rgba(noise_color2_hex)
            ramp = nt.nodes.new("ShaderNodeValToRGB")
            ramp.color_ramp.elements[0].position = 0.35
            ramp.color_ramp.elements[1].position = 0.68
            nt.links.new(noise.outputs["Fac"], ramp.inputs["Fac"])
            nt.links.new(ramp.outputs["Color"], mix.inputs["Factor"])
            nt.links.new(rgba_outs[0], bsdf.inputs["Base Color"])

    return mat


def _make_wood(
    name: str,
    light_hex: str,
    dark_hex: str,
    roughness: float = 0.38,
    coat: float = 0.22,
    grain_scale: float = 6.5,
    stretch: Tuple[float, float, float] = (1.0, 7.5, 1.0),
    bump_strength: float = 0.07,
) -> bpy.types.Material:
    if name in bpy.data.materials:
        return bpy.data.materials[name]

    mat = bpy.data.materials.new(name=name)
    mat.use_nodes = True
    nt = mat.node_tree
    bsdf = get_bsdf(mat)

    tc = nt.nodes.new("ShaderNodeTexCoord")
    mapping = nt.nodes.new("ShaderNodeMapping")
    mapping.inputs["Scale"].default_value = stretch

    wave = nt.nodes.new("ShaderNodeTexWave")
    wave.wave_type = "BANDS"
    wave.bands_direction = "X"
    wave.inputs["Scale"].default_value = grain_scale
    wave.inputs["Distortion"].default_value = 5.5
    wave.inputs["Detail"].default_value = 4.0
    wave.inputs["Detail Scale"].default_value = 1.6

    ramp = nt.nodes.new("ShaderNodeValToRGB")
    ramp.color_ramp.elements[0].position = 0.18
    ramp.color_ramp.elements[0].color = hex_rgba(dark_hex)
    ramp.color_ramp.elements[1].position = 0.82
    ramp.color_ramp.elements[1].color = hex_rgba(light_hex)

    bump = nt.nodes.new("ShaderNodeBump")
    bump.inputs["Strength"].default_value = bump_strength
    bump.inputs["Distance"].default_value = 0.01

    nt.links.new(tc.outputs["Object"], mapping.inputs["Vector"])
    nt.links.new(mapping.outputs["Vector"], wave.inputs["Vector"])
    nt.links.new(wave.outputs["Fac"], ramp.inputs["Fac"])
    nt.links.new(ramp.outputs["Color"], bsdf.inputs["Base Color"])
    nt.links.new(wave.outputs["Fac"], bump.inputs["Height"])
    nt.links.new(bump.outputs["Normal"], bsdf.inputs["Normal"])

    set_input(bsdf, "Roughness", roughness)
    set_input(bsdf, "Subsurface Weight", 0.06)
    set_input(bsdf, "Subsurface Scale", 0.04)
    set_input(bsdf, "Coat Weight", coat)
    set_input(bsdf, "Coat Roughness", 0.16)
    return mat


def mat(key: str) -> bpy.types.Material:
    """Return a cohesive tactile Japanese stationery / Nintendo gachapon material."""
    specs = {
        # Plush Vinyl / Soft Clay / Keycap Studio Charms
        "vinyl_koala": dict(color_hex="#9AA5AE", roughness=0.42, subsurface=0.22, subsurface_scale=0.09, coat=0.12, sheen=0.18, noise_bump=0.025, noise_scale=42.0),
        "vinyl_koala_light": dict(color_hex="#C6CED4", roughness=0.40, subsurface=0.24, subsurface_scale=0.09, coat=0.12, sheen=0.18),
        "vinyl_penguin_blue": dict(color_hex="#3E75C8", roughness=0.46, subsurface=0.18, subsurface_scale=0.09, coat=0.08, sheen=0.16, noise_bump=0.015, noise_scale=48.0),
        "vinyl_penguin_deep": dict(color_hex="#2B5AA3", roughness=0.44, subsurface=0.14, subsurface_scale=0.08, coat=0.10, sheen=0.14),
        "vinyl_beak_orange": dict(color_hex="#F58225", roughness=0.26, subsurface=0.22, subsurface_scale=0.08, coat=0.38, coat_roughness=0.10),
        "keycap_cream": dict(color_hex="#FBF2E3", roughness=0.26, subsurface=0.22, subsurface_scale=0.08, coat=0.35, coat_roughness=0.14),
        "keycap_base_sand": dict(color_hex="#E6D5BC", roughness=0.32, subsurface=0.16, subsurface_scale=0.06, coat=0.25, coat_roughness=0.16),
        "gachapon_dome": dict(color_hex="#FFFDF9", roughness=0.06, transmission=0.52, ior=1.49, coat=1.0, coat_roughness=0.02, subsurface=0.12),
        "vinyl_cream": dict(color_hex="#FAF2E4", roughness=0.36, subsurface=0.28, subsurface_scale=0.08, coat=0.18),
        "vinyl_blush": dict(color_hex="#F2A49C", roughness=0.40, subsurface=0.35, subsurface_scale=0.10, coat=0.12),
        "vinyl_charcoal": dict(color_hex="#232836", roughness=0.22, coat=0.65, coat_roughness=0.05),
        "vinyl_eye": dict(color_hex="#141822", roughness=0.06, coat=1.0, coat_roughness=0.02),
        "vinyl_white_shine": dict(color_hex="#FFFFFF", roughness=0.08, emission_hex="#FFFFFF", emission_strength=0.45),

        # Porcelain & Glazed Ceramics
        "porcelain_warm": dict(color_hex="#FCF6EC", roughness=0.14, subsurface=0.20, subsurface_scale=0.08, coat=0.92, coat_roughness=0.04),
        "porcelain_white": dict(color_hex="#FFFFFF", roughness=0.12, subsurface=0.18, subsurface_scale=0.07, coat=0.95, coat_roughness=0.04),
        "porcelain_indigo": dict(color_hex="#274E8E", roughness=0.13, subsurface=0.10, subsurface_scale=0.06, coat=1.0, coat_roughness=0.03),
        "porcelain_indigo_deep": dict(color_hex="#1B3566", roughness=0.14, subsurface=0.08, coat=1.0, coat_roughness=0.03),
        "porcelain_coral": dict(color_hex="#E85A4B", roughness=0.14, subsurface=0.18, subsurface_scale=0.07, coat=0.95, coat_roughness=0.04),
        "porcelain_sky": dict(color_hex="#68B5EC", roughness=0.14, subsurface=0.22, subsurface_scale=0.08, coat=0.92, coat_roughness=0.04),
        "porcelain_teal": dict(color_hex="#2B8691", roughness=0.14, subsurface=0.14, coat=0.95, coat_roughness=0.04),
        "porcelain_butter": dict(color_hex="#F7DC9C", roughness=0.16, subsurface=0.22, coat=0.88, coat_roughness=0.05),

        # Urushi Lacquer & Cloisonne Enamel
        "lacquer_vermilion": dict(color_hex="#DF4132", roughness=0.15, subsurface=0.12, subsurface_scale=0.05, coat=1.0, coat_roughness=0.03),
        "lacquer_crimson": dict(color_hex="#C92E2B", roughness=0.14, subsurface=0.10, coat=1.0, coat_roughness=0.03),
        "lacquer_tangerine": dict(color_hex="#F58231", roughness=0.16, subsurface=0.20, coat=0.95, coat_roughness=0.04),
        "lacquer_amber": dict(color_hex="#F2AE34", roughness=0.16, subsurface=0.16, coat=0.95, coat_roughness=0.04),
        "lacquer_charcoal": dict(color_hex="#242938", roughness=0.18, coat=0.92, coat_roughness=0.05),
        "lacquer_ink": dict(color_hex="#1D2230", roughness=0.20, coat=0.75, coat_roughness=0.06),

        # Cloisonne Enamel Greens & Accents
        "enamel_matcha": dict(color_hex="#2E8F61", roughness=0.14, subsurface=0.18, subsurface_scale=0.07, coat=0.95, coat_roughness=0.04),
        "enamel_lime": dict(color_hex="#7CC64B", roughness=0.15, subsurface=0.22, subsurface_scale=0.08, coat=0.95, coat_roughness=0.04),
        "enamel_forest": dict(color_hex="#1F6C49", roughness=0.18, subsurface=0.14, coat=0.85, coat_roughness=0.05),
        "enamel_cream": dict(color_hex="#F8EEDC", roughness=0.18, subsurface=0.18, coat=0.85, coat_roughness=0.05),
        "enamel_blush": dict(color_hex="#F9DDD6", roughness=0.18, subsurface=0.20, coat=0.88, coat_roughness=0.05),
        "enamel_navy": dict(color_hex="#1D335B", roughness=0.14, subsurface=0.06, coat=1.0, coat_roughness=0.03),
        "enamel_sky_soft": dict(color_hex="#CBE5FA", roughness=0.16, subsurface=0.20, coat=0.90, coat_roughness=0.04),
        "enamel_plum": dict(color_hex="#6F4C94", roughness=0.15, subsurface=0.12, coat=0.95, coat_roughness=0.04),

        # Metals (Brushed Brass, 24K Gold, Kintsugi, Silver)
        "metal_gold": dict(color_hex="#F0BD54", roughness=0.20, metallic=1.0, coat=0.35, coat_roughness=0.08, noise_bump=0.012, noise_scale=65.0),
        "metal_brass": dict(color_hex="#D9A84E", roughness=0.25, metallic=1.0, coat=0.25, coat_roughness=0.10, noise_bump=0.018, noise_scale=80.0),
        "metal_kintsugi": dict(color_hex="#F8C858", roughness=0.15, metallic=1.0, coat=0.45, coat_roughness=0.05),
        "metal_silver": dict(color_hex="#DCE2EC", roughness=0.18, metallic=1.0, coat=0.30, coat_roughness=0.06),
        "mirror_glass": dict(color_hex="#EBF5FF", roughness=0.03, metallic=0.92, coat=1.0, coat_roughness=0.01),

        # Stoneware, Clay, Granite, Paper, Cord
        "clay_seed": dict(color_hex="#D9BA93", roughness=0.52, subsurface=0.14, subsurface_scale=0.06, coat=0.18, noise_bump=0.05, noise_scale=35.0, noise_color_mix=0.28, noise_color2_hex="#BA9369"),
        "clay_terracotta": dict(color_hex="#C9734B", roughness=0.48, subsurface=0.15, coat=0.20, noise_bump=0.04, noise_scale=30.0),
        "stone_granite": dict(color_hex="#7A808E", roughness=0.62, coat=0.06, noise_bump=0.09, noise_scale=42.0, noise_color_mix=0.35, noise_color2_hex="#585E6B"),
        "stone_kintsugi": dict(color_hex="#2E364A", roughness=0.36, subsurface=0.05, coat=0.42, coat_roughness=0.12, noise_bump=0.035, noise_scale=28.0, noise_color_mix=0.22, noise_color2_hex="#434D66"),
        "card_paper": dict(color_hex="#FDF8EF", roughness=0.55, subsurface=0.12, subsurface_scale=0.04, noise_bump=0.018, noise_scale=70.0),
        "cord_vermilion": dict(color_hex="#D93F31", roughness=0.58, subsurface=0.10, sheen=0.45, noise_bump=0.06, noise_scale=55.0),
        "cord_gold": dict(color_hex="#E4B14C", roughness=0.46, sheen=0.40, noise_bump=0.05, noise_scale=55.0),

        # Special Translucent & Luminous Materials
        "jade_luminous": dict(
            color_hex="#2AB882",
            roughness=0.11,
            subsurface=0.62,
            subsurface_scale=0.22,
            transmission=0.36,
            ior=1.66,
            coat=0.92,
            coat_roughness=0.03,
            emission_hex="#3EE0A0",
            emission_strength=0.18,
        ),
        "glow_lantern": dict(
            color_hex="#FFCF70",
            roughness=0.26,
            subsurface=0.55,
            subsurface_scale=0.18,
            emission_hex="#FFB347",
            emission_strength=1.15,
        ),
        "glow_ember_core": dict(
            color_hex="#FFE89E",
            roughness=0.16,
            subsurface=0.35,
            emission_hex="#FFD166",
            emission_strength=1.35,
        ),
        "glass_lens": dict(
            color_hex="#FFFFFF",
            roughness=0.03,
            transmission=0.92,
            ior=1.45,
            coat=0.9,
            coat_roughness=0.02,
        ),
    }

    if key == "wood_hinoki":
        return _make_wood("wood_hinoki", "#F0CF9B", "#C8985C", roughness=0.34, coat=0.28, grain_scale=5.8)
    if key == "wood_paulownia":
        return _make_wood("wood_paulownia", "#F5E2BE", "#D6B583", roughness=0.40, coat=0.18, grain_scale=6.4)
    if key == "wood_walnut":
        return _make_wood("wood_walnut", "#8C5835", "#5C351D", roughness=0.36, coat=0.30, grain_scale=5.2)
    if key == "wood_bonsai":
        return _make_wood("wood_bonsai", "#7D4E32", "#4E2E1C", roughness=0.52, coat=0.10, grain_scale=9.0, bump_strength=0.12)

    if key not in specs:
        raise KeyError(f"Unknown material key: {key}")
    return _make_principled(key, **specs[key])


# ---------------------------------------------------------------------------
# Procedural Sculpting / Geometry Helpers
# ---------------------------------------------------------------------------

def _link_and_style(
    obj: bpy.types.Object,
    material: bpy.types.Material,
    loc: Tuple[float, float, float] = (0, 0, 0),
    rot_deg: Tuple[float, float, float] = (0, 0, 0),
    scale: Tuple[float, float, float] = (1, 1, 1),
    smooth: bool = True,
) -> bpy.types.Object:
    bpy.context.scene.collection.objects.link(obj)
    obj.location = Vector(loc)
    obj.rotation_euler = Euler(tuple(math.radians(a) for a in rot_deg), "XYZ")
    obj.scale = Vector(scale)
    if obj.data and hasattr(obj.data, "materials"):
        obj.data.materials.clear()
        obj.data.materials.append(material)
    if smooth and obj.type == "MESH":
        for poly in obj.data.polygons:
            poly.use_smooth = True
    return obj


def add_sphere(
    name: str,
    radius: float,
    material: bpy.types.Material,
    loc=(0, 0, 0),
    rot_deg=(0, 0, 0),
    scale=(1, 1, 1),
    segments: int = 40,
    rings: int = 24,
) -> bpy.types.Object:
    bm = bmesh.new()
    bmesh.ops.create_uvsphere(bm, u_segments=segments, v_segments=rings, radius=radius)
    mesh = bpy.data.meshes.new(name)
    bm.to_mesh(mesh)
    bm.free()
    return _link_and_style(bpy.data.objects.new(name, mesh), material, loc, rot_deg, scale)


def add_rounded_box(
    name: str,
    size: Tuple[float, float, float],
    bevel: float,
    material: bpy.types.Material,
    loc=(0, 0, 0),
    rot_deg=(0, 0, 0),
    segments: int = 4,
) -> bpy.types.Object:
    bm = bmesh.new()
    bmesh.ops.create_cube(bm, size=1.0)
    bmesh.ops.scale(bm, vec=Vector(size), verts=bm.verts)
    max_b = min(size) * 0.46
    b_amt = min(bevel, max_b)
    if b_amt > 1e-5:
        bmesh.ops.bevel(
            bm,
            geom=list(bm.edges),
            offset=b_amt,
            offset_type="OFFSET",
            segments=segments,
            profile=0.5,
            affect="EDGES",
            clamp_overlap=True,
        )
    mesh = bpy.data.meshes.new(name)
    bm.to_mesh(mesh)
    bm.free()
    return _link_and_style(bpy.data.objects.new(name, mesh), material, loc, rot_deg)


def add_beveled_cylinder(
    name: str,
    radius: float,
    depth: float,
    bevel: float,
    material: bpy.types.Material,
    loc=(0, 0, 0),
    rot_deg=(0, 0, 0),
    verts: int = 48,
    segments: int = 4,
    radius2: Optional[float] = None,
) -> bpy.types.Object:
    r2 = radius if radius2 is None else radius2
    bm = bmesh.new()
    bmesh.ops.create_cone(
        bm,
        cap_ends=True,
        cap_tris=False,
        segments=verts,
        radius1=radius,
        radius2=r2,
        depth=depth,
    )
    cap_edges = [e for e in bm.edges if abs(e.verts[0].co.z - e.verts[1].co.z) < 1e-4]
    b_amt = min(bevel, depth * 0.42, min(radius, r2) * 0.42)
    if b_amt > 1e-5 and cap_edges:
        bmesh.ops.bevel(
            bm,
            geom=cap_edges,
            offset=b_amt,
            offset_type="OFFSET",
            segments=segments,
            profile=0.5,
            affect="EDGES",
            clamp_overlap=True,
        )
    mesh = bpy.data.meshes.new(name)
    bm.to_mesh(mesh)
    bm.free()
    return _link_and_style(bpy.data.objects.new(name, mesh), material, loc, rot_deg)


def add_torus(
    name: str,
    major_radius: float,
    minor_radius: float,
    material: bpy.types.Material,
    loc=(0, 0, 0),
    rot_deg=(0, 0, 0),
    scale=(1, 1, 1),
    major_seg: int = 48,
    minor_seg: int = 20,
) -> bpy.types.Object:
    bm = bmesh.new()
    ring_verts = []
    for i in range(major_seg):
        theta = (2.0 * math.pi * i) / major_seg
        ct, st = math.cos(theta), math.sin(theta)
        ring = []
        for j in range(minor_seg):
            phi = (2.0 * math.pi * j) / minor_seg
            cp, sp = math.cos(phi), math.sin(phi)
            r = major_radius + minor_radius * cp
            v = bm.verts.new((r * ct, r * st, minor_radius * sp))
            ring.append(v)
        ring_verts.append(ring)
    for i in range(major_seg):
        ni = (i + 1) % major_seg
        for j in range(minor_seg):
            nj = (j + 1) % minor_seg
            bm.faces.new((ring_verts[i][j], ring_verts[ni][j], ring_verts[ni][nj], ring_verts[i][nj]))
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    mesh = bpy.data.meshes.new(name)
    bm.to_mesh(mesh)
    bm.free()
    return _link_and_style(bpy.data.objects.new(name, mesh), material, loc, rot_deg, scale)


def add_capsule(
    name: str,
    radius: float,
    length: float,
    material: bpy.types.Material,
    loc=(0, 0, 0),
    rot_deg=(0, 0, 0),
    segments: int = 28,
) -> bpy.types.Object:
    """Capsule aligned along Z axis with total height = length + 2*radius."""
    bm = bmesh.new()
    rings_half = 8
    half_len = length * 0.5
    rings = []

    # Bottom cap
    bottom_pole = bm.verts.new((0, 0, -half_len - radius))
    for k in range(1, rings_half + 1):
        ang = -math.pi * 0.5 + (math.pi * 0.5 * k / rings_half)
        z = -half_len + radius * math.sin(ang)
        r = radius * math.cos(ang)
        rings.append([bm.verts.new((r * math.cos(2 * math.pi * i / segments), r * math.sin(2 * math.pi * i / segments), z)) for i in range(segments)])
    # Top cap
    for k in range(0, rings_half):
        ang = (math.pi * 0.5 * k / rings_half)
        z = half_len + radius * math.sin(ang)
        r = radius * math.cos(ang)
        rings.append([bm.verts.new((r * math.cos(2 * math.pi * i / segments), r * math.sin(2 * math.pi * i / segments), z)) for i in range(segments)])
    top_pole = bm.verts.new((0, 0, half_len + radius))

    for i in range(segments):
        ni = (i + 1) % segments
        bm.faces.new((bottom_pole, rings[0][ni], rings[0][i]))
    for r_idx in range(len(rings) - 1):
        for i in range(segments):
            ni = (i + 1) % segments
            bm.faces.new((rings[r_idx][i], rings[r_idx][ni], rings[r_idx + 1][ni], rings[r_idx + 1][i]))
    for i in range(segments):
        ni = (i + 1) % segments
        bm.faces.new((rings[-1][i], rings[-1][ni], top_pole))

    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    mesh = bpy.data.meshes.new(name)
    bm.to_mesh(mesh)
    bm.free()
    return _link_and_style(bpy.data.objects.new(name, mesh), material, loc, rot_deg)


def add_lathe(
    name: str,
    profile_rz: Sequence[Tuple[float, float]],
    material: bpy.types.Material,
    loc=(0, 0, 0),
    rot_deg=(0, 0, 0),
    segments: int = 48,
    cap_bottom: bool = True,
    cap_top: bool = True,
) -> bpy.types.Object:
    """Revolve a 2D (radius, z) profile cleanly around Z axis."""
    bm = bmesh.new()
    rings = []
    for r, z in profile_rz:
        if r < 1e-5:
            rings.append([bm.verts.new((0.0, 0.0, z))])
        else:
            rings.append([
                bm.verts.new((r * math.cos(2 * math.pi * i / segments), r * math.sin(2 * math.pi * i / segments), z))
                for i in range(segments)
            ])
    for idx in range(len(rings) - 1):
        r0, r1 = rings[idx], rings[idx + 1]
        if len(r0) == 1 and len(r1) > 1:
            for i in range(segments):
                ni = (i + 1) % segments
                bm.faces.new((r0[0], r1[ni], r1[i]))
        elif len(r0) > 1 and len(r1) == 1:
            for i in range(segments):
                ni = (i + 1) % segments
                bm.faces.new((r0[i], r0[ni], r1[0]))
        elif len(r0) > 1 and len(r1) > 1:
            for i in range(segments):
                ni = (i + 1) % segments
                bm.faces.new((r0[i], r0[ni], r1[ni], r1[i]))

    if cap_bottom and len(rings[0]) > 1:
        bm.faces.new(list(reversed(rings[0])))
    if cap_top and len(rings[-1]) > 1:
        bm.faces.new(rings[-1])

    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    mesh = bpy.data.meshes.new(name)
    bm.to_mesh(mesh)
    bm.free()
    return _link_and_style(bpy.data.objects.new(name, mesh), material, loc, rot_deg)


def add_extruded_poly(
    name: str,
    points_xy: Sequence[Tuple[float, float]],
    thickness: float,
    bevel: float,
    material: bpy.types.Material,
    loc=(0, 0, 0),
    rot_deg=(0, 0, 0),
    segments: int = 3,
    subsurf: int = 0,
) -> bpy.types.Object:
    """Create a beveled 3D solid from a 2D counter-clockwise polygon in XY, extruded along Z."""
    curve_data = bpy.data.curves.new(name=f"{name}_curve", type="CURVE")
    curve_data.dimensions = "2D"
    curve_data.fill_mode = "BOTH"
    curve_data.extrude = thickness * 0.5
    curve_data.bevel_depth = bevel
    curve_data.bevel_resolution = segments
    curve_data.resolution_u = 12

    spline = curve_data.splines.new(type="POLY")
    spline.points.add(len(points_xy) - 1)
    for idx, (x, y) in enumerate(points_xy):
        spline.points[idx].co = (x, y, 0.0, 1.0)
    spline.use_cyclic_u = True

    cobj = bpy.data.objects.new(name, curve_data)
    bpy.context.scene.collection.objects.link(cobj)
    bpy.context.view_layer.update()

    # Convert to mesh so bounding-box & modifiers behave predictably
    deps = bpy.context.evaluated_depsgraph_get()
    eval_obj = cobj.evaluated_get(deps)
    mesh = bpy.data.meshes.new_from_object(eval_obj)
    bpy.data.objects.remove(cobj, do_unlink=True)
    bpy.data.curves.remove(curve_data, do_unlink=True)

    obj = _link_and_style(bpy.data.objects.new(name, mesh), material, loc, rot_deg)
    if subsurf > 0:
        mod = obj.modifiers.new("Subsurf", "SUBSURF")
        mod.levels = subsurf
        mod.render_levels = subsurf
    return obj


def add_smooth_extruded_shape(
    name: str,
    points_xy: Sequence[Tuple[float, float]],
    thickness: float,
    bevel: float,
    material: bpy.types.Material,
    loc=(0, 0, 0),
    rot_deg=(0, 0, 0),
    resolution: int = 16,
    bevel_res: int = 4,
) -> bpy.types.Object:
    """Create a smooth NURBS/Bezier-interpolated closed 2D shape extruded & beveled cleanly."""
    curve_data = bpy.data.curves.new(name=f"{name}_scurve", type="CURVE")
    curve_data.dimensions = "2D"
    curve_data.fill_mode = "BOTH"
    curve_data.extrude = thickness * 0.5
    curve_data.bevel_depth = bevel
    curve_data.bevel_resolution = bevel_res
    curve_data.resolution_u = resolution

    spline = curve_data.splines.new(type="BEZIER")
    n = len(points_xy)
    spline.bezier_points.add(n - 1)
    for i, (x, y) in enumerate(points_xy):
        bp = spline.bezier_points[i]
        bp.co = Vector((x, y, 0.0))
        bp.handle_left_type = "AUTO"
        bp.handle_right_type = "AUTO"
    spline.use_cyclic_u = True

    cobj = bpy.data.objects.new(name, curve_data)
    bpy.context.scene.collection.objects.link(cobj)
    bpy.context.view_layer.update()

    deps = bpy.context.evaluated_depsgraph_get()
    mesh = bpy.data.meshes.new_from_object(cobj.evaluated_get(deps))
    bpy.data.objects.remove(cobj, do_unlink=True)
    bpy.data.curves.remove(curve_data, do_unlink=True)
    return _link_and_style(bpy.data.objects.new(name, mesh), material, loc, rot_deg)


def add_tube_curve(
    name: str,
    points_xyz: Sequence[Tuple[float, float, float]],
    radius: float,
    material: bpy.types.Material,
    radii: Optional[Sequence[float]] = None,
    cyclic: bool = False,
    loc=(0, 0, 0),
    rot_deg=(0, 0, 0),
    resolution: int = 16,
    bevel_res: int = 6,
) -> bpy.types.Object:
    """Create a smooth rounded 3D tube along control points with optional per-point radius."""
    curve_data = bpy.data.curves.new(name=f"{name}_tube", type="CURVE")
    curve_data.dimensions = "3D"
    curve_data.bevel_depth = radius
    curve_data.bevel_resolution = bevel_res
    curve_data.use_fill_caps = True
    curve_data.resolution_u = resolution

    spline = curve_data.splines.new(type="BEZIER")
    spline.bezier_points.add(len(points_xyz) - 1)
    for i, pt in enumerate(points_xyz):
        bp = spline.bezier_points[i]
        bp.co = Vector(pt)
        bp.handle_left_type = "AUTO"
        bp.handle_right_type = "AUTO"
        if radii is not None:
            bp.radius = radii[i]
    spline.use_cyclic_u = cyclic

    cobj = bpy.data.objects.new(name, curve_data)
    bpy.context.scene.collection.objects.link(cobj)
    bpy.context.view_layer.update()

    deps = bpy.context.evaluated_depsgraph_get()
    mesh = bpy.data.meshes.new_from_object(cobj.evaluated_get(deps))
    bpy.data.objects.remove(cobj, do_unlink=True)
    bpy.data.curves.remove(curve_data, do_unlink=True)
    return _link_and_style(bpy.data.objects.new(name, mesh), material, loc, rot_deg)


def add_3d_glyph(
    name: str,
    text: str,
    material: bpy.types.Material,
    size: float = 0.8,
    extrude: float = 0.055,
    bevel: float = 0.015,
    font_path: Path = FONT_MARU_BLACK,
    loc=(0, 0, 0),
    rot_deg=(0, 0, 0),
) -> bpy.types.Object:
    """Create a cleanly centered, beveled 3D Japanese character mesh using the app's bundled TTF."""
    fcurve = bpy.data.curves.new(name=f"{name}_txt", type="FONT")
    fcurve.body = text
    fcurve.size = size
    fcurve.align_x = "CENTER"
    fcurve.align_y = "CENTER"
    fcurve.extrude = extrude
    fcurve.bevel_depth = bevel
    fcurve.bevel_resolution = 3
    if font_path.exists():
        fcurve.font = bpy.data.fonts.load(str(font_path), check_existing=True)

    tobj = bpy.data.objects.new(name, fcurve)
    bpy.context.scene.collection.objects.link(tobj)
    bpy.context.view_layer.update()

    deps = bpy.context.evaluated_depsgraph_get()
    mesh = bpy.data.meshes.new_from_object(tobj.evaluated_get(deps))
    bpy.data.objects.remove(tobj, do_unlink=True)
    bpy.data.curves.remove(fcurve, do_unlink=True)

    # Recenter geometry strictly to its actual ink bounding box
    if mesh.vertices:
        xs = [v.co.x for v in mesh.vertices]
        ys = [v.co.y for v in mesh.vertices]
        zs = [v.co.z for v in mesh.vertices]
        cx, cy, cz = (min(xs) + max(xs)) * 0.5, (min(ys) + max(ys)) * 0.5, (min(zs) + max(zs)) * 0.5
        for v in mesh.vertices:
            v.co.x -= cx
            v.co.y -= cy
            v.co.z -= cz
        mesh.update()

    return _link_and_style(bpy.data.objects.new(name, mesh), material, loc, rot_deg)


def build_medallion_base(
    enamel_key: str,
    rim_key: str = "metal_gold",
    inner_ring_key: str = "metal_gold",
    radius: float = 1.0,
    thickness: float = 0.24,
    with_bail: bool = True,
    scallops: int = 0,
) -> list[bpy.types.Object]:
    """Cohesive collectible Japanese gachapon / cloisonne enamel medallion base facing -Y."""
    objs = []
    rim_mat = mat(rim_key)
    enamel_mat = mat(enamel_key)
    inner_mat = mat(inner_ring_key)

    # Outer metallic bezel backing (cylinder facing -Y: rotated 90 deg on X)
    objs.append(
        add_beveled_cylinder(
            "Medallion_Back",
            radius=radius,
            depth=thickness,
            bevel=0.055,
            material=rim_mat,
            loc=(0, 0.02, 0),
            rot_deg=(90, 0, 0),
            verts=64,
        )
    )
    # Optional decorative beaded/scalloped outer pearls around the bezel
    if scallops > 0:
        for i in range(scallops):
            ang = 2.0 * math.pi * i / scallops
            px = math.cos(ang) * (radius * 0.99)
            pz = math.sin(ang) * (radius * 0.99)
            objs.append(
                add_sphere(
                    f"Medallion_Bead_{i}",
                    radius=radius * 0.062,
                    material=rim_mat,
                    loc=(px, -0.05, pz),
                    scale=(1.0, 0.80, 1.0),
                    segments=18,
                    rings=12,
                )
            )

    # Thick sculpted front torus lip (gives super juicy metallic catchlight!)
    objs.append(
        add_torus(
            "Medallion_FrontRim",
            major_radius=radius * 0.935,
            minor_radius=0.082,
            material=rim_mat,
            loc=(0, -thickness * 0.42, 0),
            rot_deg=(90, 0, 0),
            major_seg=64,
            minor_seg=20,
        )
    )
    # Glossy recessed cloisonne enamel dish (front plane cleanly at y = -0.16!)
    objs.append(
        add_beveled_cylinder(
            "Medallion_EnamelDish",
            radius=radius * 0.895,
            depth=0.16,
            bevel=0.025,
            material=enamel_mat,
            loc=(0, -0.08, 0),
            rot_deg=(90, 0, 0),
            verts=64,
        )
    )
    # Delicate inner raised cloisonne hairline ring seated flush on the enamel dish
    objs.append(
        add_torus(
            "Medallion_InnerHairline",
            major_radius=radius * 0.80,
            minor_radius=0.020,
            material=inner_mat,
            loc=(0, -0.162, 0),
            rot_deg=(90, 0, 0),
            major_seg=56,
            minor_seg=12,
        )
    )
    # Top gachapon charm bail loop + tiny connector collar
    if with_bail:
        objs.append(
            add_beveled_cylinder(
                "Medallion_BailCollar",
                radius=0.14,
                depth=0.15,
                bevel=0.03,
                material=rim_mat,
                loc=(0, 0.0, radius * 0.98),
                verts=24,
            )
        )
        objs.append(
            add_torus(
                "Medallion_BailRing",
                major_radius=0.14,
                minor_radius=0.042,
                material=rim_mat,
                loc=(0, 0.0, radius * 1.13),
                rot_deg=(90, 0, 0),
                major_seg=32,
                minor_seg=14,
            )
        )
    return objs


# ---------------------------------------------------------------------------
# Auto-Framing Product Camera & Render
# ---------------------------------------------------------------------------

def _mesh_world_corners(scene: bpy.types.Scene) -> list[Vector]:
    deps = bpy.context.evaluated_depsgraph_get()
    pts: list[Vector] = []
    for obj in scene.objects:
        if obj.type != "MESH" or obj.hide_render:
            continue
        eval_obj = obj.evaluated_get(deps)
        mesh = eval_obj.to_mesh()
        if not mesh or not mesh.vertices:
            eval_obj.to_mesh_clear()
            continue
        mw = eval_obj.matrix_world
        # Sample vertices cleanly (sub-sample very dense meshes for speed while preserving bounds)
        verts = mesh.vertices
        step = max(1, len(verts) // 600)
        for idx in range(0, len(verts), step):
            pts.append(mw @ verts[idx].co)
        eval_obj.to_mesh_clear()
    return pts


def frame_and_render(
    out_path: Path,
    azimuth_deg: float = -18.0,
    elevation_deg: float = 16.0,
    fill_ratio: float = 0.86,
    lens_mm: float = 85.0,
    target_offset: Tuple[float, float, float] = (0.0, 0.0, 0.0),
) -> dict:
    """Create a telephoto product camera, precisely auto-frame all meshes, and render RGBA PNG."""
    scene = bpy.context.scene
    bpy.context.view_layer.update()

    pts = _mesh_world_corners(scene)
    if not pts:
        raise RuntimeError(f"No mesh geometry found when rendering {out_path}")

    # Initial world center
    min_v = Vector((min(p.x for p in pts), min(p.y for p in pts), min(p.z for p in pts)))
    max_v = Vector((max(p.x for p in pts), max(p.y for p in pts), max(p.z for p in pts)))
    center = (min_v + max_v) * 0.5 + Vector(target_offset)

    # Camera direction unit vector pointing from target toward camera
    az = math.radians(azimuth_deg)
    el = math.radians(elevation_deg)
    cam_dir = Vector((
        math.sin(az) * math.cos(el),
        -math.cos(az) * math.cos(el),
        math.sin(el),
    )).normalized()

    cam_data = bpy.data.cameras.new("StudioCam")
    cam_data.type = "PERSP"
    cam_data.lens = lens_mm
    cam_data.sensor_width = 36.0
    cam_data.clip_start = 0.05
    cam_data.clip_end = 200.0
    cam_obj = bpy.data.objects.new("StudioCam", cam_data)
    scene.collection.objects.link(cam_obj)
    scene.camera = cam_obj

    # Camera local basis (right, up, forward=-cam_dir)
    rot_q = (-cam_dir).to_track_quat("-Z", "Y")
    cam_rot_m = rot_q.to_matrix()
    cam_right = cam_rot_m @ Vector((1, 0, 0))
    cam_up = cam_rot_m @ Vector((0, 1, 0))

    # Iterative exact perspective fit so projected silhouette fills exactly `fill_ratio` of frame!
    tan_half = (cam_data.sensor_width * 0.5) / cam_data.lens  # square aspect
    dist = (max_v - min_v).length * 2.4 + 2.0

    for _ in range(5):
        cam_pos = center + cam_dir * dist
        xs, ys = [], []
        for p in pts:
            rel = p - cam_pos
            depth = -rel.dot(cam_dir)
            if depth <= 0.1:
                depth = 0.1
            nx = rel.dot(cam_right) / (depth * tan_half)
            ny = rel.dot(cam_up) / (depth * tan_half)
            xs.append(nx)
            ys.append(ny)
        min_x, max_x = min(xs), max(xs)
        min_y, max_y = min(ys), max(ys)

        # Recenter target in camera XY plane
        shift_x = (min_x + max_x) * 0.5
        shift_y = (min_y + max_y) * 0.5
        center = center + cam_right * (shift_x * dist * tan_half * 0.85) + cam_up * (shift_y * dist * tan_half * 0.85)

        span = max(max_x - min_x, max_y - min_y) * 0.5  # current normalized half-extent in [0..1]
        if span > 1e-4:
            dist *= (span / fill_ratio)

    cam_obj.location = center + cam_dir * dist
    cam_obj.rotation_euler = rot_q.to_euler()

    out_path.parent.mkdir(parents=True, exist_ok=True)
    scene.render.filepath = str(out_path)
    bpy.ops.render.render(write_still=True)

    return {
        "file": out_path.name,
        "dist": round(dist, 3),
        "res": [scene.render.resolution_x, scene.render.resolution_y],
    }
