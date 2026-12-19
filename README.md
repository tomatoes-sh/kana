# kana

Native Android Japanese study app built with Kotlin, Jetpack Compose, AGSL Liquid Glass shaders, offline SQLite FSRS-5 scheduling, studio Japanese audio, and local Blender 3D / indie studio artwork.

No backend, no login, no ads, no hearts, and no chart-order recitation. Everything runs locally on your phone.

## What `kana` is built to fix

Most learners who already "know" kana still run into two stubborn habits:
1. Mixing up lookalike twins (`ぬ` vs `め`, `わ` vs `れ` vs `ね`, `シ` vs `ツ`, `ソ` vs `ン`).
2. Reciting the gojuon chart in their head (`a-i-u-e-o, ka-ki-ku...`) to pull up one character.

`kana` attacks both habits directly, then carries the same spaced-repetition engine through a full JLPT `N5` to `N2` course.

## Core learning loop

- **Anti-serial drills everywhere**: Every diagnostic, lesson, distractor list, and review batch shuffles characters so adjacent gojuon neighbors never appear back-to-back. The chart exists only inside a collapsed reference drawer in Library.
- **2-minute placement check**: Starts with 30 shuffled, timed kana prompts with answers hidden until the end, saving realistic `L0` to `L5` starting tiers and ranking your exact mix-up pairs.
- **Socratic miss probes**: Missing a lookalike never just flashes the answer. First you pick the visual difference between two options, then inspect both glyphs large side by side (`"You chose め. This was ぬ."`), and face the same character again later in the session. Three misses in a day opens a personal mnemonic box that stores your own wording.
- **Strict mastery and Torii gates**: Character levels (`L0` to `L5`) only climb after independent checks including a 1+ day time gap, and drop one tier on a miss. Katakana stays locked behind a Torii gate until all 71 Hiragana base and voiced characters reach `L4+` and pass a shuffled gate test at `95%+` with median recall under `3.0s`.
- **True FSRS-5 + Anki v3 deck review**: 19-parameter FSRS-5 memory scheduling (`Again`, `Hard`, `Good`, `Easy`), intraday learning steps, daily new-card caps, bury/suspend/flags, 1-tap Undo, automatic leech contrast drills after 4 lapses, 14-day review forecast, JSON backup/restore, and an offline `.apkg` importer (supporting modern `collection.anki21b` zstd decks).
- **Full JLPT N5 to N2 course**:
  - `208` Hiragana and Katakana across 3 stages (`A` base, `B` voiced, `C` yoon), `52` confusion clusters, `38` non-serial kana units, and `289` kana-only words.
  - `64` structured JLPT `N5`, `N4`, `N3`, and `N2` units covering `493` kanji with radicals and readings, `124` grammar guides with contrast formations, `192` curated vocabulary items, `16` reading passages with inline kanji-only furigana and Japanese Kinsoku Shori line-wrapping, and `5,999` Core 2k/6k cards.

## Craft, audio, and art direction

- **Sunlit Washi (Light) & Kyoto Lantern (Dark)**: Warm cream porcelain (`#FAF6F0` / `#FFFFFF`) and Kyoto twilight slate (`#10131C` / `#1A2030`). Study glyphs sit on solid `>= 10:1` plates (`96sp+` on lesson prompts), never directly on translucent glass.
- **Typography**: Bundles 9 authentic Japanese TTF fonts (`Zen Maru Gothic`, `Zen Kaku Gothic New`, and a toggleable `Klee One` classroom handwriting font).
- **Real GPU Liquid Glass**: Android 13+ (`API 33+`) AGSL `RuntimeShader` bevel refraction, RGB chromatic dispersion, and specular Fresnel rims on the floating bottom navigation pill and header controls, with clean frosted fallbacks on Android 10 to 12 and Reduce Motion.
- **Offline studio voice + tactile foley**: Bundles `2,005` Japanese MP3 recordings with pitch-preserved `0.75x` slow playback, paired with a zero-latency 44.1kHz PCM `AudioTrack` foley synthesizer and Android `VibrationEffect.Composition` hardware haptics.
- **Blender 5.3.1 & Indie Studio Art**: 29 local transparent RGBA 3D Blender renders (adaptive launcher icon, 6 feature icons, 12 gachapon enamel badges, 10 mastery and JLPT track emblems), 2 local Blender EEVEE H.264 celebration loops, and 63 custom 2D thick-marker die-cut stickers and stylized 3D tabletop dioramas.

## Project layout

```text
kana-app/
|-- app/src/main/java/app/kana/learn/
|   |-- audio/        # StudioAudioPlayer, BenchoFoleySynthesizer, HapticComposer
|   |-- data/         # CurriculumRepository, KanaDatabase (SQLite), .apkg & JSON backup
|   |-- engine/       # Fsrs5Engine, AntiSerialShuffler, DistractorEngine, MasteryEngine, GateEvaluator
|   |-- model/        # CurriculumModels, StateModels, KanaAssets
|   `-- ui/           # AGSL glass, custom icons, Home, Path, Lesson, Review, Library, Settings
|-- app/src/main/assets/
|   |-- audio/        # 2,005 offline Japanese MP3s + manifest.json
|   |-- curriculum/   # kana_catalog.json, jlpt_curriculum.json, companions.json, core2k6k.json.gz
|   `-- videos/       # celebrate_koko.mp4, celebrate_cast.mp4
|-- app/src/main/res/
|   |-- drawable-nodpi/  # 93 Blender 3D + indie studio PNG drawables
|   `-- font/            # 9 bundled Japanese TTF fonts
|-- app/src/test/        # 63 JUnit + Robolectric + Roborazzi tests across 7 suites
`-- art_pipeline/        # Reproducible Blender 5.3.1 & asset QC Python scripts
```

## Build and verify locally

Requirements: Android SDK (`API 35`), JDK 17/21 (Gradle downloads JDK 21 toolchain automatically for Robolectric unit tests via foojay resolver).

Run all 63 unit, curriculum, furigana, asset, copy, and 24-screen Roborazzi tests:

```powershell
.\gradlew.bat testDebugUnitTest --console=plain
```

Build a debug APK:

```powershell
.\gradlew.bat assembleDebug --console=plain
```

Build a signed release APK (requires your own local `keystore.properties` and `.jks` keystore, both kept out of git):

```powershell
.\gradlew.bat assembleRelease --console=plain
```
