# Gates 1 to 3: Motion Briefs, Tech Decisions, and Animation Spec Sheets (Kana v4.0.0)

> Locked before authoring Lottie JSON or Compose animation code. Every duration, travel, scale, easing curve, byte budget, haptic offset, and Reduce Motion fallback is numeric. Zero unquantified vague adjectives, zero em/en dashes, zero `y > 1.0` Lottie Bezier handles (`M13`).

---

## 1. Hybrid 3-Tier Tech Decision Summary (Gate 2)

Following `app-motion-animation/references/tech-decision.md` and `duolingo-teardown.md`:
1. **Native Jetpack Compose Springs & Bezier Curves (`0 KB` asset overhead)**: Used for single-component UI transitions `<= 420ms` (`R3.1` 3D bevel button collapse, `R1.1` feedback banner slide-up, `R2.1` retract, `R4.3` progress bar advance + tip ring, `R5.1` damped horizontal error shake, `R6.1` gold streak bar color shift, `R7.2` skeleton pulse, `R8.2` floating `Start` tooltip bob). Keeps 120Hz gesture interruption and TalkBack focus intact.
2. **Micro-UI Lottie `.json` (`<= 5.0 KB`, `60 fps`, `<= 4` animated layers)**: Used for radial multi-star bursts (`correct_sparkle_burst.json`, `streak_halo_burst.json`).
3. **Spot & Cast Lottie `.json` (`<= 30.0 KB` minified, `30 fps`, named markers `idle`, `speak`, `celebrate`, `miss`)**: Used for our 5-member mixed Human + Animal cast (`cast_hachi_kitsune`, `cast_rei_clerk`, `cast_mina_commuter`, `cast_kenji_chef`, `cast_poko_tanuki`) and `reward_treasure_chest`.
   - **Logged Override (`M02`)**: Native Android `lottie-compose:6.6.2` is bundled with zero extra `.so` WASM/NDK weight; using marker-driven minified Lottie JSON (`<= 30 KB` per rig, `4` named clips) instead of adding `rive-android` native C++ binaries keeps the universal APK compatible with Xiaomi Redmi Note 10 Lite (MIUI) and Pixel devices without increasing binary size.

---

## 2. Native Compose Motion Specs (Gate 3)

### N1. Tactile 3D Bevel Collapse (`R3.1`)
- **Brief**: Event = User presses primary CTA, path puck, quiz keycap, or Anki grade button. Emotion = Immediate physical keycap click without input delay. Numeric trait = `4dp` bevel collapses to `0dp` in `90ms`, rebounds in `110ms`, `0` blur. Recipes = `R3.1` + `R3.2`.
- **Duration**: `90ms` down, `110ms` release (`stiffness = 1218f`, `dampingRatio = 0.72f`, matching exact SwiftUI `response = 0.18s`; Press band `80-120ms` down / `100-160ms` up).
- **Haptic & Sound**: `HapticCue.CLICK` (medium impact) + `FoleySound.TICK` at `t = 0ms` on press down.
- **Reduce Motion Fallback**: `0dp` vertical travel while preserving static `4dp` lip height (zero layout jump); button face darkens by `16%` toward `#000000` (or lightens `+16%` on dark neutral surfaces) over `80ms`.

| Time (ms) | Layer | Property | From | To | Easing | Principle |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `0 -> 90` | Button face | `offsetY` | `0 dp` | `+4 dp` | `cubic-bezier(0.2, 0, 0, 1)` | Tactile bevel compression |
| `0 -> 90` | Bottom 3D lip | `visible height` | `4 dp` | `0 dp` | `cubic-bezier(0.2, 0, 0, 1)` | Physical detent |
| `release 0 -> 110` | Button face | `offsetY` | `+4 dp` | `0 dp` | `spring(dampingRatio=0.72f, stiffness=1218f)` | Elastic settle (`response=0.18s`) |
| `release 0 -> 110` | Bottom 3D lip | `visible height` | `0 dp` | `4 dp` | `cubic-bezier(0.2, 0, 0, 1)` | Lip restoration |

