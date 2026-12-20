# kana

Native Android Japanese study app built with Kotlin, Jetpack Compose, GPU AGSL Liquid Glass floating chrome, normalized SQLite v2 with Anki v3 FSRS-5 scheduling, 2,005 offline studio Japanese audio recordings, a 5-character lineless Bodymovin Lottie cast, and optional Firebase Google cloud sync.

No ads, no subscriptions, no hearts, and no chart-order recitation. Study 100% offline from day one, or sign in with Google to back up your progress privately across devices.

> **Install on Android:** Download `kana.apk` (`61.34 MB`, V1 + V2 + V3 signed) from [GitHub Releases](https://github.com/tomatoes-sh/kana/releases) (Android 8.0+ / API 26+, `arm64-v8a` & `armeabi-v7a`, `extractNativeLibs=true` for Pixel, Xiaomi MIUI/HyperOS, Samsung, and more).

## What `kana` is built to fix

Most learners who already know kana still get slowed down by two habits:
1. Mixing up lookalike twins (`ぬ` vs `め`, `わ` vs `れ` vs `ね`, `シ` vs `ツ`, `ソ` vs `ン`).
2. Reciting the gojuon chart in their head (`a-i-u-e-o, ka-ki-ku...`) just to recall one character.

`kana` attacks both habits first, then carries the same Anki-first spaced-repetition engine through a full JLPT `N5` to `N2` course and the `5,999`-card Core 2k/6k deck.

## Learning engine and cloud sync (`v4.1.0`)

- **Optional Google Sign-In and Cloud Firestore Enterprise sync (`kana-db`)**:
  - Dedicated first-launch sign-in screen (`Continue with Google` or zero-coercion `Continue offline`) plus a full Account & cloud sync section in Settings (`Sync now`, `Sign out`, and permanent in-app `Delete account`).
  - Uses Android Credential Manager with a Play Services fallback for MIUI and Android 10 to 12 devices.
  - Non-destructive merge reconciles offline study across devices (FSRS-5 card states, L0 to L5 kana mastery, personal mnemonics, confusion heatmaps, completed units, badges, stickers, custom `.apkg` decks, and review logs) via budget-bounded JSON chunks and server-side Firestore `db.pipeline()` queries protected by owner-only `firestore.rules`.
- **Study Encoding Cards before quizzing**: Every unit introduces unseen Kana, Kanji, Vocab, and Grammar with a fast encoding card first (auto-playing studio Japanese MP3, lookalike stroke hook or radical/grammar breakdown, and an `i+1` example sentence) so you never guess blind on Question 1.
- **Intraday active-recall ladder**: Every introduced item clears two distinct retrieval steps separated by 3+ cards inside the session:
  - Fast discrimination: bold side-by-side twin contrast cards, audio-to-glyph checks, and rapid **4x2 Tap-to-Match** rounds.
  - Active recall and production: built-in **Thumb-Zone Romaji Keypad** (no OS keyboard popups for 2-letter kana answers), interactive **Finger Stroke Canvas** on lookalike stroke hooks, and **Word-Tile `i+1` Sentence Builder** for JLPT grammar and vocabulary.
  - Adaptive intraday re-queue: any miss or slow hesitation (`> 4.0s`) resets combo and re-queues a fresh-format retry 3 cards ahead, alongside up to 20% spiral review of earlier weak items.
- **Clean pedagogy and zero spoilers**: Strict same-JLPT-level and same part-of-speech distractors across 8 grammatical buckets, dedicated **JLPT Breakdown Sheet** on every JLPT answer (separate from Kana **Socratic Lookalike Stroke** probes), hidden reading hints behind `[ふ]` (`Hard` grade cap when used), and zero unrelated Core vocab bleed inside themed JLPT units.
- **Bidirectional FSRS-5 Anki Review Studio**:
  - Normalized 28-column indexed SQLite v2 database with all `5,999` Core 2k/6k sentences in their dedicated deck plus paired **Recognition (JP to EN)** and **Recall (EN/Audio to JP)** sibling cards sharing a `noteId` with automatic Anki sibling burying.
  - Track-synced default deck (`Kana`, `JLPT N5` to `N2`, `Core 2k/6k`, `All decks`, or custom `.apkg` zstd decks), `New / Learn / Due` rolling counters, 3D perspective card flip (`FlipCard3D`), non-blocking `Undo` capsule, leech contrast drills after 4 lapses, and offline JSON backup/restore.
- **Full JLPT N5 to N2 course**: `208` Hiragana and Katakana across 3 stages, `52` confusion clusters, `38` non-serial kana units, `289` kana words, and `64` structured JLPT `N5` to `N2` units covering `493` kanji, `124` grammar patterns, `192` curated vocabulary words, `16` reading passages with kanji-only ruby furigana, and `5,999` Core 2k/6k cards.

## Design, Bodymovin cast, and motion

- **Hybrid iOS-26 Liquid Glass & tactile game craft**: Pure OLED Dark (`#000000`, `#1C1C1E`, `#2C2C2E`, `#3A3A3C`) and Warm Paper Light (`#FAF9F6`, `#FFFFFF`, `#EFECE6`), single Sunny Yuzu-Amber brand accent (`#FFB800` with `#8F4F00` Light / `#FFC42E` Dark inline inks), collapsing Large Titles with scroll-linked fade aprons, concentric corner radii (`r_in = max(0, r_out - pad)`), inset-grouped lists, tabular numerals (`tnum`), `R3.1` 3D beveled action controls, and an AGSL `RuntimeShader` 4-tab floating dock paired with a detached circular **Global Search** button.
- **Lineless v4 Bodymovin cast and procedural emblems**:
  - Selectable 5-character animated Lottie companion cast (`Hachi`, `Rei`, `Mina`, `Kenji`, `Poko`) with distinct voice profiles and reactions, plus 10 procedural `CandyEmblems`, visual lookalike stroke diagrams, and Goal Daruma progress eyes.
- **Spring physics, accessibility, and studio audio**: Spring-gliding tab pill, card-to-lesson zoom transitions, physical card deal and 3D flip, AX3 `1.35x` font-scale reflow via `AdaptiveAccessibilityRow`, dual Reduce Motion support (in-app toggle + OS animator scale), `2,005` offline Japanese MP3s (`1.0x` and `0.75x`), 44.1kHz PCM `AudioTrack` foley, and API 26+ hardware haptics.

## Project layout

```text
kana-app/
|-- app/src/main/java/app/kana/learn/
|   |-- audio/        # StudioAudioPlayer, BenchoFoleySynthesizer, HapticComposer (API 26+)
|   |-- data/         # CurriculumRepository, KanaDatabase (SQLite v2), .apkg & JSON backup
|   |-- engine/       # Fsrs5Engine, AntiSerialShuffler, DistractorEngine, SmartStudyPlanner, builders
|   |-- model/        # CurriculumModels, StateModels, AppContract, KanaAssets
|   |-- sync/         # GoogleAuthClient, CloudSyncMerger, FirestoreCloudSyncService, KanaCloudSyncController
|   `-- ui/
|       |-- glass/    # AGSL RuntimeShader LiquidGlassSurface, LiquidGlassNavPill, GlassSearchMorphBar
|       |-- lottie/   # KanaLottieView, CastStageView, Reduce Motion guards
|       |-- icons/    # KanaIcons, CandyEmblems
|       |-- theme/    # KanaDesignTokens, KanaMotionTokens, Theme
|       `-- ...       # AuthGate, Onboarding, Home, Path, Lesson, Review, Library, Search, Settings, Capsules
|-- app/src/main/assets/
|   |-- audio/        # 2,005 offline Japanese MP3s + manifest.json
|   |-- curriculum/   # kana_catalog.json, jlpt_curriculum.json, companions.json, core2k6k.json.gz
|   `-- lottie/       # Byte-budgeted v4 Bodymovin animations
|-- docs/specs/       # Gate 1 to Gate 6 design, voice, motion, and production audit docs
|-- firestore.rules   # Owner-only Cloud Firestore security rules for kana-db
`-- app/src/test/     # 130 JUnit + Robolectric + Roborazzi tests across 18 suites
```

## Build and verify locally

Requirements: Android SDK (`API 35`), JDK 17/21 (Gradle downloads the JDK 21 toolchain automatically for Robolectric unit tests via foojay resolver).

Run all 130 unit, FSRS-5, cloud-sync merge, anti-serial, distractor, copy, and Roborazzi tests:

```powershell
.\gradlew.bat testDebugUnitTest --console=plain
```

Build a signed release APK (`minSdk 26`, `targetSdk 35`; requires your own local `keystore.properties` and `.jks` keystore, kept out of git):

```powershell
.\gradlew.bat assembleRelease --console=plain
```
