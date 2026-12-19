package app.kana.learn.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import app.kana.learn.data.CurriculumRepository
import app.kana.learn.engine.SessionBuilders
import app.kana.learn.model.AnswerPhase
import app.kana.learn.model.AppUiState
import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.DeckSummary
import app.kana.learn.model.DiagnosticSummary
import app.kana.learn.model.ExerciseKind
import app.kana.learn.model.FsrsMemoryState
import app.kana.learn.model.GateProgressStatus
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
import app.kana.learn.ui.lesson.GrammarGuideContent
import app.kana.learn.ui.lesson.LessonScreen
import app.kana.learn.ui.library.LibraryScreen
import app.kana.learn.ui.onboarding.DiagnosticSummaryView
import app.kana.learn.ui.onboarding.OnboardingScreen
import app.kana.learn.ui.path.PathGateKind
import app.kana.learn.ui.path.PathScreen
import app.kana.learn.ui.path.buildJlptPathChapters
import app.kana.learn.ui.path.buildKanaPathChapters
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

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-normal-long-notround-any-xhdpi-keyshidden-nonav")
class KanaVisualAuditTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var repo: CurriculumRepository
    private lateinit var outDir: File

    @Before
    fun setup() {
        val curriculumDir = listOf(File("src/main/assets/curriculum"), File("app/src/main/assets/curriculum"))
            .first { it.isDirectory }
        repo = CurriculumRepository.fromDirectory(curriculumDir)
        val path = System.getProperty("roboShotDir")
            ?: """C:\Users\gpart\.gemini\antigravity\brain\7c5c095f-3052-4442-b611-37334b0df60b\native_shots\round_2"""
        outDir = File(path).apply { mkdirs() }
    }

    private fun snap(
        fileName: String,
        dark: Boolean,
        afterCompose: (() -> Unit)? = null,
        content: @Composable () -> Unit,
    ) {
        composeRule.setContent {
            KanaTheme(darkTheme = dark, reduceMotion = true) {
                Box(modifier = Modifier.fillMaxSize()) {
                    content()
                }
            }
        }
        composeRule.waitForIdle()
        afterCompose?.invoke()
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(
            file = File(outDir, fileName),
            roborazziOptions = RoborazziOptions(taskType = RoborazziTaskType.Record),
        )
    }

    private fun sampleState(track: StudyTrack = StudyTrack.N5): AppUiState {
        val comp = repo.companions.first()
        val mastery = mapOf(
            "h_nu" to MasteryRecord("h_nu", level = 2, totalShown = 14, totalCorrect = 9, totalWrong = 5, medianMs = 2400L),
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
        val core1 = repo.coreCards.first()
        val core2 = repo.coreCards[1]
        val card1 = SrsCard(
            id = core1.id, deckId = "core2k6k", state = SrsState.REVIEW.id,
            fsrs = FsrsMemoryState(stability = 5.2, difficulty = 4.6, reps = 3),
            frontText = core1.k, readingText = core1.f.ifBlank { core1.ka }, backText = core1.en,
            exampleJp = core1.ex, exampleReading = core1.rd, exampleEn = core1.se,
            wordAudio = core1.va, sentenceAudio = core1.sa,
        )
        val card2 = SrsCard(
            id = core2.id, deckId = "core2k6k", state = SrsState.NEW.id,
            frontText = core2.k, readingText = core2.f, backText = core2.en,
            exampleJp = core2.ex, exampleReading = core2.rd, exampleEn = core2.se,
        )
        return AppUiState(
            isLoading = false,
            settings = UserSettings(
                activeTrack = track.code,
                streakDays = 7,
                onboardingDone = true,
                sessionsToday = 1,
                totalXp = 420,
            ),
            companion = comp,
            completedUnitIds = setOf(repo.jlptUnitsByLevel["N5"]!!.first().id, repo.kanaCatalog.pathUnits.first().id),
            unlockedBadgeIds = setOf("first_hanko", "streak_3", "streak_7", "lookalike_sniper"),
            unlockedStickers = setOf("sticker_ch01", "sticker_ch02", "sticker_ch03"),
            masteryByCharId = mastery,
            confusions = confs,
            dueKanaCount = 4,
            dueDeckCount = 12,
            gateStatus = GateProgressStatus(hiraganaReadyCount = 42, hiraganaTotalRequired = 71, katakanaUnlocked = false, crossScriptUnlocked = false, canAttemptGateNow = false),
            reviewState = ReviewUiState(
                activeDeckId = "core2k6k",
                decks = listOf(DeckSummary("all", "All decks", 16, 10, 226), DeckSummary("core2k6k", "Core 2k/6k", 12, 8, 180)),
                currentCard = card1,
                nextPeekCard = card2,
                isRevealed = false,
                dueRemaining = 12,
                canUndo = true,
                intervalLabels = mapOf(SrsGrade.AGAIN to "10m", SrsGrade.HARD to "2d", SrsGrade.GOOD to "5d", SrsGrade.EASY to "11d"),
                stats = ReviewStatsSummary(
                    newCount = 40, learningCount = 6, youngCount = 24, matureCount = 18,
                    reviewsToday = 22, retentionPct = 91,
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

    @Test
    fun shot01_onboardingLight360() {
        val kanjiCounts = repo.jlptBundle.kanji.groupBy { it.level }.mapValues { it.value.size }
        snap("01_onboarding_light_360.png", dark = false) {
            OnboardingScreen(repo.jlptBundle.tracks, kanjiCounts, {}, {}, {})
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-normal-long-notround-any-420dpi-keyshidden-nonav")
    fun shot02_onboardingDark412() {
        val kanjiCounts = repo.jlptBundle.kanji.groupBy { it.level }.mapValues { it.value.size }
        snap("02_onboarding_dark_412.png", dark = true) {
            OnboardingScreen(repo.jlptBundle.tracks, kanjiCounts, {}, {}, {})
        }
    }

    @Test
    fun shot03_homeLight360() {
        val st = sampleState(StudyTrack.N5)
        snap("03_home_light_360.png", dark = false) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                HomeScreen(st, todayUnitForN5(), {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, hourOfDay = 9)
                LiquidGlassNavPill(NavTab.HOME, {}, reviewBadgeCount = 16, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    fun shot04_homeDark360() {
        val st = sampleState(StudyTrack.N5)
        snap("04_home_dark_360.png", dark = true) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                HomeScreen(st, todayUnitForN5(), {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, hourOfDay = 20)
                LiquidGlassNavPill(NavTab.HOME, {}, reviewBadgeCount = 16, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-normal-long-notround-any-420dpi-keyshidden-nonav")
    fun shot05_homeLight412() {
        val st = sampleState(StudyTrack.N5)
        snap("05_home_light_412.png", dark = false) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                HomeScreen(st, todayUnitForN5(), {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, hourOfDay = 14)
                LiquidGlassNavPill(NavTab.HOME, {}, reviewBadgeCount = 16, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    fun shot06_pathN5Light360() {
        val st = sampleState(StudyTrack.N5)
        val chapters = buildJlptPathChapters(repo.jlptTrackByLevel["N5"]!!, repo.jlptUnitsByLevel["N5"]!!, st.completedUnitIds, repo.companions)
        snap("06_path_n5_light_360.png", dark = false) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                PathScreen(StudyTrack.N5, chapters, 1, 16, st.gateStatus, {}, {}, {}, {})
                LiquidGlassNavPill(NavTab.PATH, {}, reviewBadgeCount = 16, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    fun shot07_pathKanaGateDark360() {
        val completed18 = repo.kanaCatalog.pathUnits.take(18).map { it.id }.toSet()
        val st = sampleState(StudyTrack.KANA).copy(completedUnitIds = completed18)
        val chapters = buildKanaPathChapters(repo.kanaCatalog, completed18, st.gateStatus, repo.companions)
            .filter { it.gateBeforeChapter == PathGateKind.KATAKANA }
        snap("07_path_kana_gate_dark_360.png", dark = true) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                PathScreen(StudyTrack.KANA, chapters, 18, 38, st.gateStatus, {}, {}, {}, {})
                LiquidGlassNavPill(NavTab.PATH, {}, reviewBadgeCount = 16, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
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

    @Test
    fun shot08_lessonKana96spLight360() {
        val q = sampleKanaQuestion()
        val ten = List(10) { idx -> q.copy(id = "q_$idx") }
        val session = LessonSessionState(LessonMode.KANA_UNIT, "Loop vs open tail", "Unit 1", questions = ten, currentIndex = 2, phase = AnswerPhase.ASKING)
        snap("08_lesson_kana_96sp_light_360.png", dark = false) {
            LessonScreen(session, repo.companions.first(), false, false, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, { _, _ -> }, {})
        }
    }

    @Test
    fun shot09_lessonSocraticProbeLight360() {
        val q = sampleKanaQuestion()
        val ten = List(10) { idx -> q.copy(id = "q_$idx") }
        val session = LessonSessionState(LessonMode.KANA_UNIT, "Loop vs open tail", "Unit 1", questions = ten, currentIndex = 2, phase = AnswerPhase.SOCRATIC_PROBE, selectedOptionId = "me", pickedCharGlyph = "め")
        snap("09_lesson_socratic_probe_light_360.png", dark = false) {
            LessonScreen(session, repo.companions.first(), false, false, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, { _, _ -> }, {})
        }
    }

    @Test
    fun shot10_lessonSocraticRevealDark360() {
        val q = sampleKanaQuestion()
        val ten = List(10) { idx -> q.copy(id = "q_$idx") }
        val session = LessonSessionState(LessonMode.KANA_UNIT, "Loop vs open tail", "Unit 1", questions = ten, currentIndex = 2, phase = AnswerPhase.REVEALED_WRONG, selectedOptionId = "me", pickedCharGlyph = "め", socraticPickedCorrect = true)
        snap("10_lesson_socratic_reveal_dark_360.png", dark = true) {
            LessonScreen(session, repo.companions.first(), false, false, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, { _, _ -> }, {})
        }
    }

    @Test
    fun shot11_lessonCompleteLight360() {
        val session = LessonSessionState(
            mode = LessonMode.JLPT_UNIT, title = "Numbers & Time", subtitle = "N5 Unit 2",
            unitId = "n5_u02", chapterIndex = 1, questions = listOf(sampleKanaQuestion()),
            correctCount = 9, wrongCount = 1, responseTimesMs = listOf(1400L, 1800L, 1650L),
            finished = true, newlyUnlockedBadgeIds = listOf("first_hanko"), newlyUnlockedSticker = "sticker_ch01",
            enrolledCardLabels = listOf("時間" to "time", "毎日" to "every day", "今朝" to "this morning", "九" to "nine"),
        )
        snap("11_lesson_complete_light_360.png", dark = false) {
            LessonScreen(session, repo.companions.first(), false, false, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, { _, _ -> }, {})
        }
    }

    @Test
    fun shot12_reviewFrontLight360() {
        val st = sampleState()
        snap("12_review_front_light_360.png", dark = false) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                ReviewScreen(st.reviewState, false, false, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, {})
                LiquidGlassNavPill(NavTab.REVIEW, {}, reviewBadgeCount = 16, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    fun shot13_reviewBackDark360() {
        val st = sampleState()
        val revealed = st.reviewState.copy(isRevealed = true)
        snap("13_review_back_dark_360.png", dark = true) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                ReviewScreen(revealed, false, false, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, {})
                LiquidGlassNavPill(NavTab.REVIEW, {}, reviewBadgeCount = 16, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    fun shot14_reviewEmptyLight360() {
        val st = sampleState()
        val empty = st.reviewState.copy(currentCard = null, nextPeekCard = null, dueRemaining = 0, canUndo = false)
        snap("14_review_empty_light_360.png", dark = false) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                ReviewScreen(empty, false, false, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, {})
                LiquidGlassNavPill(NavTab.REVIEW, {}, reviewBadgeCount = 0, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    fun shot15_libraryKanjiLight360() {
        val st = sampleState()
        snap("15_library_kanji_light_360.png", dark = false) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                LibraryScreen(repo.jlptBundle.kanji, repo.jlptBundle.grammar, repo.kanaCatalog.clusters, repo.kanaById, repo.kanaCatalog.hiragana, repo.kanaCatalog.katakana, st.masteryByCharId, st.confusions, false, {}, {}, {}, { _, _ -> })
                LiquidGlassNavPill(NavTab.LIBRARY, {}, reviewBadgeCount = 16, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    fun shot16_libraryKanaMapLight360() {
        val st = sampleState()
        snap("16_library_kana_map_light_360.png", dark = false, afterCompose = {
            composeRule.onNodeWithText("Kana Map").performClick()
        }) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                LibraryScreen(repo.jlptBundle.kanji, repo.jlptBundle.grammar, repo.kanaCatalog.clusters, repo.kanaById, repo.kanaCatalog.hiragana, repo.kanaCatalog.katakana, st.masteryByCharId, st.confusions, false, {}, {}, {}, { _, _ -> })
                LiquidGlassNavPill(NavTab.LIBRARY, {}, reviewBadgeCount = 16, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    fun shot17_libraryMixupsDark360() {
        val st = sampleState()
        snap("17_library_mixups_dark_360.png", dark = true, afterCompose = {
            composeRule.onNodeWithText("Mix-ups").performClick()
        }) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                LibraryScreen(repo.jlptBundle.kanji, repo.jlptBundle.grammar, repo.kanaCatalog.clusters, repo.kanaById, repo.kanaCatalog.hiragana, repo.kanaCatalog.katakana, st.masteryByCharId, st.confusions, false, {}, {}, {}, { _, _ -> })
                LiquidGlassNavPill(NavTab.LIBRARY, {}, reviewBadgeCount = 16, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    fun shot18_diagnosticSummaryLight360() {
        val summary = DiagnosticSummary(
            totalPrompts = 30,
            correctCount = 23,
            medianMs = 2150L,
            rankedConfusions = listOf(Triple("ぬ", "め", 3), Triple("わ", "れ", 2), Triple("る", "ろ", 2)),
            levelCounts = mapOf(0 to 4, 1 to 6, 2 to 8, 3 to 9, 4 to 3, 5 to 0),
        )
        snap("18_diagnostic_summary_light_360.png", dark = false) {
            DiagnosticSummaryView(summary = summary, onContinueToPath = {})
        }
    }

    @Test
    fun shot19_pathToriiGateLockedLight360() {
        val completed18 = repo.kanaCatalog.pathUnits.take(18).map { it.id }.toSet()
        val st = sampleState(StudyTrack.KANA).copy(completedUnitIds = completed18)
        val chapters = buildKanaPathChapters(repo.kanaCatalog, completed18, st.gateStatus, repo.companions)
            .filter { it.gateBeforeChapter == PathGateKind.KATAKANA }
        snap("19_path_torii_gate_locked_light_360.png", dark = false) {
            WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
                PathScreen(StudyTrack.KANA, chapters, 18, 38, st.gateStatus, {}, {}, {}, {})
                LiquidGlassNavPill(NavTab.PATH, {}, reviewBadgeCount = 16, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }

    @Test
    fun shot20_capsuleShelfLight360() {
        val st = sampleState()
        snap("20_capsule_shelf_light_360.png", dark = false) {
            CapsuleShelfContent(
                activeTrack = StudyTrack.N5,
                streakDays = 7,
                completedUnitCount = 6,
                unlockedBadgeIds = st.unlockedBadgeIds,
                unlockedStickers = st.unlockedStickers,
                onDismiss = {},
            )
        }
    }

    @Test
    fun shot21_settingsSheetDark360() {
        val st = sampleState()
        snap("21_settings_sheet_dark_360.png", dark = true) {
            SettingsSheetContent(
                settings = st.settings.copy(avatarId = "avatar_mikan", handwritingFont = true),
                importInProgress = false,
                importStatusMessage = null,
                importErrorKind = null,
                onDismiss = {},
                onSelectCompanion = {},
                onSelectAvatar = {},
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
    fun shot22_reviewStatsSheetLight360() {
        val st = sampleState()
        snap("22_review_stats_sheet_light_360.png", dark = false) {
            ReviewStatsContent(
                stats = st.reviewState.stats,
                deckTitle = "Core 2k/6k",
                onDismiss = {},
            )
        }
    }

    @Test
    fun shot23_grammarGuideSheetLight360() {
        val grammar = repo.jlptBundle.grammar.first { it.examples.size >= 2 && it.formation.contains("/") }
        snap("23_grammar_guide_sheet_light_360.png", dark = false) {
            GrammarGuideContent(
                grammar = grammar,
                slowAudioDefault = false,
                inReview = false,
                onDismiss = {},
                onPlayAudio = { _, _ -> },
                onAddToReview = {},
                onDrillPattern = {},
            )
        }
    }

    @Test
    fun shot24_lessonReadingDark360() {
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
        snap("24_lesson_reading_dark_360.png", dark = true) {
            LessonScreen(session, repo.companions.first(), false, false, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}, { _, _ -> }, {})
        }
    }
}
