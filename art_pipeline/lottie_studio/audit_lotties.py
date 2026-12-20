"""Static M07/M11/M12/M13 production auditor for all 8 Kana v4.0.0 Lottie assets."""
from __future__ import annotations

import json
import sys
from pathlib import Path
from typing import Any

STUDIO_DIR = Path(__file__).resolve().parent
ASSETS_DIR = STUDIO_DIR.parent.parent / "app" / "src" / "main" / "assets" / "lottie"

V4_SPECS: list[tuple[str, float, int, int, set[str], int]] = [
    # (filename, max_kb, expected_fps, expected_op, required_markers, max_animated_layers_or_0)
    ("correct_sparkle_burst.json", 5.0, 60, 24, set(), 4),
    ("streak_halo_burst.json", 5.0, 60, 40, set(), 4),
    ("cast_hachi_kitsune.json", 30.0, 30, 135, {"idle", "speak", "celebrate", "miss"}, 0),
    ("cast_rei_clerk.json", 30.0, 30, 135, {"idle", "speak", "celebrate", "miss"}, 0),
    ("cast_mina_commuter.json", 30.0, 30, 135, {"idle", "speak", "celebrate", "miss"}, 0),
    ("cast_kenji_chef.json", 30.0, 30, 135, {"idle", "speak", "celebrate", "miss"}, 0),
    ("cast_poko_tanuki.json", 30.0, 30, 135, {"idle", "speak", "celebrate", "miss"}, 0),
    ("reward_treasure_chest.json", 30.0, 30, 93, {"idle", "celebrate", "miss"}, 0),
]


def _check_prop_handles(prop: Any, path_desc: str, errors: list[str]) -> bool:
    """Return True if prop is animated; check M07 (0 linear) and M13 (0 y>1 or y<0)."""
    if not isinstance(prop, dict):
        return False
    if prop.get("x"):
        errors.append(f"Expression found at {path_desc}")
    if prop.get("a") != 1:
        return False
    kfs = prop.get("k", [])
    for idx, kf in enumerate(kfs):
        if not isinstance(kf, dict) or kf.get("h") == 1:
            continue
        o_obj = kf.get("o")
        i_obj = kf.get("i")
        if o_obj and i_obj:
            ox = o_obj["x"] if isinstance(o_obj["x"], list) else [o_obj["x"]]
            oy = o_obj["y"] if isinstance(o_obj["y"], list) else [o_obj["y"]]
            ix = i_obj["x"] if isinstance(i_obj["x"], list) else [i_obj["x"]]
            iy = i_obj["y"] if isinstance(i_obj["y"], list) else [i_obj["y"]]
            for v in oy + iy:
                if v > 1.0001 or v < -0.0001:
                    errors.append(f"M13 y-handle out of [0..1] ({v}) at {path_desc}[{idx}]")
            if all(v == 0.0 for v in ox + oy) and all(v == 1.0 for v in ix + iy):
                errors.append(f"M07 linear [0,0,1,1] handle at {path_desc}[{idx}]")
    return True


def _walk_shapes(items: list[dict[str, Any]], errors: list[str], stats: dict[str, int]) -> bool:
    any_anim = False
    for item in items:
        if not isinstance(item, dict):
            continue
        keys = list(item.keys())
        ty = item.get("ty")
        nm = item.get("nm", "?")
        if not ty or keys[0] != "ty":
            errors.append(f"M12 first key must be 'ty' on {nm}, got {keys[:3]}")
        if ty == "gr":
            it = item.get("it", [])
            if not it or it[-1].get("ty") != "tr":
                errors.append(f"M12 group '{nm}' missing trailing ty:'tr'")
            if _walk_shapes(it, errors, stats):
                any_anim = True
        elif ty == "tr":
            for k in ("p", "a", "s", "r", "o"):
                if _check_prop_handles(item.get(k), f"{nm}.{k}", errors):
                    any_anim = True
        elif ty == "sh":
            ks = item.get("ks", {})
            if ks.get("a") == 1:
                any_anim = True
                _check_prop_handles(ks, f"{nm}.ks", errors)
                for kf in ks.get("k", []):
                    v_count = len(kf["s"][0]["v"])
                    stats["max_verts"] = max(stats["max_verts"], v_count)
                    if v_count > 12:
                        errors.append(f"Path '{nm}' has {v_count} > 12 vertices")
            else:
                v_count = len(ks.get("k", {}).get("v", []))
                stats["max_verts"] = max(stats["max_verts"], v_count)
                if v_count > 12:
                    errors.append(f"Path '{nm}' has {v_count} > 12 vertices")
        elif ty in ("fl", "st"):
            if _check_prop_handles(item.get("o"), f"{nm}.o", errors):
                any_anim = True
            c_val = item.get("c", {}).get("k", [])
            if isinstance(c_val, list) and any(isinstance(c, (int, float)) and c > 1.01 for c in c_val):
                errors.append(f"M12 unnormalized color {c_val} in {nm}")
        elif ty == "tm":
            for k in ("s", "e", "o"):
                if _check_prop_handles(item.get(k), f"{nm}.{k}", errors):
                    any_anim = True
    return any_anim


