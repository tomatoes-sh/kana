# Gate 3: Voice Sheet (Kana v4.0.0)

> Filled before writing UI strings or rewriting `companions.json`. Zero banned phrases, zero em/en dashes, zero raw OS emojis in UI chrome, zero ASCII `"->"` arrows on buttons.

---

## 1. Voice Posture

- `[x]` **5. Friendly Companion** (inside Onboarding, Cast speech bubbles, Empty states, and Lesson Complete) paired with **1. Calm Utility** (on navigation headers, FSRS intervals, Library lists, and Settings rows).

---

## 2. Grammar & Formatting Locks

| Rule | Choice |
| :--- | :--- |
| **Casing** | `[x]` Sentence case everywhere (`0` Title Case drift on buttons, section headers, banners, or empty states; single-word proper nouns `Kana`, `Path`, `JLPT N5`, `Anki` keep standard capitalization). |
| **Exclamation Marks** | `[x]` Max `1` on genuine completed unit or gate milestone only (`0` on errors, empty states, settings, or utility cards). |
| **Contractions (`you're`, `can't`)** | `[x]` Allowed in natural companion dialogue; plain direct phrasing in labels. |
| **Numbers & Units** | `[x]` Tabular numerals (`.tabular()`) + exact domain units (`"6 min"`, `"12 due"`, `"4d"`, `"2.1s median"`, `"121 kanji"`). |
| **Emoji in UI Chrome** | `[x]` `0` raw OS emojis as icons, badges, or button prefixes (use Tier 1 optical `KanaIcons` and Tier 2 `CandyEmblems`). |
| **Dashes & ASCII Arrows** | `[x]` `0` em dashes (`\u2014`), `0` en dashes (`\u2013`), and `0` ASCII `"->"` strings inside button labels. |

---

## 3. Three Concrete Voice Do / Don't Pairs

| # | Screen / Moment | Never Write (AI / Robotic) | Write Instead (Human + Concrete Domain Noun/Number) |
| :---: | :--- | :--- | :--- |
| 1 | **Study Intro CTA & Header** | `"Encode this word"` / `"Got it ->"` | `"New word · N5"` / `"Start practice"` |
| 2 | **Lookalike Miss Reveal** | `"Oops! You're doing amazing! Keep going!"` | `"You picked め. This was ぬ. Watch the closed loop at the bottom-right tail."` |
| 3 | **Empty Mix-Ups Tab** | `"Nothing here yet! Dive in to unlock stats!"` | `"No kana mix-ups logged yet."` / CTA: `"Test kana speed"` |

---

## 4. Domain Glossary (Consistency Lock)

| Concept | Exact Term Used in UI | Banned Synonyms |
| :--- | :--- | :--- |
| **Learning unit** | `Unit` | `Module`, `Quest`, `Episode` |
| **Spaced repetition card** | `Card` / `Review` | `Flash-item`, `Memory block` |
| **Lookalike pair error** | `Mix-up` | `Failure`, `Confusion error` |
| **Repeat-lapse card (4+)** | `Leech` / `Tricky pair` | `Problem item`, `Hard bug` |
| **Time unit** | `min`, `s`, `m`, `d` (`"6 min"`, `"10m"`, `"4d"`) | `~5 mins`, `soon`, `a bit` |

---

## 5. Button Verb Bank (1-3 Words, Leading Concrete Verb)