### N2. Feedback Banner & Socratic Sheet Reveal (`R1.1` + `R2.1`)
- **Brief**: Event = Quiz answer evaluated (`REVEALED_CORRECT`, `SOCRATIC_PROBE`, `REVEALED_WRONG`). Emotion = Grounded confirmation in thumb zone. Recipes = `R1.1` + `R2.1`.
- **Duration**: `240ms` enter, `180ms` exit (`0%` overshoot on exit).
- **Haptic & Sound**: Correct = `HapticCue.SUCCESS` + `FoleySound.PAID` @ `t = 60ms`; Wrong = `HapticCue.ERROR` + `FoleySound.BUMP` @ `t = 0ms`.
- **Reduce Motion Fallback**: `opacity: 0 -> 100%` in `120ms`, `translateY = 0dp`.

| Time (ms) | Layer | Property | From | To | Easing | Principle |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `0 -> 240` | Banner container | `translateY` | `+100%` | `0%` | `cubic-bezier(0.16, 1, 0.3, 1)` | Fast-out entrance |
| `60 -> 220` | Status badge (`+60ms`) | `scale` | `0.60` | `1.08` | `cubic-bezier(0.22, 1, 0.36, 1)` | Staggered overshoot |
| `220 -> 300` | Status badge | `scale` | `1.08` | `1.00` | `cubic-bezier(0.4, 0, 0.2, 1)` | Damped settle |
| `exit 0 -> 180` | Banner container | `translateY` | `0%` | `+100%` | `cubic-bezier(0.4, 0, 1, 1)` | Fast zero-overshoot exit |

### N3. Lesson Progress Advance, Tip Pulse & Gold Streak (`R4.3` + `R6.1`)
- **Brief**: Event = Correct answer increments lesson progress (`>= 5` triggers Gold Streak). Emotion = Tangible forward momentum. Recipes = `R4.3` + `R6.1`.
- **Duration**: `420ms` standard advance; `680ms` gold streak halo.
- **Haptic & Sound**: Standard = synced with `R4.1` @ `t = 60ms`; `5x` streak = `HapticCue.TICK` @ `60ms` + `HapticCue.SUCCESS` @ `220ms`.
- **Reduce Motion Fallback**: Direct progress width update + `120ms` color tint, `0` ring expansion.

| Time (ms) | Layer | Property | From | To | Easing | Principle |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `0 -> 300` | Progress bar fill | `scaleX` | `prev` | `next` | `cubic-bezier(0.22, 1, 0.36, 1)` | Main action |
| `100 -> 380` | Tip pulse ring (`+100ms`) | `scale` | `0.50` | `2.10` | `cubic-bezier(0.16, 1, 0.3, 1)` | Secondary follow-through |
| `160 -> 420` | Tip pulse ring | `opacity` | `85%` | `0%` | `cubic-bezier(0.4, 0, 1, 1)` | Opacity clear |

### N4. Wrong Answer Damped Shake (`R5.1`)
- **Brief**: Event = User picks wrong kana or JLPT option. Emotion = Firm non-punishing correction. Recipes = `R5.1` + `R1.1`.
- **Duration**: `340ms`, `0` vertical bounce.
- **Haptic & Sound**: `HapticCue.ERROR` + `FoleySound.BUMP` @ `t = 0ms`.
- **Reduce Motion Fallback**: `2dp` Coral border + inline error icon fade (`120ms`), `translateX = 0dp`.

| Time (ms) | Layer | Property | From | To | Easing | Principle |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `0 -> 60 -> 130 -> 200 -> 270 -> 340` | Prompt / Keycap | `translateX` | `0 -> -8 -> +8 -> -5 -> +3 -> 0 dp` | `0 dp` | `cubic-bezier(0.4, 0, 0.2, 1)` | Damped decay |

### N5. Floating `Start` Path Tooltip Bob (`R8.2`) & Skeleton Pulse (`R7.2`)
- **Tooltip (`R8.2`)**: `1400ms` loop, `translateY: -3dp -> +4dp -> -3dp`, `cubic-bezier(0.45, 0.05, 0.55, 0.95)`, `0` haptics, frozen at `0dp` under Reduce Motion.
- **Skeleton (`R7.2`)**: `1400ms` loop, `alpha: 1.00 -> 0.55 -> 1.00`, `cubic-bezier(0.45, 0.05, 0.55, 0.95)`, `0` haptics, static `0.85` surface tint under Reduce Motion.

---

## 3. Lottie Asset Spec Sheets (Gate 3)

> All Lottie keyframe handles stay strictly inside `[0.0 .. 1.0]` (`M13`); every overshoot uses an explicit peak keyframe followed by a settle keyframe.

