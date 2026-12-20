package app.kana.learn

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import app.kana.learn.engine.TestFixtures
import app.kana.learn.model.AnswerPhase
import app.kana.learn.model.DeckSummary
import app.kana.learn.model.ExerciseKind
import app.kana.learn.model.FsrsMemoryState
import app.kana.learn.model.GateProgressStatus
import app.kana.learn.model.LessonMode
import app.kana.learn.model.LessonOption
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import app.kana.learn.model.NavTab
import app.kana.learn.model.ReviewStatsSummary
import app.kana.learn.model.ReviewUiState
import app.kana.learn.model.SocraticProbe
import app.kana.learn.model.SrsCard
import app.kana.learn.model.SrsGrade
import app.kana.learn.model.SrsState
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.components.WashiBackground
import app.kana.learn.ui.components.WashiPattern
import app.kana.learn.ui.glass.GlassSearchMorphBar
import app.kana.learn.ui.lesson.LessonScreen
import app.kana.learn.ui.path.PathChapterUi
import app.kana.learn.ui.path.PathGateKind
import app.kana.learn.ui.path.PathScreen
import app.kana.learn.ui.path.PathUnitNodeUi
import app.kana.learn.ui.review.ReviewScreen
import app.kana.learn.ui.review.ReviewStatsContent
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private enum class Task5Scene {
    PATH_TRAIL,
    PATH_GATE,
    LESSON_INTRO,
    LESSON_ASKING,
    LESSON_STREAK_5X,
    LESSON_SOCRATIC_PROBE,
    LESSON_SOCRATIC_REVEAL,
    LESSON_COMPLETE,
    REVIEW_FRONT,
    REVIEW_REVEALED,
    REVIEW_CLEAR,
    REVIEW_COOLDOWN,
    REVIEW_STATS,
}

