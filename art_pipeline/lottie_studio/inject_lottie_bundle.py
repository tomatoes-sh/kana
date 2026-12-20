"""Inject the exact compiled Android assets/lottie/*.json files directly into
duolingo_lottie_inline.html and duolingo_lottie_studio.html so the live 60fps
interactive HTML showcases execute 1:1 exact Bodymovin JSON with zero drift.
"""
from __future__ import annotations

import json
from pathlib import Path

STUDIO_DIR = Path(__file__).resolve().parent
ASSETS_DIR = STUDIO_DIR.parent.parent / "app" / "src" / "main" / "assets" / "lottie"
BRAIN_DIR = Path(r"C:\Users\gpart\.gemini\antigravity\brain\7c5c095f-3052-4442-b611-37334b0df60b")

KEYS = [
    "shiba_duo_rig",
    "kurama_streak_phoenix",
    "skill_loop_trap",
    "lesson_complete_hanko",
    "story_konbini_onigiri",
]
PLACEHOLDER = "/*__LOTTIE_BUNDLE__*/ {}"


def main() -> None:
    bundle = {}
    for k in KEYS:
        p = ASSETS_DIR / f"{k}.json"
        bundle[k] = json.loads(p.read_text(encoding="utf-8"))
    payload = json.dumps(bundle, separators=(",", ":"), ensure_ascii=True)
    assert "\u2014" not in payload and "\u2013" not in payload

    for html_name in ("duolingo_lottie_inline.html", "duolingo_lottie_studio.html"):
        hp = BRAIN_DIR / html_name
        src = hp.read_text(encoding="utf-8")
        assert PLACEHOLDER in src, f"Placeholder missing in {hp}"
        out = src.replace(PLACEHOLDER, payload, 1)
        hp.write_text(out, encoding="utf-8")
        print(f"Injected 5 exact Lottie JSONs into {html_name} ({len(out.encode('utf-8')) / 1024:.1f} KB)")


if __name__ == "__main__":
    main()