### L1. `correct_sparkle_burst.json` (`R4.1`)
- **Canvas / FPS / Duration**: `160 x 160 px`, `60 fps`, `24 frames` (`400ms`), `playOnce`.
- **Budget**: `<= 5.0 KB` raw minified JSON, `<= 4` animated layers (`star_lead`, `star_sec_a` `+33ms`, `star_sec_b` `+67ms`).
- **Haptic / Sound**: `HapticCue.SUCCESS` + `FoleySound.PAID` @ `t = 60ms`.
- **Reduce Motion**: Hidden (`0` burst particles); static green checkmark icon + border (`120ms` opacity).
- **Accessibility**: `.clearAndSetSemantics {}` (decorative; parent keycap announces `"Correct"`).
- **Feature Safety**: `0` expressions, `0` 3D, `0` blurs, `0` Luma mattes, `0` `y > 1.0` handles.

| Time (ms) | Frame (@60) | Layer | Property | From | To | Easing (Lottie `o -> i`) | Principle |
| :--- | :---: | :--- | :--- | :--- | :--- | :--- | :--- |
| `0 -> 83` | `0 -> 5` | `star_lead` | `scale` | `0%` | `115%` | `[0.16,1] -> [0.3,1]` | Explicit overshoot pop |
| `0 -> 217` | `0 -> 13` | `star_lead` | `position` | `(80, 80)` | `(114, 46)` | `[0.16,1] -> [0.3,1]` | Radial burst |
| `83 -> 200` | `5 -> 12` | `star_lead` | `scale` | `115%` | `95%` | `[0.4,0] -> [0.2,1]` | Damped settle |
| `200 -> 400` | `12 -> 24` | `star_lead` | `scale` / `opacity` | `95% / 100%` | `0% / 0%` | `[0.55,0] -> [1,0.45]` | Pinpoint exit |
| `33 -> 133 -> 400` | `2 -> 8 -> 24` | `star_sec_a` (`+33ms`) | `scale` / `rot` | `0% / 0 deg` | `102% -> 0% / +35 deg` | `[0.16,1] -> [0.3,1]` / `[0.55,0] -> [1,0.45]` | Staggered trail |
| `67 -> 167 -> 400` | `4 -> 10 -> 24` | `star_sec_b` (`+67ms`) | `scale` / `rot` | `0% / 0 deg` | `96% -> 0% / -30 deg` | `[0.16,1] -> [0.3,1]` / `[0.55,0] -> [1,0.45]` | Staggered trail |

### L2. `streak_halo_burst.json` (`R6.1`)
- **Canvas / FPS / Duration**: `160 x 160 px`, `60 fps`, `40 frames` (`667ms`), `playOnce`.
- **Budget**: `<= 5.0 KB` raw minified JSON, `4` animated layers (`halo_ring`, `spark_top` `+67ms`, `spark_left` `+83ms`, `spark_right` `+100ms`).
- **Haptic / Sound**: `HapticCue.TICK` @ `60ms` + `HapticCue.SUCCESS` @ `220ms`.
- **Reduce Motion**: Static Yuzu gold streak pill cross-fade (`150ms`), `0` halo expansion.
- **Accessibility**: `.clearAndSetSemantics {}`.

| Time (ms) | Frame (@60) | Layer | Property | From | To | Easing (Lottie `o -> i`) | Principle |
| :--- | :---: | :--- | :--- | :--- | :--- | :--- | :--- |
| `0 -> 67` | `0 -> 4` | `halo_ring` | `scale` | `58%` | `52%` | `[0.4,0] -> [0.2,1]` | Anticipation compress |
| `67 -> 483` | `4 -> 29` | `halo_ring` | `scale` | `52%` | `235%` | `[0.16,1] -> [0.3,1]` | Fast-out halo expansion |
| `167 -> 533` | `10 -> 32` | `halo_ring` | `opacity` | `90%` | `0%` | `[0.4,0] -> [1,1]` | Opacity clear |
| `67 -> 200 -> 583` | `4 -> 12 -> 35` | `spark_top` (`+67ms`) | `position Y` / `scale` | `(80,76) / 0%` | `(80,26) / 112% -> 0%` | `[0.16,1] -> [0.3,1]` / `[0.55,0] -> [1,0.45]` | Staggered burst |
| `83 -> 217 -> 617` | `5 -> 13 -> 37` | `spark_left` (`+83ms`) | `position` / `scale` | `(76,80) / 0%` | `(32,52) / 104% -> 0%` | `[0.16,1] -> [0.3,1]` / `[0.55,0] -> [1,0.45]` | Staggered burst |
| `100 -> 233 -> 667` | `6 -> 14 -> 40` | `spark_right` (`+100ms`) | `position` / `scale` | `(84,80) / 0%` | `(128,52) / 104% -> 0%` | `[0.16,1] -> [0.3,1]` / `[0.55,0] -> [1,0.45]` | Staggered burst |