| Button Role | Exact Label (1-3 Words) | Resulting Action |
| :--- | :--- | :--- |
| **Start Path Unit** | `Start Unit 1` | Launches active unit lesson |
| **Start Diagnostic** | `Test kana speed` | Launches 30-prompt timed kana diagnostic |
| **Skip Diagnostic** | `Skip to Path` | Enters chosen track Path immediately |
| **Intro Card Advance** | `Start practice` / `Continue` | Moves from intro card into active recall |
| **Submit Typed / Cloze** | `Check answer` | Evaluates current typed or assembled answer |
| **Flip Flashcard** | `Show answer` | Reveals back of FSRS review card |
| **FSRS Grades** | `Again` / `Hard` / `Good` / `Easy` *(FSRS-5 standard override)* | Standard Anki FSRS-5 grading triggers |
| **Chapter Guide** | `Read guide` | Opens chapter grammar and vocab overview |
| **Clear Search** | `Clear search` | Resets empty search query |
| **Practice Leeches** | `Practice mix-ups` | Starts contrast drill on weak kana pairs |
| **Queue Clear Next** | `Open Path` | Navigates to next Path unit when reviews are clear |
| **Cooldown Override** | `Review ahead` | Pulls intraday learning cards due within learn-ahead window |
| **Import Retry** | `Try file again` | Re-opens document picker after invalid `.apkg` / JSON |
| **Destructive Reset** | `Reset progress` | Permanently clears local progress after confirmation |
| **Dismiss / Safe Exit** | `Cancel` / `Keep editing` / `Discard note` | Non-coercive dialog dismissal |

---

## 6. Core Screen Copy Drafts

| Copy Slot | Drafted String |
| :--- | :--- |
| **Onboarding Headline** | `"Read Japanese at sight speed"` |
| **Onboarding Subtitle** | `"Drill lookalike kana, themed JLPT N5 to N2 units, and real FSRS-5 reviews offline."` |
| **Empty State (Empty Deck)** | `"This deck has 0 cards"` / `"Import an Anki .apkg deck or switch back to Core 6k."` / CTA: `"Open Path"` |
| **Empty State (All-Done Reviews)** | `"Reviews clear for today"` / `"You finished 14 cards. Your memory did the work."` / CTA: `"Open Path"` |
| **Empty State (Learning Cooldown)** | `"Next learning card in 4m"` / `"Short gaps build recall faster than back-to-back repeats."` / CTA: `"Review ahead"` |
| **Empty State (Mix-Ups)** | `"No kana mix-ups logged yet"` / `"Finish the 2-minute speed check or a unit to map your lookalike traps."` / CTA: `"Test kana speed"` |
| **Search Zero-Results** | `"No results for \"[query]\""` / `"Check spelling or try romaji, kana, or English."` / CTA: `"Clear search"` |
| **Inline Import Error** | `"Could not read that deck file. Pick a standard .apkg or Kana JSON backup."` / CTA: `"Try file again"` |
| **Offline Status** | `"100% offline on this phone"` (all 2,005 studio audio MP3s and 5,999 cards bundled locally) |
| **Destructive Reset Dialog** | `"Reset all local progress?"` / `"Clears mastery levels, FSRS history, streak, and personal mnemonics on this device."` / Buttons: `"Reset progress"` + `"Cancel"` |
| **Unsaved Mnemonic Dialog** | `"Discard unsaved note?"` / `"Your mnemonic for ぬ has not been saved yet."` / Buttons: `"Discard note"` + `"Keep editing"` |

---

## 7. 22-Phrase Banned Copy Scan

Scanned all drafted strings against all 22 banned patterns (`Unlock`, `Elevate`, `Seamless`, `Supercharge`, `Effortlessly`, `Revolutionize`, `"Your all-in-one"`, `"Welcome to"`, `"Oops!"`, `"Something went wrong"`, `Submit`, `"Click here"`, `"Dive in"`, `"next level"`, `"Get Started"`, `"AI-Powered"`, `"Ready to crush your goals"`, `"You're doing amazing!"`, `"Limited Time Offer"`, `"Priority 24/7 VIP Support"`, bare `"Loading..."`, `"User 1" / "John Doe" / "Alex"`):

- `[x]` **Verified:** `0 / 22` banned phrases present.
- `[x]` **Specificity check:** Every headline, button, empty state, and error references concrete Japanese study nouns (`kana`, `mix-ups`, `.apkg`, `FSRS-5`, `Unit`, `learning card`) or tabular counts.
