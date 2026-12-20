# Gate 1: Design Brief (Kana v4.0.0)

> Filled strictly before writing screen code or tokens. Concrete nouns, verbs, and numeric constants only. Zero em or en dashes.

---

## 1. Product Anchor

| Field | Entry |
| :--- | :--- |
| **App / Feature Name** | `kana` (Kana to JLPT N2 Spaced-Repetition Japanese App) |
| **Primary Platform** | `[x] [Android]` (`Kotlin 2.x + Jetpack Compose`, `minSdk 26`, `targetSdk 35`) |
| **Secondary Platforms** | `[x] None` (iOS 26 Liquid Glass HIG ergonomics adapted explicitly to `[Android]` Compose) |
| **Target User** | Self-directed Japanese learners who recognize kana on a chart yet confuse lookalikes (`ぬ/め`, `シ/ツ`, `ソ/ン`) and want fast offline recall from Kana through JLPT N2 (`493` kanji, `124` grammar patterns, `5,999` Core sentences) during `5-10 min` daily sessions. |
| **Core Job to Be Done** | When I have `5-10` spare minutes on my phone, I want to drill lookalike kana, themed JLPT units, and FSRS-5 review cards with immediate tactile feedback, so I recognize Japanese at sight speed without reciting the gojuon chart. |
| **Screens in Scope** | Onboarding, Diagnostic + Summary, Home (`Today`), Path (winding trail + gates), Lesson (12 exercise kinds + Socratic reveal + Complete), Full Gamified Anki/FSRS Review, Library (Kanji, Grammar, Kana Map, Mix-ups) + Global Search, Settings + Keepsake Shelf. |

---

## 2. One-Sentence Design Thesis

> **Thesis:** This app feels like a pocket Japanese flashcard deck paired with tactile arcade buttons, built for `6`-minute daily commute sessions, prioritizing `>= 10:1` study glyph contrast and `90ms` 3D bevel button feedback over social feeds, ads, and decorative background wallpaper.

---

## 3. Three Personality Traits -> Visible UI Consequences

| # | Trait | Visible UI Consequence (Exact Number, Control, or Rule) | What This Explicitly Rules Out |
| :---: | :--- | :--- | :--- |
| 1 | **Tactile** | `R3.1` `4dp` extruded bottom lip collapses to `0dp` while button face translates `+4dp` in `90ms cubic-bezier(0.2, 0, 0, 1)` and rebounds with `spring(dampingRatio = 0.72f, stiffness = 1218f)` (`110ms` press release, `response = 0.18s`) + `t = 0ms` medium impact haptic. | Flat `300ms` CSS-style ease fades, sluggish uninterruptible transitions, and zero-feedback static boxes. |
| 2 | **Legible** | Study kana/kanji sit on solid `#FFFFFF` (Light) or `#1C1C1E` (OLED Dark) plates at `>= 10:1` contrast, `<= 4` semantic UI text sizes per screen plus dedicated study glyph scale, `>= 48x48dp` `[Android]` touch targets, and `0` Liquid Glass behind study text. | Translucent glass cards over scrolling text, Seigaiha wave wallpaper behind content, and nested card-in-card borders. |
| 3 | **Plainspoken** | Sentence-case labels everywhere, `1-3` word verb-led buttons, tabular `.tabular()` numerals on all counts/intervals/timers, and `0` exclamation marks outside completed milestones. | Textbook robot phrasing (`"Encode this word"`), ASCII arrow labels (`"Got it ->"`), streak guilt nudges, and all `22` banned AI phrases. |

---

## 4. Visual Direction (Forced-Choice Menus + Logged Overrides)

### A. Palette Recipe
- `[x]` **2. Warm Paper & Deep Teal (Surface Stack Base)** adapted via explicit user override to **Sunny Yuzu-Amber Brand Accent + Pure OLED Dark Stack**:
  - Light Surface Stack: `#FAF9F6` canvas -> `#FFFFFF` L1 plate -> `#EFECE6` L2 nested tile -> `#E4DFD6` L3 active.
  - Dark Surface Stack (Apple OLED ladder): `#000000` Base -> `#1C1C1E` L1 plate -> `#2C2C2E` L2 nested tile -> `#3A3A3C` L3 active.
  - Brand Primary Accent (`1` hue): Sunny Yuzu-Amber `#FFB800` face / `#D99400` `4dp` lip / `#1A1200` foreground (`10.72:1` AAA); Light inline text `#8F4F00` (`6.39:1` AA on `#FFFFFF`, `6.07:1` on `#FAF9F6`, `5.42:1` on `#EFECE6`); Dark inline text `#FFC42E` (`12.9:1` on `#000000`, `10.5:1` on `#1C1C1E`, `8.5:1` on `#2C2C2E`).
  - Semantic Game Tokens (used strictly on Path/Lesson/Review SRS states): Wakaba Green `#58CC02` (`#0B2200` ink `8.09:1`), Electric Sky `#1CB0F6` (`#052133` ink `6.75:1`), Tangerine `#FF9600` (`#241100` ink `8.33:1`), Coral Red `#D92626` (`#FFFFFF` ink `4.93:1`), Berry `#CE82FF` (`#1F0733` ink `7.27:1`).