private data class Task5CaptureSpec(
    val scene: Task5Scene,
    val dark: Boolean,
    val fontScale: Float,
    val fileName: String,
    val reduceMotion: Boolean = true,
)

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-normal-notlong-notround-any-xhdpi-keyshidden-nonav")
class Task5GameLoopVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val repo = TestFixtures.repo

    private fun proofDir(): File {
        val dir = File("""C:\Users\gpart\.gemini\antigravity\brain\7c5c095f-3052-4442-b611-37334b0df60b\critic_proofs\task5""")
        dir.mkdirs()
        return dir
    }

    @Test
    fun captureTask5GameLoopProofsLightDarkAndAx3() {
        val dir = proofDir()
        val opts = RoborazziOptions(taskType = RoborazziTaskType.Record)
        val specState = mutableStateOf(
            Task5CaptureSpec(Task5Scene.PATH_TRAIL, dark = false, fontScale = 1.0f, fileName = "path_light.png"),
        )

        val companion = repo.resolveCompanion("hachi")
        val gateStatus = GateProgressStatus(
            hiraganaReadyCount = 54,
            hiraganaTotalRequired = 71,
            katakanaUnlocked = false,
            crossScriptUnlocked = false,
            canAttemptGateNow = false,
        )

        val trailChapters = listOf(
            PathChapterUi(
                id = "ch_kana_1",
                chapterIndex = 1,
                title = "Loop lookalikes",
                subtitle = "Separate tailed loops from open curves under time pressure.",
                companionId = "hachi",
                companionName = "Hachi",
                trailheadTip = "Watch the tiny ending loop on ぬ and ね before reading.",
                units = listOf(
                    PathUnitNodeUi("kana_u1", 1, "Tail loop: ぬ · め", "Contrast pair", 3, completed = true, isActive = false, isLocked = false),
                    PathUnitNodeUi("kana_u2", 2, "Right wing: わ · れ · ね", "Cluster drill", 3, completed = false, isActive = true, isLocked = false),
                    PathUnitNodeUi("kana_u3", 3, "Loop drop: る · ろ", "Speed check", 3, completed = false, isActive = false, isLocked = true, lockedGate = PathGateKind.KATAKANA),
                ),
            ),
        )

        val gateChapters = listOf(
            PathChapterUi(
                id = "ch_katakana_1",
                chapterIndex = 2,
                title = "Katakana angles",
                subtitle = "Sharpen stroke angles across シ · ツ and ソ · ン.",
                companionId = "rei",
                companionName = "Rei",
                trailheadTip = "Compare stroke direction from top-left vs bottom-left.",
                gateBeforeChapter = PathGateKind.KATAKANA,
                units = listOf(
                    PathUnitNodeUi("kata_u1", 1, "Dots: シ · ツ", "Locked gate", 3, completed = false, isActive = false, isLocked = true, lockedGate = PathGateKind.KATAKANA),
                ),
            ),
        )

        val introQuestion = LessonQuestion(
            id = "q_intro_nu",
            kind = ExerciseKind.STUDY_INTRO,
            promptLabel = "New character",
            introHookLabel = "Lookalike watch · ぬ vs め",
            heroGlyph = "ぬ",
            targetWord = "ぬ",
            targetReading = "nu",
            targetMeaning = "Hiragana nu",
            audioKey = "ぬ",
            correctOptionId = "ack",
            targetCharId = "h_nu",
            isKanaLookalike = true,
            strokeHookCue = "ぬ ends with a small knotted tail loop at the bottom right; め stops cleanly with no knot.",
            exampleJp = "いぬ",
            exampleReading = "いぬ",
            exampleEn = "dog",
            sentenceAudio = "いぬ",
            speakerId = "hachi",
        )

        val nuProbe = SocraticProbe(
            question = "Look at the bottom-right ending stroke. What do you see?",
            correctOption = "A small tied tail loop",
            distractorOption = "An open curve with no loop",
            visualCue = "ぬ ties a little loop at the end of stroke 2. め leaves that tail open.",
        )

        val nuOptions = listOf(
            LessonOption("opt_nu", "nu", "", "h_nu"),
            LessonOption("opt_me", "me", "", "h_me"),
            LessonOption("opt_ne", "ne", "", "h_ne"),
            LessonOption("opt_wa", "wa", "", "h_wa"),
        )

        val askingQuestion = LessonQuestion(
            id = "q_ask_nu",
            kind = ExerciseKind.GLYPH_TO_ROMAJI,
            promptLabel = "Pick the matching sound",
            heroGlyph = "ぬ",
            subPrompt = "Watch the bottom-right loop",
            audioKey = "ぬ",
            correctOptionId = "opt_nu",
            options = nuOptions,
            targetCharId = "h_nu",
            socraticProbe = nuProbe,
            explainJp = "ぬ",
            explainReading = "nu",
            explainEn = "nu",
            isKanaLookalike = true,
            speakerId = "hachi",
        )

        val introSession = LessonSessionState(
            mode = LessonMode.KANA_UNIT,
            title = "Tail loop: ぬ · め",
            subtitle = "Cluster drill",
            unitId = "kana_u1",
            questions = listOf(introQuestion, askingQuestion),
            currentIndex = 0,
            phase = AnswerPhase.ASKING,
        )

        val askingSession = LessonSessionState(
            mode = LessonMode.KANA_UNIT,
            title = "Tail loop: ぬ · め",
            subtitle = "Cluster drill",
            unitId = "kana_u1",
            questions = listOf(askingQuestion, askingQuestion, askingQuestion, askingQuestion, askingQuestion, askingQuestion),
            currentIndex = 2,
            phase = AnswerPhase.ASKING,
            comboStreak = 2,
            correctCount = 2,
        )

        val streak5xSession = askingSession.copy(
            currentIndex = 4,
            phase = AnswerPhase.REVEALED_CORRECT,
            selectedOptionId = "opt_nu",
            comboStreak = 5,
            maxCombo = 5,
            correctCount = 5,
        )

        val socraticProbeSession = askingSession.copy(
            phase = AnswerPhase.SOCRATIC_PROBE,
            selectedOptionId = "opt_me",
            pickedCharGlyph = "め",
            wrongCount = 1,
            comboStreak = 0,
        )

        val socraticRevealSession = socraticProbeSession.copy(
            phase = AnswerPhase.REVEALED_WRONG,
            socraticPickedCorrect = true,
        )

        val completeSession = LessonSessionState(
            mode = LessonMode.KANA_UNIT,
            title = "Tail loop: ぬ · め",
            subtitle = "Cluster drill",
            unitId = "kana_u1",
            questions = List(8) { askingQuestion },
            currentIndex = 7,
            correctCount = 7,
            wrongCount = 1,
            comboStreak = 4,
            maxCombo = 5,
            responseTimesMs = listOf(1420L, 1680L, 1910L, 1540L, 1730L, 2050L, 1610L, 2400L),
            finished = true,
            enrolledCardLabels = listOf("ぬ" to "nu", "め" to "me", "ね" to "ne"),
            missesSummary = listOf("ぬ" to "nu"),
        )

        val sampleCard = SrsCard(
            id = "n5_v_mizu::rec",
            deckId = "jlpt_n5",
            state = SrsState.REVIEW.id,
            fsrs = FsrsMemoryState(stability = 6.4, difficulty = 4.8, reps = 4, lapses = 0),
            frontText = "水",
            readingText = "みず",
            backText = "water",
            exampleJp = "冷たい水をください。",
            exampleReading = "つめたいみずをください。",
            exampleEn = "Cold water, please.",
            wordAudio = "みず",
            sentenceAudio = "冷たい水をください。",
            cardOrd = 0,
        )
        val peekCard = SrsCard(id = "n5_v_eki::rec", deckId = "jlpt_n5", frontText = "駅", readingText = "えき", backText = "station")
        val decks = listOf(
            DeckSummary("jlpt_n5", "JLPT N5", dueCount = 9, newCount = 4, totalCount = 192, learningCount = 2, reviewDueCount = 3),
            DeckSummary("kana", "Kana foundations", dueCount = 5, newCount = 2, totalCount = 208, learningCount = 1, reviewDueCount = 2),
        )
        val intervals = mapOf(
            SrsGrade.AGAIN to "1m",
            SrsGrade.HARD to "2d",
            SrsGrade.GOOD to "6d",
            SrsGrade.EASY to "14d",
        )
        val reviewFrontState = ReviewUiState(
            activeDeckId = "jlpt_n5",
            decks = decks,
            currentCard = sampleCard,
            nextPeekCard = peekCard,
            isRevealed = false,
            dueRemaining = 9,
            canUndo = true,
            intervalLabels = intervals,
            newCount = 4,
            learningCount = 2,
            reviewCount = 3,
            activeQueueBucket = "review",
            cardStageBadge = "Review · 90% recall",
            stats = ReviewStatsSummary(
                newCount = 42,
                learningCount = 6,
                youngCount = 31,
                matureCount = 28,
                reviewsToday = 14,
                retentionPct = 92,
                weeklyActivity = listOf("M" to 12, "T" to 8, "W" to 15, "T" to 10, "F" to 14, "S" to 6, "S" to 14),
                forecast14Days = listOf(9, 12, 8, 15, 6, 11, 7, 5, 9, 4, 8, 6, 5, 7),
            ),
        )
        val reviewRevealedState = reviewFrontState.copy(isRevealed = true)
        val reviewClearState = reviewFrontState.copy(
            currentCard = null,
            nextPeekCard = null,
            isRevealed = false,
            dueRemaining = 0,
            newCount = 0,
            learningCount = 0,
            reviewCount = 0,
        )
        val reviewCooldownState = reviewClearState.copy(
            learningCount = 2,
            learningPendingCount = 2,
            nextLearningReadyAtMs = System.currentTimeMillis() + 540_000L,
        )

        composeRule.setContent {
            val spec = specState.value
            val baseDensity = LocalDensity.current
            KanaTheme(darkTheme = spec.dark, reduceMotion = spec.reduceMotion) {
                CompositionLocalProvider(
                    LocalDensity provides Density(density = baseDensity.density, fontScale = spec.fontScale),
                ) {
                    Task5SceneHost(
                        scene = spec.scene,
                        companion = companion,
                        gateStatus = gateStatus,
                        trailChapters = trailChapters,
                        gateChapters = gateChapters,
                        introSession = introSession,
                        askingSession = askingSession,
                        streak5xSession = streak5xSession,
                        socraticProbeSession = socraticProbeSession,
                        socraticRevealSession = socraticRevealSession,
                        completeSession = completeSession,
                        reviewFrontState = reviewFrontState,
                        reviewRevealedState = reviewRevealedState,
                        reviewClearState = reviewClearState,
                        reviewCooldownState = reviewCooldownState,
                    )
                }
            }
        }

        val cases = listOf(
            Task5CaptureSpec(Task5Scene.PATH_TRAIL, dark = false, fontScale = 1.0f, fileName = "path_light.png"),
            Task5CaptureSpec(Task5Scene.PATH_TRAIL, dark = true, fontScale = 1.0f, fileName = "path_oled_dark.png"),
            Task5CaptureSpec(Task5Scene.PATH_TRAIL, dark = false, fontScale = 1.35f, fileName = "path_ax3_135.png"),
            Task5CaptureSpec(Task5Scene.PATH_GATE, dark = false, fontScale = 1.0f, fileName = "path_gate_light.png"),
            Task5CaptureSpec(Task5Scene.LESSON_INTRO, dark = false, fontScale = 1.0f, fileName = "lesson_intro_light.png"),
            Task5CaptureSpec(Task5Scene.LESSON_ASKING, dark = false, fontScale = 1.0f, fileName = "lesson_asking_light.png"),
            Task5CaptureSpec(Task5Scene.LESSON_ASKING, dark = true, fontScale = 1.0f, fileName = "lesson_asking_oled_dark.png"),
            Task5CaptureSpec(Task5Scene.LESSON_STREAK_5X, dark = false, fontScale = 1.0f, fileName = "lesson_streak_5x_light.png"),
            Task5CaptureSpec(Task5Scene.LESSON_SOCRATIC_PROBE, dark = false, fontScale = 1.0f, fileName = "lesson_socratic_probe_light.png"),
            Task5CaptureSpec(Task5Scene.LESSON_SOCRATIC_REVEAL, dark = false, fontScale = 1.0f, fileName = "lesson_socratic_reveal_light.png"),
            Task5CaptureSpec(Task5Scene.LESSON_SOCRATIC_REVEAL, dark = true, fontScale = 1.0f, fileName = "lesson_socratic_reveal_oled_dark.png"),
            Task5CaptureSpec(Task5Scene.LESSON_COMPLETE, dark = false, fontScale = 1.0f, fileName = "lesson_complete_light.png"),
            Task5CaptureSpec(Task5Scene.LESSON_COMPLETE, dark = true, fontScale = 1.0f, fileName = "lesson_complete_oled_dark.png"),
            Task5CaptureSpec(Task5Scene.REVIEW_FRONT, dark = false, fontScale = 1.0f, fileName = "review_front_light.png"),
            Task5CaptureSpec(Task5Scene.REVIEW_REVEALED, dark = false, fontScale = 1.0f, fileName = "review_revealed_light.png"),
            Task5CaptureSpec(Task5Scene.REVIEW_REVEALED, dark = true, fontScale = 1.0f, fileName = "review_revealed_oled_dark.png"),
            Task5CaptureSpec(Task5Scene.REVIEW_REVEALED, dark = false, fontScale = 1.35f, fileName = "review_revealed_ax3_135.png"),
            Task5CaptureSpec(Task5Scene.REVIEW_CLEAR, dark = false, fontScale = 1.0f, fileName = "review_clear_light.png"),
            Task5CaptureSpec(Task5Scene.REVIEW_COOLDOWN, dark = true, fontScale = 1.0f, fileName = "review_cooldown_oled_dark.png"),
            Task5CaptureSpec(Task5Scene.REVIEW_STATS, dark = false, fontScale = 1.35f, fileName = "review_stats_ax3_135.png"),
        )

        for (spec in cases) {
            specState.value = spec
            composeRule.waitForIdle()
            val outFile = File(dir, spec.fileName)
            composeRule.onRoot().captureRoboImage(file = outFile, roborazziOptions = opts)
            assertTrue("Missing Task 5 proof PNG: ${outFile.absolutePath}", outFile.exists() && outFile.length() > 6_000L)
        }
    }

    @Composable
    private fun Task5SceneHost(
        scene: Task5Scene,
        companion: app.kana.learn.model.CompanionProfile,
        gateStatus: GateProgressStatus,
        trailChapters: List<PathChapterUi>,
        gateChapters: List<PathChapterUi>,
        introSession: LessonSessionState,
        askingSession: LessonSessionState,
        streak5xSession: LessonSessionState,
        socraticProbeSession: LessonSessionState,
        socraticRevealSession: LessonSessionState,
        completeSession: LessonSessionState,
        reviewFrontState: ReviewUiState,
        reviewRevealedState: ReviewUiState,
        reviewClearState: ReviewUiState,
        reviewCooldownState: ReviewUiState,
    ) {
        when (scene) {
            Task5Scene.PATH_TRAIL -> PathProofFrame(trailChapters, gateStatus)
            Task5Scene.PATH_GATE -> PathProofFrame(gateChapters, gateStatus)
            Task5Scene.LESSON_INTRO -> LessonProofFrame(introSession, companion)
            Task5Scene.LESSON_ASKING -> LessonProofFrame(askingSession, companion)
            Task5Scene.LESSON_STREAK_5X -> LessonProofFrame(streak5xSession, companion)
            Task5Scene.LESSON_SOCRATIC_PROBE -> LessonProofFrame(socraticProbeSession, companion)
            Task5Scene.LESSON_SOCRATIC_REVEAL -> LessonProofFrame(socraticRevealSession, companion)
            Task5Scene.LESSON_COMPLETE -> LessonProofFrame(completeSession, companion)
            Task5Scene.REVIEW_FRONT -> ReviewProofFrame(reviewFrontState)
            Task5Scene.REVIEW_REVEALED -> ReviewProofFrame(reviewRevealedState)
            Task5Scene.REVIEW_CLEAR -> ReviewProofFrame(reviewClearState)
            Task5Scene.REVIEW_COOLDOWN -> ReviewProofFrame(reviewCooldownState)
            Task5Scene.REVIEW_STATS -> ReviewStatsContent(
                stats = reviewFrontState.stats,
                deckTitle = "JLPT N5",
                onDismiss = {},
                modifier = Modifier.fillMaxSize(),
            )
        }
    }

    @Composable
    private fun PathProofFrame(chapters: List<PathChapterUi>, gateStatus: GateProgressStatus) {
        WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
            Box(Modifier.fillMaxSize()) {
                PathScreen(
                    activeTrack = StudyTrack.KANA,
                    chapters = chapters,
                    completedUnitsInTrack = 1,
                    totalUnitsInTrack = 38,
                    gateStatus = gateStatus,
                    onOpenTrackSwitcher = {},
                    onStartUnit = {},
                    onStartKatakanaGate = {},
                    onStartDiagnosticSkipCheck = {},
                )
                GlassSearchMorphBar(
                    activeTab = NavTab.PATH,
                    onSelectTab = {},
                    isSearchExpanded = false,
                    query = "",
                    onQueryChange = {},
                    onToggleSearch = {},
                    reviewBadgeCount = 9,
                    onClearQuery = {},
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }

    @Composable
    private fun LessonProofFrame(session: LessonSessionState, companion: app.kana.learn.model.CompanionProfile) {
        LessonScreen(
            session = session,
            companion = companion,
            slowAudioDefault = false,
            audioAutoPlay = false,
            onClose = {},
            onSelectOption = {},
            onTypedInputChange = {},
            onSubmitTyped = {},
            onSpeedSwipe = {},
            onAnswerSocratic = {},
            onContinueAfterReveal = {},
            onMnemonicDraftChange = {},
            onSaveMnemonic = { _, _ -> },
            onSkipMnemonic = {},
            onPlayAudio = { _, _ -> },
            onFinishExit = {},
        )
    }

    @Composable
    private fun ReviewProofFrame(state: ReviewUiState) {
        WashiBackground(modifier = Modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
            Box(Modifier.fillMaxSize()) {
                ReviewScreen(
                    state = state,
                    audioAutoPlay = false,
                    slowAudioDefault = false,
                    onSelectDeck = {},
                    onRevealAnswer = {},
                    onGradeCard = {},
                    onUndo = {},
                    onBuryCard = {},
                    onSuspendCard = {},
                    onSetFlag = {},
                    onToggleFurigana = {},
                    onOpenStats = {},
                    onDismissStats = {},
                    onPlayAudio = { _, _ -> },
                    onOpenPath = {},
                    onStartSpeedRound = {},
                    bottomDockPadding = PaddingValues(bottom = KanaSpacing.castAvatarHero),
                )
                GlassSearchMorphBar(
                    activeTab = NavTab.REVIEW,
                    onSelectTab = {},
                    isSearchExpanded = false,
                    query = "",
                    onQueryChange = {},
                    onToggleSearch = {},
                    reviewBadgeCount = state.dueRemaining,
                    onClearQuery = {},
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}
