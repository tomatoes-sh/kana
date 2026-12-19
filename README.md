# kana

Native Android Japanese study app built with Kotlin, Jetpack Compose, AGSL Liquid Glass shaders, normalized SQLite v2 with Anki v3 FSRS-5 scheduling, 2,005 offline studio Japanese audio recordings, and tactile Japanese study-craft artwork.

No backend, no login, no ads, no hearts, and no chart-order recitation. Everything stays locally on your phone.

> **Install on Android:** Download `kana.apk` from [GitHub Releases](https://github.com/tomatoes-sh/kana/releases) (Android 10+ / API 29+).

## What `kana` is built to fix

Most learners who already know kana still get slowed down by two habits:
1. Mixing up lookalike twins (`ぬ` vs `め`, `わ` vs `れ` vs `ね`, `シ` vs `ツ`, `ソ` vs `ン`).
2. Reciting the gojuon chart in their head (`a-i-u-e-o, ka-ki-ku...`) just to recall one character.

`kana` targets both habits first, then carries the same spaced-repetition engine through a full JLPT `N5` to `N2` course and the `5,999`-card Core 2k/6k deck.

## Core learning loop

- **Anti-serial drills everywhere**: Every diagnostic, lesson, distractor list, and review batch shuffles characters so adjacent gojuon neighbors never appear back-to-back. The chart exists only inside a collapsed reference drawer in Library.
- **2-minute placement check**: Runs 30 shuffled, timed kana prompts with answers hidden until the end, setting realistic `L0` to `L5` starting tiers and ranking your exact mix-up pairs.
- **Socratic miss probes + live stroke anatomy**: Missing a lookalike never just flashes the answer. First you pick the visual difference between two options, then inspect both glyphs side by side with a live animated stroke-anatomy Canvas (`LookalikeStrokeCanvas`) highlighting the exact loop, tail, or stroke angle (`"You picked め. This was ぬ."`), and face the character again later in the session. Three misses in a day opens a personal mnemonic box that stores your own wording.
- **Strict mastery and Torii gates**: Character levels (`L0` to `L5`) only climb after independent checks including a 1+ day time gap, and drop one tier on a miss. Katakana stays locked behind a Torii gate until all 71 Hiragana base and voiced characters reach `L4+` and pass a shuffled gate test at `95%+` with median recall under `3.0s`.
- **True Anki v3 + FSRS-5 Review Studio**:
  - Normalized 28-column indexed SQLite v2 storage seeding all `5,999` Core 2k/6k cards plus anti-serial Kana and completed JLPT unit items.
  - Iconic 3-counter live queue bar (**New** Blue, **Learn** Red, **Due** Green) with unique `introducedDay` new-card caps, 4:1 review-to-new interleaving, sibling burying, 45s learn-ahead cooldown with manual study-ahead override, and an interactive Anki scheduling guide.
  - Full 19-parameter FSRS-5 scheduling across `NEW -> LEARNING (1m, 10m) -> REVIEW (days) -> LAPSE / RELEARNING (10m)`, inline grade action hints (`Reset`, `Hold step`, `Step 2`, `Graduate`), 3D perspective card flip (`FlipCard3D`), directional fly-off gestures, floating non-blocking `Undo` capsule, leech contrast drills after 4 lapses, 14-day review forecast, JSON backup/restore, and an offline `.apkg` importer (supporting modern `collection.anki21b` zstd decks).
- **Full JLPT N5 to N2 course**:
  - `208` Hiragana and Katakana across 3 stages (`A` base, `B` voiced, `C` yoon), `52` confusion clusters, `38` non-serial kana units, and `289` kana-only words.
  - `64` structured JLPT `N5`, `N4`, `N3`, and `N2` units covering `493` kanji with radicals and readings, `124` grammar guides with contrast formations, `192` curated vocabulary items, `16` reading passages with inline kanji-only furigana and Japanese Kinsoku Shori line-wrapping, and `5,999` Core 2k/6k cards.

## Mobile design, motion, and craft direction

- **Phone-first typography and tonal elevation**: Built on the iOS HIG phone scale (`34sp` collapsing Large Title, `17sp` Body/Headline, `15sp` Subhead, `13sp` Footnote, `>= 11sp` floor, tabular `tnum` numerals, and Accessibility `fontScale >= 1.3x` reflow), `.insetGrouped` lists with `0.5dp` text-aligned hairlines, warm grouped Light Mode (`#F4F1EA` -> `#FFFFFF` -> `#EDE8DF`), and True OLED Dark Mode (`#000000` -> `#1C1C1E` -> `#2C2C2E` -> `#3A3A3C`). Study glyphs sit on high-contrast `>= 10:1` plates (`96sp+` on lesson prompts), never directly on translucent glass.
- **Japanese typography**: Bundles 9 Japanese TTF fonts (`Zen Maru Gothic`, `Zen Kaku Gothic New`, and a toggleable `Klee One` classroom handwriting font).
- **GPU Liquid Glass chrome**: Android 13+ (`API 33+`) AGSL `RuntimeShader` refraction and Fresnel specular rims confined strictly to floating navigation, header, and bottom thumb-zone search chrome, with clean opaque fallbacks on Android 10 to 12 and Reduce Motion.
- **Interruptible spring physics**: Spatial tab and lesson transitions, 3D perspective card flip with specular sheen, digit-rolling counters, damped error shake, and `Reduce Motion` opacity cross-fade fallbacks.
- **Offline studio voice + tactile foley**: Bundles `2,005` Japanese MP3 recordings with pitch-preserved `0.75x` slow playback, paired with a zero-latency 44.1kHz PCM `AudioTrack` foley synthesizer and Android `VibrationEffect.Composition` hardware haptics.
- **Japanese study-craft art & Goal Daruma**: Tactile study desk heroes, carved hinoki woodblocks, kintsugi bowls for leech repair, paulownia card boxes, 12 distinct craft milestone keepsakes, and a Goal Daruma whose left sumi eye is painted when you start a track and right eye when you finish it.

## Project layout

```text
kana-app/
|-- app/src/main/java/app/kana/learn/
|   |-- audio/        # StudioAudioPlayer, BenchoFoleySynthesizer, HapticComposer
|   |-- data/         # CurriculumRepository, KanaDatabase (SQLite v2), .apkg & JSON backup
|   |-- engine/       # Fsrs5Engine, FsrsAnalytics, AntiSerialShuffler, DistractorEngine, MasteryEngine
|   |-- model/        # CurriculumModels, StateModels, AppContract, KanaAssets
|   `-- ui/           # Theme, AGSL glass, FlipCard3D, LookalikeStrokeCanvas, DarumaEyeCanvas, screens
|-- app/src/main/assets/
|   |-- audio/        # 2,005 offline Japanese MP3s + manifest.json
|   |-- curriculum/   # kana_catalog.json, jlpt_curriculum.json, companions.json, core2k6k.json.gz
|   `-- videos/       # Local celebration loops
|-- app/src/main/res/
|   |-- drawable-nodpi/  # Tactile Japanese craft scenes, emblems, keepsakes, and banners
|   `-- font/            # 9 bundled Japanese TTF fonts
|-- app/src/test/        # 104 JUnit + Robolectric + Roborazzi tests across 9 suites
`-- art_pipeline/        # Reproducible asset alpha extraction, mipmap, and QC Python scripts
```

## Build and verify locally

Requirements: Android SDK (`API 35`), JDK 17/21 (Gradle downloads the JDK 21 toolchain automatically for Robolectric unit tests via foojay resolver).

Run all 104 unit, Anki v3 FSRS-5, SQLite v2, curriculum, furigana, asset, copy, and phone Roborazzi tests:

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