### B. Typography Pairing
- `[x]` **5. Licensed Custom Display + System/Body Pairing (`<= 2` UI Font Families)** (`SIL OFL` bundled Japanese fonts):
  - Display / UI Headings & Buttons: `Zen Maru Gothic` (`Regular / Medium / Bold / Black`, SIL OFL).
  - Body Copy & Printed Kana/Kanji Study Glyphs: `Zen Kaku Gothic New` (`Regular / Medium / Bold`, SIL OFL).
  - Optional Study-Glyph-Only Handwriting Toggle in Settings: `Klee One` (`Regular / SemiBold`, SIL OFL), never used for UI chrome.
  - Floor: `>= 13sp` across all `4` locked UI text sizes (`32sp` screen hero, `22sp` card/section display, `16sp` headline/body/subhead differentiated by weight & family, `13sp` footnote/caption/intervals) + dedicated study glyph hero scale (`52sp-104sp`).

### C. Primary Surface Mode
- `[x]` Adaptive System (follows Android OS Light and OLED Dark appearance automatically, with 3-way `System / Light / Dark` switch in Settings).

### D. Navigation Chrome
- `[x]` Floating iOS 26 AGSL Liquid Glass 4-Tab Capsule (`Home`, `Path`, `Review`, `Library`) + `8dp` gap + detached circular `48x48dp` `Search` glass button (`<= 5` destinations, `0` overlapping FABs).

---

## 5. One Signature Element (Pick 1 of 5 Axes)

- `[x]` **Axis E: Bespoke Duolingo-Style Mixed Human + Animal Personality Cast (`E1` Extended per User Request)**

| Field | Exact Specification |
| :--- | :--- |
| **Exact Mechanism** | 5 lineless flat-geometric Bodymovin Lottie rigs (`<= 12` vertices/limb, `>= 6px` overlapping joints, `+12%` flat tint highlight, `18%` inverse-scaling ground shadow, `<= 30 KB` minified JSON, 4 named markers `idle`, `speak`, `celebrate`, `miss`) paired with `R3.1` `4dp` tactile bevel controls. |
| **Where It Appears** | (1) Onboarding, Home Today Card, and Empty/Queue-Clear states (`30fps` calm `idle`); (2) Path trailheads, Lesson speech-bubble stage, and Gamified Anki Review companion strip (`speak` / `celebrate` / `miss`). Never placed inside flashcard front text or data rows. |

---

## 6. Reference Specimens (`skills/production-app-design/references/specimens.md`)

| Specimen ID | Real App & Screen | Exact Pattern Borrowed | Intentional Adaptation for `kana` |
| :---: | :--- | :--- | :--- |
| `S01` | Apple Music: Home Browse | 4-tab floating Liquid Glass capsule + `8-10dp` gap + detached circular `Search` glass pill; 1-word `Today` Large Title with zero fake greeting; concentric nested card radii. | Map tabs to `Home`, `Path`, `Review`, `Library` + detached `Search`; replace album carousel with 1 primary `TodayUnitCard` + compact Anki queue summary. |
| `S04` | Apple Fitness: Summary & Activity | Pure OLED `#000000 -> #1C1C1E -> #2C2C2E` 3-tier dark surface elevation + `.tabular()` monospace digits on live counters (`1,552`, timers, progress). | Apply 3-tier OLED ladder across all dark screens and enforce `.tabular()` on streaks, FSRS intervals (`1m`, `6m`, `4d`), and speed-round clocks. |
| `S28` | Gentler Streak: Home & Recovery | Calm positive All-Done / Rest state (`"Reviews clear for today"`) completely distinct from first-run `0`-item empty state, with zero guilt or streak-shaming. | Use distinct `All-Done` (reviews finished today) vs `Empty Deck` (`0` cards imported) vs `Learning Cooldown` (`1m/10m` intraday step waiting) states on `Review`. |

---

## 7. Hard Restraint Budget Lock

- `[x]` Brand accent hues: **`1`** (`#FFB800` fill / `#8F4F00` Light ink / `#FFC42E` Dark ink; semantic SRS/quiz game states logged as override below).
- `[x]` UI font families: **`2`** (`Zen Maru Gothic` + `Zen Kaku Gothic New`; `Klee One` strictly for user-toggled study glyphs).
- `[x]` Distinct UI text sizes per screen: **`<= 4`** (plus dedicated study glyph plate size on exercise/flashcard screens).
- `[x]` Top-level compact tabs: **`4` + `1` detached Search = `5`** (`Home`, `Path`, `Review`, `Library`, `Search`).
- `[x]` Primary filled CTAs visible per viewport: **`1`** (except the 4-way FSRS grading bar after flipping a review card, logged below).
- `[x]` Minimum touch target: **`>= 48x48dp`** (`[Android]` equivalent of `>= 44x44pt` iOS).
- **User-Requested Overrides**:
  1. Target platform is native `[Android]` Jetpack Compose (`kana-app`), mapping iOS 26 HIG rules explicitly to Android Compose (`WindowInsets`, `48dp` targets, AGSL shaders).
  2. User explicitly requested Sunny Yuzu-Amber (`#FFB800`) flagship mascot/accent paired with vibrant Duolingo candy colors (`Wakaba Green`, `Sky Blue`, `Tangerine`, `Coral Red`, `Berry`) and `R3.1` 3D-lipped buttons inside `Path`, `Lesson`, and **Full Gamified `Review` Mode** (4 color-coded `Again / Hard / Good / Easy` buttons after card flip + live reacting cast companion + combo meter).