### L3. Five Mixed Human + Animal Cast Rigs (`cast_hachi_kitsune`, `cast_rei_clerk`, `cast_mina_commuter`, `cast_kenji_chef`, `cast_poko_tanuki`)
- **Recipes**: `R8.1` (`idle`), `R6.3` / `T4` (`celebrate`), `R5.3` (`miss`), plus `speak` viseme beat.
- **Canvas / FPS / Timeline**: `320 x 320 px`, `30 fps`, `135 frames` (`4500ms` total container divided into `4` named Bodymovin markers):
  - `idle`: `f0 -> f72` (`2400ms`, loop)
  - `speak`: `f72 -> f96` (`800ms`, loop while audio plays)
  - `celebrate`: `f96 -> f123` (`900ms`, `playOnce`, Reward band `600-1400ms`)
  - `miss`: `f123 -> f135` (`400ms`, `playOnce`, Error band `240-420ms`)
- **Budget**: Every cast rig **`<= 30.0 KB` raw minified JSON** (`<= 12` vertices/path, `>= 6px` overlapping joints, flat tint + `+12%` highlight + `18%` `ground_shadow`, `0` black marker strokes, `0` expressions, `0` `y > 1.0` handles).
- **Preload / Lifecycle**: Cached via `LottieCompositionCache`, paused on `ON_STOP` / `onDisappear`, frozen at frame `0` (eyes open, neutral stance) under Reduce Motion.

| Marker | Time (ms) | Frame (@30) | Layer | Property | From | To | Easing (Lottie `o -> i`) | Principle |
| :--- | :--- | :---: | :--- | :--- | :--- | :--- | :--- | :--- |
| `idle` | `0 -> 1200 -> 2400` | `0 -> 36 -> 72` | `root_ground` | `pos Y` / `scaleY` | `0 / 100%` | `+3px / 98% -> 0 / 100%` | `[0.45,0.05] -> [0.55,0.95]` | Sinusoidal breath |
| `idle` | `67 -> 1267 -> 2400` | `2 -> 38 -> 72` | `head` / `arms` (`+67ms`) | `rotation` | `-2 deg` | `+2 deg -> -2 deg` | `[0.45,0.05] -> [0.55,0.95]` | Secondary follow-through |
| `idle` | `1933 -> 2000 -> 2100` | `58 -> 60 -> 63` | `eyes` | `scaleY` | `100%` | `10% -> 100%` | `[0.4,0] -> [1,1]` / `[0.16,1] -> [0.3,1]` | Biological blink (`67ms/100ms`) |
| `speak` | `0 -> 133 -> 800` | `72 -> 76 -> 96` | `torso` | `rotation` | `0 deg` | `-4 deg -> 0 deg` | `[0.22,1] -> [0.36,1]` | Attentive speak lean |
| `speak` | `67 -> 200 -> 800` | `74 -> 78 -> 96` | `head` (`+67ms`) | `rotation` | `0 deg` | `-5 deg -> 0 deg` | `[0.22,1] -> [0.36,1]` | Head trail lag |
| `speak` | `0 -> 800` | `72 -> 96` | `mouth_visemes` | `opacity` (`1f` cut) | `closed` | `A -> O -> smile -> closed` | Hold / `1f` hard cut (`0` ghosting) | Discrete lip-sync |
| `celebrate` | `0 -> 100` | `96 -> 99` | `root_ground` | `scale` / `pos Y` | `100%,100% / 0` | `108%,92% / +5px` | `[0.4,0] -> [0.2,1]` | Anticipation squash |
| `celebrate` | `100 -> 333` | `99 -> 106` | `root_ground` | `scale` / `pos Y` | `108%,92% / +5px` | `94%,107% / -22px` | `[0.16,1] -> [0.3,1]` | Launch stretch apex |
| `celebrate` | `100 -> 333 -> 567` | `99 -> 106 -> 113` | `ground_shadow` | `scale` | `100%` | `72% -> 106%` | `[0.16,1] -> [0.3,1]` | Inverse height shadow |
| `celebrate` | `167 -> 400 -> 633` | `101 -> 108 -> 115` | `arms` / `head` (`+67ms`) | `rotation` | `0 deg` | `+24/-24 deg -> 0 deg` | `[0.22,1] -> [0.36,1]` | Staggered gesture lag |
| `celebrate` | `333 -> 567 -> 900` | `106 -> 113 -> 123` | `root_ground` | `scale` / `pos Y` | `94%,107% / -22px` | `106%,94% / +4px -> 100%,100% / 0` | `[0.4,0] -> [0.2,1]` | Landing squash & settle |
| `miss` | `0 -> 67` | `123 -> 125` | `root_ground` | `scaleY` / `brows` | `100% / 0` | `97% / knit +4px` | `[0.4,0] -> [0.2,1]` | Anticipation dip |
| `miss` | `67 -> 167 -> 267 -> 400` | `125 -> 128 -> 131 -> 135` | `head` (`+67ms`) | `rotation` | `0 deg` | `-9 -> +8 -> -3 -> 0 deg` | `[0.4,0] -> [0.2,1]` | Damped head-shake (`0` bounce) |

