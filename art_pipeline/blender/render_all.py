"""Master Blender 5.3.1 batch renderer for Kana Studio 3D tactile assets.

Usage inside Blender:
  blender-launcher.exe --background --factory-startup --python render_all.py
  blender-launcher.exe --background --factory-startup --python render_all.py -- --only ic3d_feat_kanji_block,badge3d_first_hanko --samples 96
"""

from __future__ import annotations

import json
import sys
import time
import traceback
from pathlib import Path

SCRIPT_DIR = Path(__file__).resolve().parent
if str(SCRIPT_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPT_DIR))

from build_app_icon import build_koko_app_icon
from build_badges import BADGE_BUILDERS
from build_features import FEATURE_BUILDERS
from build_ranks import RANK_BUILDERS

ALL_BUILDERS = {
    "ic_launcher_foreground": build_koko_app_icon,
    **FEATURE_BUILDERS,
    **BADGE_BUILDERS,
    **RANK_BUILDERS,
}


def parse_args() -> tuple[list[str] | None, int | None]:
    only = None
    samples = None
    argv = sys.argv
    if "--" in argv:
        extra = argv[argv.index("--") + 1 :]
        i = 0
        while i < len(extra):
            if extra[i] == "--only" and i + 1 < len(extra):
                only = [s.strip() for s in extra[i + 1].split(",") if s.strip()]
                i += 2
            elif extra[i] == "--samples" and i + 1 < len(extra):
                samples = int(extra[i + 1])
                i += 2
            else:
                i += 1
    return only, samples


def render_batch(only: list[str] | None = None, samples: int | None = None) -> dict:
    """Entry point callable directly from live Blender 5.3.1 MCP (`execute_blender_code`) OR CLI."""
    # Reload sibling modules cleanly so edits picked up mid-session take effect immediately
    import importlib
    import studio_common
    import build_app_icon
    import build_features
    import build_badges
    import build_ranks

    for mod in (studio_common, build_app_icon, build_features, build_badges, build_ranks):
        importlib.reload(mod)

    builders = {
        "ic_launcher_foreground": build_app_icon.build_koko_app_icon,
        **build_features.FEATURE_BUILDERS,
        **build_badges.BADGE_BUILDERS,
        **build_ranks.RANK_BUILDERS,
    }

    targets = list(builders.keys()) if not only else list(only)
    report = {
        "started_at": time.strftime("%Y-%m-%d %H:%M:%S"),
        "total": len(targets),
        "rendered": [],
        "errors": [],
    }
    t_all = time.time()

    for name in targets:
        if name not in builders:
            report["errors"].append({"name": name, "error": f"Unknown asset key: {name}"})
            continue
        t0 = time.time()
        try:
            fn = builders[name]
            res = fn(samples=samples) if samples is not None else fn()
            res["name"] = name
            res["sec"] = round(time.time() - t0, 2)
            report["rendered"].append(res)
            print(f"[OK] {name} -> {res['file']} ({res['sec']}s)", flush=True)
        except Exception:
            tb = traceback.format_exc()
            report["errors"].append({"name": name, "error": tb})
            print(f"[ERR] {name}:\n{tb}", flush=True)

    report["total_sec"] = round(time.time() - t_all, 2)
    report_path = SCRIPT_DIR / "render_report.json"
    report_path.write_text(json.dumps(report, indent=2), encoding="utf-8")
    print(
        f"DONE: {len(report['rendered'])}/{len(targets)} rendered in {report['total_sec']}s, errors={len(report['errors'])}",
        flush=True,
    )
    return report


def main() -> None:
    only, samples = parse_args()
    render_batch(only=only, samples=samples)


if __name__ == "__main__":
    main()