def audit_spec(filename: str, max_kb: float, exp_fps: int, exp_op: int, req_markers: set[str], max_anim_layers: int) -> list[str]:
    path = ASSETS_DIR / filename
    errors: list[str] = []
    if not path.exists():
        return [f"Missing file: {path}"]
    raw_bytes = path.read_bytes()
    raw = raw_bytes.decode("utf-8")
    kb = len(raw_bytes) / 1024.0
    if "\u2014" in raw or "\u2013" in raw:
        errors.append("Contains forbidden em/en dash")
    if kb > max_kb:
        errors.append(f"M11 byte budget exceeded: {kb:.2f} KB > {max_kb:.1f} KB")

    data = json.loads(raw)
    if data.get("ddd", 0) != 0:
        errors.append("M12 composition ddd != 0")
    if data.get("fr") != exp_fps:
        errors.append(f"Expected {exp_fps}fps, got {data.get('fr')}")
    if data.get("op") != exp_op:
        errors.append(f"Expected op={exp_op}, got {data.get('op')}")

    marker_names = {m.get("cm") for m in data.get("markers", [])}
    missing = req_markers - marker_names
    if missing:
        errors.append(f"Missing markers: {sorted(missing)}")

    stats = {"layers": len(data.get("layers", [])), "anim_layers": 0, "bones": 0, "max_verts": 0}
    for layer in data.get("layers", []):
        nm = layer.get("nm", "?")
        if layer.get("ddd", 0) != 0:
            errors.append(f"M12 3D layer '{nm}'")
        if layer.get("ef"):
            errors.append(f"M12 effect/blur found on '{nm}'")
        if layer.get("tt") in (3, 4):
            errors.append(f"M12 Luma matte found on '{nm}'")
        if layer.get("ty") == 3:
            stats["bones"] += 1
        layer_anim = False
        ks = layer.get("ks", {})
        for k in ("p", "a", "s", "r", "o"):
            if _check_prop_handles(ks.get(k), f"{nm}.ks.{k}", errors):
                layer_anim = True
        if layer.get("ty") == 4:
            if _walk_shapes(layer.get("shapes", []), errors, stats):
                layer_anim = True
        if layer_anim:
            stats["anim_layers"] += 1

    if max_anim_layers > 0 and stats["anim_layers"] > max_anim_layers:
        errors.append(f"M11 animated layers {stats['anim_layers']} > {max_anim_layers}")

    status = "PASS" if not errors else "FAIL"
    print(
        f"[{status}] {filename:28s} | {kb:5.2f}/{max_kb:4.1f} KB | "
        f"{stats['layers']:2d}L ({stats['anim_layers']:2d} anim, {stats['bones']} bones) | "
        f"maxV={stats['max_verts']:2d} | {exp_fps}fps/{exp_op}f | markers={sorted(marker_names)}"
    )
    for err in errors:
        print(f"       ERROR: {err}")
    return errors


def main() -> None:
    all_errors: list[str] = []
    for spec in V4_SPECS:
        all_errors.extend(audit_spec(*spec))
    if all_errors:
        print(f"\nAudit FAILED with {len(all_errors)} error(s).")
        sys.exit(1)
    print("\nAll 8 Kana v4.0.0 Lottie assets passed M07/M11/M12/M13 static audit!")


if __name__ == "__main__":
    main()