### L4. `reward_treasure_chest.json` (`R6.2`)
- **Canvas / FPS / Timeline**: `320 x 320 px`, `30 fps`, `93 frames` (`3100ms` total divided into `3` markers: `idle` `f0->f48` `1600ms`, `celebrate` `f48->f81` `1100ms`, `miss` `f81->f93` `400ms`).
- **Budget**: `<= 30.0 KB` raw minified JSON.
- **Haptic / Sound**: `HapticCue.CLICK` @ `90ms` + `HapticCue.SUCCESS` + `FoleySound.LANDED` @ `280ms`.
- **Reduce Motion**: Static open chest + Wakaba crest + fanned gems at `progress = 62f / 93f` (`0.667`, inside `celebrate` marker `f48..80`, exposed as `KanaLottieAssets.REWARD_CHEST_OPEN_PROGRESS`), `150ms` opacity fade; primary `"Continue"` CTA active by `700ms`.

| Marker | Time (ms) | Frame (@30) | Layer | Property | From | To | Easing (Lottie `o -> i`) | Principle |
| :--- | :--- | :---: | :--- | :--- | :--- | :--- | :--- | :--- |
| `idle` | `0 -> 800 -> 1600` | `0 -> 24 -> 48` | `chest_root` | `scale` / `pos Y` | `100%,100% / 0` | `102%,98% / +2px -> start` | `[0.45,0.05] -> [0.55,0.95]` | Calm idle breathe |
| `celebrate` | `0 -> 100` | `48 -> 51` | `chest_root` | `scale` | `100%, 100%` | `108%, 91%` | `[0.4,0] -> [0.2,1]` | Anticipation squash |
| `celebrate` | `100 -> 300 -> 433` | `51 -> 57 -> 61` | `chest_lid` | `scale` / `pos Y` | `100% / 0` | `114% / -28px -> 100% / -20px` | `[0.16,1] -> [0.3,1]` / `[0.4,0] -> [0.2,1]` | Explicit overshoot pop |
| `celebrate` | `200 -> 500 -> 867` | `54 -> 63 -> 74` | `gem_fan` (`+100ms`) | `pos` / `scale` / `op` | `center / 0% / 100%` | `upper arc +90px / 108% -> 0% / 0%` | `[0.16,1] -> [0.3,1]` / `[0.55,0] -> [1,0.45]` | Staggered token fan |
| `celebrate` | `233 -> 467 -> 1100` | `55 -> 62 -> 81` | `hanko_seal` (`+133ms`) | `scale` / `pos Y` | `0% / +12px` | `115% -> 97% -> 100% / -54px` | `[0.16,1] -> [0.3,1]` / `[0.4,0] -> [0.2,1]` | Crest overshoot & hold |
| `miss` | `0 -> 100 -> 200 -> 300 -> 400` | `81 -> 84 -> 87 -> 90 -> 93` | `chest_root` | `rotation` / `pos X` | `0 deg / 0` | `-6 -> +5 -> -3 -> 0 deg` | `[0.4,0] -> [0.2,1]` | Locked rattle (`0` bounce) |
