"""Build all 8 Kana v4.0.0 production Lottie JSON files (minified) into app/src/main/assets/lottie/."""
from __future__ import annotations

from pathlib import Path

from lottie_core import write_minified_lottie
from rig_cast_all import (
    build_cast_hachi_kitsune,
    build_cast_kenji_chef,
    build_cast_mina_commuter,
    build_cast_poko_tanuki,
    build_cast_rei_clerk,
)
from rig_micro_bursts import build_correct_sparkle_burst, build_streak_halo_burst
from rig_reward_chest import build_reward_treasure_chest

STUDIO_DIR = Path(__file__).resolve().parent
ASSETS_DIR = STUDIO_DIR.parent.parent / "app" / "src" / "main" / "assets" / "lottie"


def main() -> None:
    builders = [
        ("correct_sparkle_burst.json", build_correct_sparkle_burst),
        ("streak_halo_burst.json", build_streak_halo_burst),
        ("cast_hachi_kitsune.json", build_cast_hachi_kitsune),
        ("cast_rei_clerk.json", build_cast_rei_clerk),
        ("cast_mina_commuter.json", build_cast_mina_commuter),
        ("cast_kenji_chef.json", build_cast_kenji_chef),
        ("cast_poko_tanuki.json", build_cast_poko_tanuki),
        ("reward_treasure_chest.json", build_reward_treasure_chest),
    ]
    for filename, fn in builders:
        comp = fn()
        out_path = ASSETS_DIR / filename
        nbytes = write_minified_lottie(out_path, comp)
        print(f"Built {filename:28s} -> {nbytes / 1024.0:5.2f} KB ({nbytes} B)")


if __name__ == "__main__":
    main()
