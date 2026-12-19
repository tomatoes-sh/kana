# kana

Native Android Japanese study app built with Kotlin, Jetpack Compose, iOS-26 style smoked/frosted floating Liquid Glass chrome, normalized SQLite v2 with Anki v3 FSRS-5 scheduling, 2,005 offline studio Japanese audio recordings, and hand-coded flat 2D thick-marker Japanese animal rigs and study zine stamps.

No backend, no login, no ads, no hearts, and no chart-order recitation. Everything stays locally on your phone.

> **Install on Android:** Download `kana.apk` (`61.8 MB`, V1 + V2 + V3 signed) from [GitHub Releases](https://github.com/tomatoes-sh/kana/releases) (Android 8.0+ / API 26+, `arm64-v8a` & `armeabi-v7a` for Pixel, Xiaomi MIUI/HyperOS, Samsung, and more). If upgrading from an older debug build, uninstall the prior build once before installing `v3.0.0`.

## What `kana` is built to fix

Most learners who already know kana still get slowed down by two habits:
1. Mixing up lookalike twins (`ぬ` vs `め`, `わ` vs `れ` vs `ね`, `シ` vs `ツ`, `ソ` vs `ン`).
2. Reciting the gojuon chart in their head (`a-i-u-e-o, ka-ki-ku...`) just to recall one character.

`kana` attacks both habits first, then carries the same Anki-first spaced-repetition engine through a full JLPT `N5` to `N2` course and the `5,999`-card Core 2k/6k deck.

## Proven Anki-first learning loop (`v3.0.0`)

- **Study Encoding Cards before quizzing**: Every unit introduces unseen Kana, Kanji, Vocab, and Grammar with a fast encoding card first (auto-playing studio Japanese MP3, hand-drawn lookalike hook or radical/grammar breakdown, and an `i+1` example sentence) so you never guess blind on Question 1.
- **Intraday active-recall ladder**: Every introduced item clears two distinct retrieval steps separated by 3+ cards inside the session:
  - Fast discrimination: bold `52sp` side-by-side twin contrast cards, audio-to-glyph checks, and rapid **4x2 Tap-to-Match** rounds.
  - Active recall and production: built-in **Thumb-Zone Romaji Keypad** (no OS keyboard popups for 2-letter kana answers), interactive **Finger Stroke Canvas** on lookalike stroke hooks, and **Word-Tile `i+1` Sentence Builder** for JLPT grammar and vocabulary.
  - Adaptive intraday re-queue: any miss or slow hesitation (`> 4.0s`) resets combo and re-queues a fresh-format retry 3 cards ahead, alongside up to 20% spiral review of earlier weak items.
- **Clean pedagogy and zero spoilers**: Strict same-JLPT-level and same part-of-speech distractors across 8 grammatical buckets, dedicated **JLPT Breakdown Sheet** on every JLPT answer (separate from Kana **Socratic Lookalike Stroke** probes), hidden reading hints behind `[ふ]` (`Hard` grade cap when used), and zero unrelated Core vocab bleed inside themed JLPT units.
- **Bidirectional FSRS-5 Anki Review Studio**:
  - Normalized 28-column indexed SQLite v2 database with all `5,999` Core 2k/6k sentences in their dedicated deck plus paired **Recognition (`JP -> EN`)** and **Recall (`EN/Audio -> JP`)** sibling cards sharing a `noteId` with automatic Anki sibling burying.
  - Track-synced default deck (`Kana`, `JLPT N5` to `N2`, `Core 2k/6k`, `All decks`, or custom `.apkg` zstd decks), iconic `New / Learn / Due` rolling counters, 3D perspective card flip (`FlipCard3D`), non-blocking `Undo` capsule, leech contrast drills after 4 lapses, and JSON backup/restore.
- **Full JLPT N5 to N2 course**: `208` Hiragana and Katakana across 3 stages, `52` confusion clusters, `38` non-serial kana units, `289` kana words, and `64` structured JLPT `N5` to `N2` units covering `493` kanji, `124` grammar patterns, `192` curated vocabulary words, `16` reading passages with kanji-only ruby furigana, and `5,999` Core 2k/6k cards.

## Design, hand-crafted 2D marker art, and motion

- **Apple iOS-26 native craft**: Pure Apple OLED Dark (`#000000` -> `#1C1C1E` -> `#2C2C2E`) and Warm Paper Light (`#FAF9F6` -> `#FFFFFF` -> `#F2EFE9`), single restrained Vermilion brand accent (`#D72B1F` / `#FF453A`), collapsing `34sp` Large Titles with scroll-linked top/bottom fade aprons, concentric corner radii (`r_in = max(0, r_out - pad)`), `.insetGrouped` lists with `0.5dp` text-aligned hairlines (`56dp` inset), tabular numerals (`tnum`), and a smoked/frosted 4-tab floating dock paired with a detached circular **Global Search** button that morphs cleanly above the keyboard.
- **Zero AI raster images**: Purged all AI-generated PNGs and videos in favor of hand-coded Compose Canvas/Vector flat 2D thick-black-marker zine art with warm off-white die-cut sticker borders:
  - Living animated companion cast selectable in Settings: **Shiba** (Japanese dog), **Kurama** (nine-tailed kitsune fox), **Tanuki**, **Maneki** (calico cat), and **Tsuru** (paper crane).
  - 16 hand-drawn flat-marker Japanese chapter stamps, 12 milestone keepsake stamps, visual lookalike memory hook diagrams (`ぬ` noodle loop vs `め`, `シ` vs `ツ`, `ソ` vs `ン`), and matte sumi-ink Goal Daruma eyes.
- **Tactile spring motion and studio audio**: Spring-gliding tab pill, card-to-lesson zoom transitions, physical card deal and 3D flip, combo badges with ink-spark bursts, live stroke-path animation, `2,005` offline Japanese MP3s (`1.0x` and `0.75x`), 44.1kHz PCM `AudioTrack` foley, and API 26+ hardware haptics (with full `Reduce Motion` fallbacks).

## Project layout

```text
kana-app/
|-- app/src/main/java/app/kana/learn/
|   |-- audio/        # StudioAudioPlayer, BenchoFoleySynthesizer, HapticComposer (API 26+)
|   |-- data/         # CurriculumRepository, KanaDatabase (SQLite v2), .apkg & JSON backup
|   |-- engine/       # Fsrs5Engine, AntiSerialShuffler, DistractorEngine, Kana/JlptSessionBuilder
|   |-- model/        # CurriculumModels, StateModels, AppContract, KanaAssets
|   `-- ui/
|       |-- art/      # Hand-coded 2D marker animals (Shiba, Kurama, Tanuki, Maneki, Tsuru) & stamps
|       |-- glass/    # Smoked/frosted LiquidGlassSurface, LiquidGlassNavPill, GlassSearchMorphBar
|       |-- motion/   # RollingNumberText, ComboStreakBadge, InkSparkBurst, CardDealContainer
|       `-- ...       # Home, Path, Lesson stages, Review, Library, GlobalSearch, Settings, Keepsakes
|-- app/src/main/assets/
|   |-- audio/        # 2,005 offline Japanese MP3s + manifest.json
|   `-- curriculum/   # kana_catalog.json, jlpt_curriculum.json, companions.json, core2k6k.json.gz
|-- app/src/main/res/
|   |-- drawable/     # Vector adaptive launcher icon (Shiba)
|   `-- font/         # 9 bundled Japanese TTF fonts (Zen Maru Gothic, Zen Kaku Gothic New, Klee One)
`-- app/src/test/     # 112 JUnit + Robolectric + Roborazzi tests across 10 suites
```

## Build and verify locally

Requirements: Android SDK (`API 35`), JDK 17/21 (Gradle downloads the JDK 21 toolchain automatically for Robolectric unit tests via foojay resolver).

Run all 112 unit, Anki-first course, FSRS-5 sibling, spoiler-free, copy, and Roborazzi tests:

```powershell
.\gradlew.bat testDebugUnitTest --console=plain
```

Build a signed release APK (`minSdk 26`, `targetSdk 35`; requires your own local `keystore.properties` and `.jks` keystore, kept out of git):

```powershell
.\gradlew.bat assembleRelease --console=plain
```
