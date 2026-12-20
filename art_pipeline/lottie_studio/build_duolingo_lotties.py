"""Build all 5 Stage-1 Duolingo-grade Bodymovin Lottie JSON showcase assets.

Emits compact, spec-valid 512x512 @ 60fps (240 frames, 4 named markers) Lottie JSON files into:
  app/src/main/assets/lottie/
"""
from __future__ import annotations

import json
import sys
from pathlib import Path

STUDIO_DIR = Path(__file__).resolve().parent
if str(STUDIO_DIR) not in sys.path:
    sys.path.insert(0, str(STUDIO_DIR))

from rig_hanko_chest import build_lesson_complete_hanko_lottie
from rig_kurama import build_kurama_lottie
from rig_onigiri import build_onigiri_lottie
from rig_shiba import build_shiba_lottie
from rig_skill_loop import build_skill_loop_trap_lottie

OUT_DIR = STUDIO_DIR.parent.parent / "app" / "src" / "main" / "assets" / "lottie"


def main() -> None:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    builders = [
        ("shiba_duo_rig.json", build_shiba_lottie),
        ("kurama_streak_phoenix.json", build_kurama_lottie),
        ("skill_loop_trap.json", build_skill_loop_trap_lottie),
        ("lesson_complete_hanko.json", build_lesson_complete_hanko_lottie),
        ("story_konbini_onigiri.json", build_onigiri_lottie),
    ]
    for filename, fn in builders:
        data = fn()
        text = json.dumps(data, separators=(",", ":"), ensure_ascii=True)
        assert "\u2014" not in text and "\u2013" not in text, f"Dash found in {filename}"
        out_path = OUT_DIR / filename
        out_path.write_text(text, encoding="utf-8")
        kb = len(text.encode("utf-8")) / 1024.0
        print(f"Wrote {out_path.name:30s} | {kb:5.1f} KB | {len(data['layers']):2d} layers | {data['op']}f @ {data['fr']}fps")


if __name__ == "__main__":
    main()
