package app.kana.learn

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import app.kana.learn.data.CurriculumRepository
import app.kana.learn.engine.SessionBuilders
import app.kana.learn.model.AnswerPhase
import app.kana.learn.model.AppUiState
import app.kana.learn.model.CardFlag
import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.DeckSummary
import app.kana.learn.model.ExerciseKind
import app.kana.learn.model.FsrsMemoryState
import app.kana.learn.model.GateProgressStatus
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.LessonMode
import app.kana.learn.model.LessonOption
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import app.kana.learn.model.MasteryRecord
import app.kana.learn.model.NavTab
import app.kana.learn.model.ReviewStatsSummary
import app.kana.learn.model.ReviewUiState
import app.kana.learn.model.SrsCard
import app.kana.learn.model.SrsGrade
import app.kana.learn.model.SrsState
import app.kana.learn.model.StudyTrack
import app.kana.learn.model.UserSettings
import app.kana.learn.ui.capsules.CapsuleShelfContent
import app.kana.learn.ui.components.WashiBackground
import app.kana.learn.ui.components.WashiPattern
import app.kana.learn.ui.glass.LiquidGlassNavPill
import app.kana.learn.ui.home.HomeScreen
import app.kana.learn.ui.home.HomeTodayUnitUi
import app.kana.learn.ui.lesson.LessonScreen
import app.kana.learn.ui.library.KanaDetailSheet
import app.kana.learn.ui.library.LibraryScreen
import app.kana.learn.ui.onboarding.OnboardingScreen
import app.kana.learn.ui.path.MilestoneUnlockDialog
import app.kana.learn.ui.path.PathGateKind
import app.kana.learn.ui.path.PathScreen
import app.kana.learn.ui.path.buildJlptPathChapters
import app.kana.learn.ui.path.buildKanaPathChapters
import app.kana.learn.ui.review.AnkiSchedulingGuideSheet
import app.kana.learn.ui.review.ReviewScreen
import app.kana.learn.ui.review.ReviewStatsContent
import app.kana.learn.ui.settings.SettingsSheetContent
import app.kana.learn.ui.theme.KanaTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Wave 3 strict phone & accessibility visual audit suite.
 * Captures 33 full-window phone screens across:
 * - 360x800dp (xhdpi) Compact Android Phone (Light & OLED Dark)
 * - 393x852dp (xxhdpi) iPhone-16-equivalent Flagship Viewport (Light & OLED Dark)
 * - 393x852dp at fontScale = 1.35f Accessibility Dynamic Type Reflow
 *
 * Saves every PNG to BOTH:
 * 1) app/build/outputs/roborazzi/<round>/
 * 2) C:\Users\gpart\.gemini\antigravity\brain\9da4e547-1222-4310-9dae-59ee4a7d5a5e\<round>\
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-normal-long-notround-any-xhdpi-keyshidden-nonav")
class V2PhoneAuditRoborazziTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var repo: CurriculumRepository
    private lateinit var buildOutDir: File
    private lateinit var brainOutDir: File

    companion object {
        private const val Q_360 = "w360dp-h800dp-normal-long-notround-any-xhdpi-keyshidden-nonav"
        private const val Q_393 = "w393dp-h852dp-normal-long-notround-any-xxhdpi-keyshidden-nonav"
        private const val BRAIN_ROOT =
            """C:\Users\gpart\.gemini\antigravity\brain\9da4e547-1222-4310-9dae-59ee4a7d5a5e"""
    }

    @Before
    fun setup() {
        val curriculumDir = listOf(File("src/main/assets/curriculum"), File("app/src/main/assets/curriculum"))
            .first { it.isDirectory }
        repo = CurriculumRepository.fromDirectory(curriculumDir)

        val prop = System.getProperty("roboShotDir")?.trim().orEmpty()
        val roundName = when {
            prop.isBlank() -> "v2_round_1"
            File(prop).name.startsWith("v2_round_") -> File(prop).name
            else -> "v2_round_1"
        }

        val buildBase = if (File("build").isDirectory || File("src/main").isDirectory) {
            File("build/outputs/roborazzi")
        } else {
            File("app/build/outputs/roborazzi")
        }
        buildOutDir = File(buildBase, roundName).apply { mkdirs() }
        brainOutDir = File(BRAIN_ROOT, roundName).apply { mkdirs() }
    }

    private fun saveToBoth(fileName: String, captureTarget: File.() -> Unit) {
        val primary = File(buildOutDir, fileName)
        primary.captureTarget()
        val mirror = File(brainOutDir, fileName)
        primary.copyTo(mirror, overwrite = true)
    }

    private fun snap(
        fileName: String,
        dark: Boolean,
        fontScale: Float = 1.0f,
        manualClock: Boolean = false,
        captureDialog: Boolean = false,
        afterCompose: (() -> Unit)? = null,
        content: @Composable () -> Unit,
    ) {
        if (manualClock) {
            composeRule.mainClock.autoAdvance = false
        }
        try {
            composeRule.setContent {
                val baseDensity = LocalDensity.current
                val effectiveDensity = if (fontScale != 1.0f) {
                    Density(density = baseDensity.density, fontScale = fontScale)
                } else {
                    baseDensity
                }
                CompositionLocalProvider(LocalDensity provides effectiveDensity) {
                    KanaTheme(darkTheme = dark, reduceMotion = true) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            content()
                        }
                    }
                }
            }
            if (manualClock) {
                composeRule.mainClock.advanceTimeByFrame()
                composeRule.mainClock.advanceTimeBy(120L)
                afterCompose?.invoke()
                composeRule.mainClock.advanceTimeByFrame()
                composeRule.mainClock.advanceTimeBy(120L)
            } else {
                composeRule.waitForIdle()
                afterCompose?.invoke()
                composeRule.waitForIdle()
            }

            saveToBoth(fileName) {
                val node = if (captureDialog) composeRule.onNode(isDialog()) else composeRule.onRoot()
                node.captureRoboImage(
                    file = this,
                    roborazziOptions = RoborazziOptions(taskType = RoborazziTaskType.Record),
                )
            }
        } finally {
            if (manualClock) {
                composeRule.mainClock.autoAdvance = true
            }
        }
    }

    private fun sampleState(track: StudyTrack = StudyTrack.N5): AppUiState {
        val comp = repo.companions.first()
        val mastery = mapOf(
            "h_nu" to MasteryRecord(
                "h_nu",
                level = 2,
                totalShown = 14,
                totalCorrect = 9,
                totalWrong = 5,
                medianMs = 2400L,
                mnemonic = "Closed loop like a tied noodle tail",
            ),
            "h_me" to MasteryRecord("h_me", level = 3, totalShown = 16, totalCorrect = 13, totalWrong = 3, medianMs = 1900L),
            "h_wa" to MasteryRecord("h_wa", level = 4, totalShown = 18, totalCorrect = 17, totalWrong = 1, medianMs = 1450L),
            "h_re" to MasteryRecord("h_re", level = 5, totalShown = 22, totalCorrect = 21, totalWrong = 1, medianMs = 1210L),
            "h_ne" to MasteryRecord("h_ne", level = 1, totalShown = 8, totalCorrect = 5, totalWrong = 3, medianMs = 3100L),
        )
        val confs = listOf(
            ConfusionEntry("h_nu", "h_me", 5, 1700000000000L),
            ConfusionEntry("h_wa", "h_re", 3, 1700000000000L),
            ConfusionEntry("h_ru", "h_ro", 2, 1700000000000L),
        )
        val core1 = repo.coreCards.first { it.k.any { ch -> ch in '\u4E00'..'\u9FFF' } && it.ex.isNotBlank() }
        val core2 = repo.coreCards.first { it.id != core1.id && it.k.length <= 2 }
        val cardNew = SrsCard(
            id = core1.id,
            deckId = "core2k6k",
            state = SrsState.NEW.id,
            fsrs = FsrsMemoryState(stability = 0.0, difficulty = 5.0, reps = 0, stepIndex = 0),
            frontText = core1.k,
            readingText = core1.f.ifBlank { core1.ka },
            backText = core1.en,
            exampleJp = core1.ex,
            exampleReading = core1.rd,
            exampleEn = core1.se,
            wordAudio = core1.va,
            sentenceAudio = core1.sa,
            flag = CardFlag.BLUE.code,
        )
        val cardPeek = SrsCard(
            id = core2.id,
            deckId = "core2k6k",
            state = SrsState.REVIEW.id,
            fsrs = FsrsMemoryState(stability = 8.4, difficulty = 4.2, reps = 4),
            frontText = core2.k,
            readingText = core2.f.ifBlank { core2.ka },
            backText = core2.en,
            exampleJp = core2.ex,
            exampleReading = core2.rd,
            exampleEn = core2.se,
            wordAudio = core2.va,
            sentenceAudio = core2.sa,
        )
        return AppUiState(
            isLoading = false,
            settings = UserSettings(
                activeTrack = track.code,
                streakDays = 7,
                onboardingDone = true,
                sessionsToday = 2,
                totalXp = 420,
                darumaEyesByTrack = mapOf(
                    StudyTrack.KANA.code to 2,
                    StudyTrack.N5.code to 1,
                    StudyTrack.N4.code to 0,
                    StudyTrack.N3.code to 0,
                    StudyTrack.N2.code to 0,
                ),
            ),
            companion = comp,
            completedUnitIds = setOf(
                repo.jlptUnitsByLevel["N5"]!!.first().id,
                repo.kanaCatalog.pathUnits.first().id,
            ),
            unlockedBadgeIds = setOf("first_hanko", "streak_3", "streak_7", "lookalike_sniper"),
            unlockedStickers = setOf("sticker_ch01", "sticker_ch02", "sticker_ch03"),
            masteryByCharId = mastery,
            confusions = confs,
            leechCharIds = listOf("h_nu", "h_ne"),
            dueKanaCount = 4,
            dueDeckCount = 28,
            gateStatus = GateProgressStatus(
                hiraganaReadyCount = 42,
                hiraganaTotalRequired = 71,
                katakanaUnlocked = false,
                crossScriptUnlocked = false,
                canAttemptGateNow = false,
            ),
            reviewState = ReviewUiState(
                activeDeckId = "core2k6k",
                decks = listOf(
                    DeckSummary("all", "All decks", dueCount = 32, newCount = 12, totalCount = 6045, learningCount = 4, reviewDueCount = 16),
                    DeckSummary("core2k6k", "Core 2k/6k", dueCount = 28, newCount = 10, totalCount = 5999, learningCount = 3, reviewDueCount = 15),
                ),
                currentCard = cardNew,
                nextPeekCard = cardPeek,
                isRevealed = false,
                dueRemaining = 28,
                canUndo = true,
                newCount = 10,
                learningCount = 3,
                reviewCount = 15,
                activeQueueBucket = "new",
                cardStageBadge = "New · Step 1 of 2",
                intervalLabels = mapOf(
                    SrsGrade.AGAIN to "1m",
                    SrsGrade.HARD to "6m",
                    SrsGrade.GOOD to "10m",
                    SrsGrade.EASY to "4d",
                ),
                gradeActionSubtitles = mapOf(
                    SrsGrade.AGAIN to "Reset",
                    SrsGrade.HARD to "Hold step",
                    SrsGrade.GOOD to "Step 2",
                    SrsGrade.EASY to "Graduate",
                ),
                stats = ReviewStatsSummary(
                    newCount = 40,
                    learningCount = 6,
                    youngCount = 24,
                    matureCount = 18,
                    reviewsToday = 22,
                    retentionPct = 91,
                    weeklyActivity = listOf("M" to 12, "T" to 18, "W" to 9, "T" to 24, "F" to 15, "S" to 20, "S" to 22),
                    forecast14Days = listOf(12, 16, 9, 14, 18, 7, 11, 13, 8, 10, 6, 9, 5, 7),
                ),
            ),
        )
    }

    private fun todayUnitForN5(): HomeTodayUnitUi {
        val u2 = repo.jlptUnitsByLevel["N5"]!![1]
        return HomeTodayUnitUi(
            unitId = u2.id,
            unitNumber = 2,
            title = u2.title,
            subtitle = u2.subtitle,
            estimatedMinutes = u2.estimatedMinutes,
            completedUnitsInTrack = 1,
            totalUnitsInTrack = 16,
            previewItems = SessionBuilders.buildHomePreviewItems(u2, repo),
        )
    }

    private fun sampleKanaQuestion(): LessonQuestion {
        val nu = repo.kanaById["h_nu"]!!
        return LessonQuestion(
            id = "q_nu",
            kind = ExerciseKind.GLYPH_TO_ROMAJI,
            promptLabel = "Pick the reading",
            heroGlyph = nu.glyph,
            audioKey = nu.glyph,
            correctOptionId = "nu",
            options = listOf(
                LessonOption("nu", "nu", glyphId = "h_nu"),
                LessonOption("me", "me", glyphId = "h_me"),
                LessonOption("ne", "ne", glyphId = "h_ne"),
                LessonOption("no", "no", glyphId = "h_no"),
            ),
            targetCharId = nu.id,
            socraticProbe = nu.socratic,
            explainReading = "nu",
            explainNote = nu.socratic.visualCue,
        )
    }

    // -------------------------------------------------------------------------
    // 1. ONBOARDING (3 shots: 360 Light top, 360 Light scrolled Daruma, 393 Dark)
    // -------------------------------------------------------------------------

    @Test
    @Config(sdk = [34], qualifiers = Q_360)
    fun shot01_onboardingLight360() {
        val kanjiCounts = repo.jlptBundle.kanji.groupBy { it.level }.mapValues { it.value.size }
        snap("01_onboarding_light_360.png", dark = false) {
            OnboardingScreen(repo.jlptBundle.tracks, kanjiCounts, {}, {}, {})
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_360)
    fun shot02_onboardingScrolledDarumaLight360() {
        val kanjiCounts = repo.jlptBundle.kanji.groupBy { it.level }.mapValues { it.value.size }
        snap(
            fileName = "02_onboarding_daruma_light_360.png",
            dark = false,
            afterCompose = {
                composeRule.onRoot().performTouchInput { swipeUp(startY = bottom * 0.72f, endY = top + 40f) }
                composeRule.waitForIdle()
                composeRule.onRoot().performTouchInput { swipeUp(startY = bottom * 0.72f, endY = top + 40f) }
            },
        ) {
            OnboardingScreen(repo.jlptBundle.tracks, kanjiCounts, {}, {}, {})
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot03_onboardingDark393() {
        val kanjiCounts = repo.jlptBundle.kanji.groupBy { it.level }.mapValues { it.value.size }
        snap("03_onboarding_dark_393.png", dark = true) {
            OnboardingScreen(repo.jlptBundle.tracks, kanjiCounts, {}, {}, {})
        }
    }

    // -------------------------------------------------------------------------
    // 2. HOME (5 shots: 360 Light, 360 Dark, 393 Light, 393 AX 1.35f, 393 Dark scrolled)
    // -------------------------------------------------------------------------

    @Test
    @Config(sdk = [34], qualifiers = Q_360)
    fun shot04_homeLight360() {
        val st = sampleState(StudyTrack.N5)
        snap("04_home_light_360.png", dark = false) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                HomeScreen(st, todayUnitForN5(), {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, hourOfDay = 9)
                LiquidGlassNavPill(NavTab.HOME, {}, reviewBadgeCount = 28, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_360)
    fun shot05_homeDark360() {
        val st = sampleState(StudyTrack.N5)
        snap("05_home_dark_360.png", dark = true) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                HomeScreen(st, todayUnitForN5(), {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, hourOfDay = 20)
                LiquidGlassNavPill(NavTab.HOME, {}, reviewBadgeCount = 28, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot06_homeLight393() {
        val st = sampleState(StudyTrack.N5)
        snap("06_home_light_393.png", dark = false) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                HomeScreen(st, todayUnitForN5(), {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, hourOfDay = 14)
                LiquidGlassNavPill(NavTab.HOME, {}, reviewBadgeCount = 28, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot07_homeAx135Light393() {
        val st = sampleState(StudyTrack.N5)
        snap("07_home_ax135_light_393.png", dark = false, fontScale = 1.35f) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                HomeScreen(st, todayUnitForN5(), {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, hourOfDay = 9)
                LiquidGlassNavPill(NavTab.HOME, {}, reviewBadgeCount = 28, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot08_homeScrolledBentoDark393() {
        val st = sampleState(StudyTrack.N5)
        snap(
            fileName = "08_home_scrolled_bento_dark_393.png",
            dark = true,
            afterCompose = {
                composeRule.onRoot().performTouchInput { swipeUp(startY = bottom * 0.78f, endY = top + 120f) }
                composeRule.waitForIdle()
                composeRule.onRoot().performTouchInput { swipeUp(startY = bottom * 0.78f, endY = top + 120f) }
            },
        ) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                HomeScreen(st, todayUnitForN5(), {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, hourOfDay = 20)
                LiquidGlassNavPill(NavTab.HOME, {}, reviewBadgeCount = 28, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    // -------------------------------------------------------------------------
    // 3. PATH & MILESTONE DARUMA DIALOG (4 shots)
    // -------------------------------------------------------------------------

    @Test
    @Config(sdk = [34], qualifiers = Q_360)
    fun shot09_pathN5Light360() {
        val st = sampleState(StudyTrack.N5)
        val chapters = buildJlptPathChapters(repo.jlptTrackByLevel["N5"]!!, repo.jlptUnitsByLevel["N5"]!!, st.completedUnitIds, repo.companions)
        snap("09_path_n5_light_360.png", dark = false) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                PathScreen(StudyTrack.N5, chapters, 1, 16, st.gateStatus, {}, {}, {}, {})
                LiquidGlassNavPill(NavTab.PATH, {}, reviewBadgeCount = 28, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot10_pathKanaToriiDark393() {
        val completed18 = repo.kanaCatalog.pathUnits.take(18).map { it.id }.toSet()
        val st = sampleState(StudyTrack.KANA).copy(completedUnitIds = completed18)
        val chapters = buildKanaPathChapters(repo.kanaCatalog, completed18, st.gateStatus, repo.companions)
            .filter { it.gateBeforeChapter == PathGateKind.KATAKANA }
        snap("10_path_kana_torii_dark_393.png", dark = true) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                PathScreen(StudyTrack.KANA, chapters, 18, 38, st.gateStatus, {}, {}, {}, {})
                LiquidGlassNavPill(NavTab.PATH, {}, reviewBadgeCount = 28, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot11_milestoneDarumaLight393() {
        snap("11_milestone_daruma_light_393.png", dark = false, captureDialog = true) {
            MilestoneUnlockDialog(
                drawableName = KanaAssets.UNLOCK_KATAKANA,
                title = "Katakana Gate Open",
                body = "All 71 Hiragana passed at sight speed. Brush the right sumi eye to seal your Kana Foundations vow.",
                onDismiss = {},
                trackCode = StudyTrack.KANA.code,
                initialDarumaEyes = 1,
                onPaintRightEye = {},
            )
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot12_milestoneDarumaPaintedDark393() {
        snap(
            fileName = "12_milestone_daruma_painted_dark_393.png",
            dark = true,
            captureDialog = true,
            afterCompose = {
                composeRule.onNodeWithText("Paint right eye").performClick()
            },
        ) {
            MilestoneUnlockDialog(
                drawableName = KanaAssets.UNLOCK_N4,
                title = "JLPT N5 Complete",
                body = "Every N5 kanji, grammar bridge, and reading unit is sealed. Paint the second sumi eye to finish your N5 Daruma.",
                onDismiss = {},
                trackCode = StudyTrack.N5.code,
                initialDarumaEyes = 1,
                onPaintRightEye = {},
            )
        }
    }

    // -------------------------------------------------------------------------
    // 4. REVIEW STUDIO (7 shots: Front 393, Back+Undo 393 Dark, Back 360 Light, Cooldown, Caught-up, Guide, Stats)
    // -------------------------------------------------------------------------

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot13_reviewFrontLight393() {
        val st = sampleState()
        snap("13_review_front_light_393.png", dark = false) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                ReviewScreen(st.reviewState, false, false, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, {})
                LiquidGlassNavPill(NavTab.REVIEW, {}, reviewBadgeCount = 28, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot14_reviewBackUndoDark393() {
        val st = sampleState()
        val revealedWithUndo = st.reviewState.copy(
            isRevealed = true,
            undoToastLabel = "Graded Good (10m)",
        )
        snap("14_review_back_undo_dark_393.png", dark = true, manualClock = true) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                ReviewScreen(revealedWithUndo, false, false, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, {})
                LiquidGlassNavPill(NavTab.REVIEW, {}, reviewBadgeCount = 28, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_360)
    fun shot15_reviewBackLight360() {
        val st = sampleState()
        val reviewCard = st.reviewState.nextPeekCard!!
        val revealedReview = st.reviewState.copy(
            currentCard = reviewCard,
            isRevealed = true,
            activeQueueBucket = "review",
            cardStageBadge = "Review · 91% recall",
            intervalLabels = mapOf(
                SrsGrade.AGAIN to "10m",
                SrsGrade.HARD to "4d",
                SrsGrade.GOOD to "9d",
                SrsGrade.EASY to "18d",
            ),
            gradeActionSubtitles = mapOf(
                SrsGrade.AGAIN to "Relearn",
                SrsGrade.HARD to "Closer",
                SrsGrade.GOOD to "Target 90%",
                SrsGrade.EASY to "Boost",
            ),
        )
        snap("15_review_back_light_360.png", dark = false) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                ReviewScreen(revealedReview, false, false, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, {})
                LiquidGlassNavPill(NavTab.REVIEW, {}, reviewBadgeCount = 28, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot16_reviewCooldownDark393() {
        val st = sampleState()
        val cooldown = st.reviewState.copy(
            currentCard = null,
            nextPeekCard = null,
            newCount = 0,
            learningCount = 1,
            reviewCount = 0,
            dueRemaining = 1,
            nextLearningReadyAtMs = System.currentTimeMillis() + 38_000L,
            learningPendingCount = 1,
        )
        snap("16_review_cooldown_dark_393.png", dark = true, manualClock = true) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                ReviewScreen(cooldown, false, false, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, {})
                LiquidGlassNavPill(NavTab.REVIEW, {}, reviewBadgeCount = 1, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot17_reviewCaughtUpLight393() {
        val st = sampleState()
        val caughtUp = st.reviewState.copy(
            currentCard = null,
            nextPeekCard = null,
            newCount = 0,
            learningCount = 0,
            reviewCount = 0,
            dueRemaining = 0,
            canUndo = false,
            nextLearningReadyAtMs = null,
        )
        snap("17_review_caught_up_light_393.png", dark = false) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                ReviewScreen(caughtUp, false, false, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, {})
                LiquidGlassNavPill(NavTab.REVIEW, {}, reviewBadgeCount = 0, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot18_reviewAnkiGuideLight393() {
        snap(
            fileName = "18_review_anki_guide_light_393.png",
            dark = false,
            captureDialog = true,
            afterCompose = {
                composeRule.onNode(isDialog()).performTouchInput { swipeUp() }
            },
        ) {
            AnkiSchedulingGuideSheet(onDismiss = {})
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot19_reviewStatsDark393() {
        val st = sampleState()
        snap("19_review_stats_dark_393.png", dark = true) {
            ReviewStatsContent(
                stats = st.reviewState.stats,
                deckTitle = "Core 2k/6k",
                onDismiss = {},
            )
        }
    }

    // -------------------------------------------------------------------------
    // 5. LESSON RUNNER (5 shots)
    // -------------------------------------------------------------------------

    @Test
    @Config(sdk = [34], qualifiers = Q_360)
    fun shot20_lessonKana96spLight360() {
        val q = sampleKanaQuestion()
        val ten = List(10) { idx -> q.copy(id = "q_$idx") }
        val session = LessonSessionState(
            LessonMode.KANA_UNIT,
            "Loop vs open tail",
            "Unit 1",
            questions = ten,
            currentIndex = 2,
            phase = AnswerPhase.ASKING,
        )
        snap("20_lesson_kana_96sp_light_360.png", dark = false) {
            LessonScreen(session, repo.companions.first(), false, false, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, { _, _ -> }, {})
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot21_lessonSocraticProbeLight393() {
        val q = sampleKanaQuestion()
        val ten = List(10) { idx -> q.copy(id = "q_$idx") }
        val session = LessonSessionState(
            LessonMode.KANA_UNIT,
            "Loop vs open tail",
            "Unit 1",
            questions = ten,
            currentIndex = 2,
            phase = AnswerPhase.SOCRATIC_PROBE,
            selectedOptionId = "me",
            pickedCharGlyph = "め",
        )
        snap("21_lesson_socratic_probe_light_393.png", dark = false) {
            LessonScreen(session, repo.companions.first(), false, false, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, { _, _ -> }, {})
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot22_lessonSocraticRevealDark393() {
        val q = sampleKanaQuestion()
        val ten = List(10) { idx -> q.copy(id = "q_$idx") }
        val session = LessonSessionState(
            LessonMode.KANA_UNIT,
            "Loop vs open tail",
            "Unit 1",
            questions = ten,
            currentIndex = 2,
            phase = AnswerPhase.REVEALED_WRONG,
            selectedOptionId = "me",
            pickedCharGlyph = "め",
            socraticPickedCorrect = true,
        )
        snap("22_lesson_socratic_reveal_dark_393.png", dark = true) {
            LessonScreen(session, repo.companions.first(), false, false, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, { _, _ -> }, {})
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot23_lessonReadingDark393() {
        val passage = repo.jlptBundle.passages.first()
        val pq = passage.questions.first()
        val q = LessonQuestion(
            id = "q_read_1",
            kind = ExerciseKind.JLPT_READING_PASSAGE,
            promptLabel = "Read and answer",
            heroGlyph = pq.questionJp ?: pq.question,
            subPrompt = if (pq.questionJp != null) pq.question else "",
            passage = passage,
            correctOptionId = "opt_0",
            options = pq.options.mapIndexed { idx, txt ->
                LessonOption(id = "opt_$idx", primaryText = txt)
            },
            explainEn = passage.title,
        )
        val session = LessonSessionState(
            mode = LessonMode.JLPT_UNIT,
            title = passage.title,
            subtitle = "N5 Reading",
            questions = List(4) { idx -> q.copy(id = "q_read_$idx") },
            currentIndex = 1,
            phase = AnswerPhase.ASKING,
        )
        snap("23_lesson_reading_dark_393.png", dark = true) {
            LessonScreen(session, repo.companions.first(), false, false, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, { _, _ -> }, {})
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot24_lessonCompleteLight393() {
        val session = LessonSessionState(
            mode = LessonMode.JLPT_UNIT,
            title = "Numbers & Time",
            subtitle = "N5 Unit 2",
            unitId = "n5_u02",
            chapterIndex = 1,
            questions = listOf(sampleKanaQuestion()),
            correctCount = 9,
            wrongCount = 1,
            responseTimesMs = listOf(1400L, 1800L, 1650L),
            finished = true,
            newlyUnlockedBadgeIds = listOf("first_hanko"),
            newlyUnlockedSticker = "sticker_ch01",
            enrolledCardLabels = listOf("時間" to "time", "毎日" to "every day", "今朝" to "this morning", "九" to "nine"),
        )
        snap("24_lesson_complete_light_393.png", dark = false) {
            LessonScreen(session, repo.companions.first(), false, false, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, { _, _ -> }, {})
        }
    }

    // -------------------------------------------------------------------------
    // 6. LIBRARY & KANA DETAIL SHEET (4 shots)
    // -------------------------------------------------------------------------

    @Test
    @Config(sdk = [34], qualifiers = Q_360)
    fun shot25_libraryKanjiLight360() {
        val st = sampleState()
        snap("25_library_kanji_light_360.png", dark = false) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                LibraryScreen(
                    repo.jlptBundle.kanji,
                    repo.jlptBundle.grammar,
                    repo.kanaCatalog.clusters,
                    repo.kanaById,
                    repo.kanaCatalog.hiragana,
                    repo.kanaCatalog.katakana,
                    st.masteryByCharId,
                    st.confusions,
                    false,
                    {},
                    {},
                    {},
                    { _, _ -> },
                )
                LiquidGlassNavPill(NavTab.LIBRARY, {}, reviewBadgeCount = 28, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot26_libraryKanaMapLight393() {
        val st = sampleState()
        snap(
            fileName = "26_library_kana_map_light_393.png",
            dark = false,
            afterCompose = {
                composeRule.onNodeWithText("Kana Map").performClick()
            },
        ) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                LibraryScreen(
                    repo.jlptBundle.kanji,
                    repo.jlptBundle.grammar,
                    repo.kanaCatalog.clusters,
                    repo.kanaById,
                    repo.kanaCatalog.hiragana,
                    repo.kanaCatalog.katakana,
                    st.masteryByCharId,
                    st.confusions,
                    false,
                    {},
                    {},
                    {},
                    { _, _ -> },
                )
                LiquidGlassNavPill(NavTab.LIBRARY, {}, reviewBadgeCount = 28, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot27_libraryMixupsDark393() {
        val st = sampleState()
        snap(
            fileName = "27_library_mixups_dark_393.png",
            dark = true,
            afterCompose = {
                composeRule.onNodeWithText("Mix-ups").performClick()
            },
        ) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                LibraryScreen(
                    repo.jlptBundle.kanji,
                    repo.jlptBundle.grammar,
                    repo.kanaCatalog.clusters,
                    repo.kanaById,
                    repo.kanaCatalog.hiragana,
                    repo.kanaCatalog.katakana,
                    st.masteryByCharId,
                    st.confusions,
                    false,
                    {},
                    {},
                    {},
                    { _, _ -> },
                )
                LiquidGlassNavPill(NavTab.LIBRARY, {}, reviewBadgeCount = 28, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot28_kanaDetailSheetDark393() {
        val st = sampleState()
        val nu = repo.kanaById["h_nu"]!!
        val twins = listOfNotNull(repo.kanaById["h_me"], repo.kanaById["h_ne"], repo.kanaById["h_no"])
        snap(
            fileName = "28_kana_detail_sheet_dark_393.png",
            dark = true,
            captureDialog = true,
            afterCompose = {
                composeRule.onNode(isDialog()).performTouchInput { swipeUp() }
            },
        ) {
            KanaDetailSheet(
                kana = nu,
                record = st.masteryByCharId["h_nu"],
                lookalikes = twins,
                slowAudioDefault = false,
                onDismiss = {},
                onPlayAudio = { _, _ -> },
                onSaveMnemonic = { _, _ -> },
                onDrillLookalikes = {},
            )
        }
    }

    // -------------------------------------------------------------------------
    // 7. SETTINGS SHEET (3 shots: 360 Light, 393 OLED Dark, 393 AX 1.35f)
    // -------------------------------------------------------------------------

    @Test
    @Config(sdk = [34], qualifiers = Q_360)
    fun shot29_settingsLight360() {
        val st = sampleState()
        snap("29_settings_light_360.png", dark = false) {
            SettingsSheetContent(
                settings = st.settings.copy(handwritingFont = true),
                importInProgress = false,
                importStatusMessage = null,
                importErrorKind = null,
                onDismiss = {},
                onSelectThemeMode = {},
                onToggleAudioAutoPlay = {},
                onToggleSlowAudioDefault = {},
                onToggleSoundFx = {},
                onToggleHaptics = {},
                onToggleHandwritingFont = {},
                onToggleReduceMotion = {},
                onChangeDailyGoal = {},
                onChangeNewKanaPerDay = {},
                onChangeNewDeckCardsPerDay = {},
                onTickHaptic = {},
                onExportJsonBackup = {},
                onImportJsonBackup = {},
                onImportApkgDeck = {},
                onRunDiagnostic = {},
                onResetProgress = {},
            )
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot30_settingsDark393() {
        val st = sampleState()
        snap("30_settings_dark_393.png", dark = true) {
            SettingsSheetContent(
                settings = st.settings.copy(themeMode = "dark", handwritingFont = false),
                importInProgress = false,
                importStatusMessage = null,
                importErrorKind = null,
                onDismiss = {},
                onSelectThemeMode = {},
                onToggleAudioAutoPlay = {},
                onToggleSlowAudioDefault = {},
                onToggleSoundFx = {},
                onToggleHaptics = {},
                onToggleHandwritingFont = {},
                onToggleReduceMotion = {},
                onChangeDailyGoal = {},
                onChangeNewKanaPerDay = {},
                onChangeNewDeckCardsPerDay = {},
                onTickHaptic = {},
                onExportJsonBackup = {},
                onImportJsonBackup = {},
                onImportApkgDeck = {},
                onRunDiagnostic = {},
                onResetProgress = {},
            )
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot31_settingsAx135Light393() {
        val st = sampleState()
        snap("31_settings_ax135_light_393.png", dark = false, fontScale = 1.35f) {
            SettingsSheetContent(
                settings = st.settings.copy(handwritingFont = true),
                importInProgress = false,
                importStatusMessage = null,
                importErrorKind = null,
                onDismiss = {},
                onSelectThemeMode = {},
                onToggleAudioAutoPlay = {},
                onToggleSlowAudioDefault = {},
                onToggleSoundFx = {},
                onToggleHaptics = {},
                onToggleHandwritingFont = {},
                onToggleReduceMotion = {},
                onChangeDailyGoal = {},
                onChangeNewKanaPerDay = {},
                onChangeNewDeckCardsPerDay = {},
                onTickHaptic = {},
                onExportJsonBackup = {},
                onImportJsonBackup = {},
                onImportApkgDeck = {},
                onRunDiagnostic = {},
                onResetProgress = {},
            )
        }
    }

    // -------------------------------------------------------------------------
    // 8. CRAFT KEEPSAKES & DARUMA SHELF (2 shots: 393 Light & 393 OLED Dark)
    // -------------------------------------------------------------------------

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot32_keepsakesDarumaLight393() {
        val st = sampleState()
        snap("32_keepsakes_daruma_light_393.png", dark = false) {
            CapsuleShelfContent(
                activeTrack = StudyTrack.N5,
                streakDays = 7,
                completedUnitCount = 6,
                unlockedBadgeIds = st.unlockedBadgeIds,
                unlockedStickers = st.unlockedStickers,
                onDismiss = {},
                darumaEyesByTrack = st.settings.darumaEyesByTrack,
            )
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = Q_393)
    fun shot33_keepsakesDarumaDark393() {
        val st = sampleState()
        snap("33_keepsakes_daruma_dark_393.png", dark = true) {
            CapsuleShelfContent(
                activeTrack = StudyTrack.N5,
                streakDays = 7,
                completedUnitCount = 6,
                unlockedBadgeIds = st.unlockedBadgeIds,
                unlockedStickers = st.unlockedStickers,
                onDismiss = {},
                darumaEyesByTrack = st.settings.darumaEyesByTrack,
            )
        }
    }
}
