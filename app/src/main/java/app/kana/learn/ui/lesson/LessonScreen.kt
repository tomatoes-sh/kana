package app.kana.learn.ui.lesson

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import app.kana.learn.model.AnswerPhase
import app.kana.learn.model.CompanionProfile
import app.kana.learn.model.ExerciseKind
import app.kana.learn.model.LessonMode
import app.kana.learn.model.LessonOption
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.components.KanaSprings
import app.kana.learn.ui.components.WashiBackground
import app.kana.learn.ui.components.WashiPattern
import app.kana.learn.ui.components.dampedErrorShake
import app.kana.learn.ui.theme.LocalReduceMotion

@Composable
fun LessonScreen(
    session: LessonSessionState,
    companion: CompanionProfile,
    slowAudioDefault: Boolean,
    audioAutoPlay: Boolean,
    onClose: () -> Unit,
    onSelectOption: (LessonOption) -> Unit,
    onTypedInputChange: (String) -> Unit,
    onSubmitTyped: () -> Unit,
    onSpeedSwipe: (knewIt: Boolean) -> Unit,
    onAnswerSocratic: (pickedCorrectFeature: Boolean) -> Unit,
    onContinueAfterReveal: () -> Unit,
    onMnemonicDraftChange: (String) -> Unit,
    onSaveMnemonic: (charId: String, note: String) -> Unit,
    onSkipMnemonic: () -> Unit,
    onPlayAudio: (audioKey: String, slow: Boolean) -> Unit,
    onFinishExit: () -> Unit,
    onRetrySession: (() -> Unit)? = null,
    soundFxEnabled: Boolean = true,
    hapticsEnabled: Boolean = true,
    onAcknowledgeIntro: () -> Unit = {},
    onMarkHintUsed: () -> Unit = {},
    onCompletePairMatch: (mistakes: Int) -> Unit = {},
    onTapSentenceTile: (String) -> Unit = {},
    onRemoveSentenceTile: (Int) -> Unit = {},
    onClearSentenceTiles: () -> Unit = {},
    onSubmitSentenceBuild: () -> Unit = {},
    onCompleteStrokeTrace: (passed: Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (session.finished) {
        LessonCompleteView(
            session = session,
            companion = companion,
            onDone = onFinishExit,
            onRetry = onRetrySession,
            modifier = modifier,
        )
        return
    }

    val reduceMotion = LocalReduceMotion.current
    val question = session.questions.getOrNull(session.currentIndex)
    var slowMode by remember(slowAudioDefault) { mutableStateOf(slowAudioDefault) }
    // ZERO SPOILER: reading hints stay hidden until user explicitly taps [ふ] on the current question.
    var furiganaRevealed by remember(question?.id) { mutableStateOf(false) }
    var errorShakeTrigger by remember { mutableIntStateOf(0) }
    var comboSparkTrigger by remember { mutableIntStateOf(0) }
    var prevCombo by remember { mutableIntStateOf(session.comboStreak) }

    LaunchedEffect(session.currentIndex, session.phase) {
        if (session.phase == AnswerPhase.SOCRATIC_PROBE || session.phase == AnswerPhase.REVEALED_WRONG) {
            errorShakeTrigger += 1
        }
        if (session.phase == AnswerPhase.REVEALED_CORRECT) {
            comboSparkTrigger += 1
        }
    }

    LaunchedEffect(session.comboStreak) {
        if (session.comboStreak >= 2 && session.comboStreak > prevCombo) {
            comboSparkTrigger += 1
        }
        prevCombo = session.comboStreak
    }

    // StudyIntroCard handles its own LaunchedEffect(question.id) audio autoplay so audio never double-fires.
    LaunchedEffect(question?.id, audioAutoPlay) {
        val q = question ?: return@LaunchedEffect
        if (q.kind == ExerciseKind.STUDY_INTRO) return@LaunchedEffect
        val key = q.audioKey
        if (audioAutoPlay && !key.isNullOrBlank()) {
            onPlayAudio(key, slowMode)
        }
    }

    val progress = if (session.questions.isEmpty()) {
        0f
    } else {
        (session.currentIndex.toFloat() / session.questions.size.toFloat()).coerceIn(0f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = KanaSprings.smoothOrFade(reduceMotion),
        label = "lessonProgress",
    )

    val supportsFuriganaHint = question != null &&
        question.kind != ExerciseKind.STUDY_INTRO &&
        (
            question.hintReading.isNotBlank() ||
                question.kind == ExerciseKind.JLPT_READING_PASSAGE ||
                (question.kind == ExerciseKind.JLPT_GRAMMAR_CLOZE && question.heroGlyph.contains("["))
            )

    val isJlpt = question != null && isJlptBreakdownKind(question.kind)
    val sheetOpen = question != null &&
        session.mode != LessonMode.DIAGNOSTIC &&
        (
            session.phase == AnswerPhase.SOCRATIC_PROBE ||
                session.phase == AnswerPhase.REVEALED_WRONG ||
                session.phase == AnswerPhase.MNEMONIC_PROMPT ||
                (session.phase == AnswerPhase.REVEALED_CORRECT && isJlpt)
            )
    val stageAlpha by animateFloatAsState(
        targetValue = if (sheetOpen) 0.16f else 1f,
        animationSpec = KanaSprings.smoothOrFade(reduceMotion),
        label = "lessonStageDim",
    )

    WashiBackground(modifier = modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                LessonTopBar(
                    session = session,
                    progress = animatedProgress,
                    audioKey = question?.audioKey,
                    slowMode = slowMode,
                    supportsFuriganaHint = supportsFuriganaHint,
                    furiganaRevealed = furiganaRevealed,
                    comboSparkTrigger = comboSparkTrigger,
                    onClose = onClose,
                    onPlay = { key -> onPlayAudio(key, slowMode) },
                    onToggleFuriganaHint = {
                        val next = !furiganaRevealed
                        furiganaRevealed = next
                        if (next) onMarkHintUsed()
                    },
                )

                Spacer(modifier = Modifier.height(10.dp))

                if (question != null) {
                    val stageModifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .alpha(stageAlpha)
                        .dampedErrorShake(errorShakeTrigger)

                    when (question.kind) {
                        ExerciseKind.STUDY_INTRO -> {
                            StudyIntroCard(
                                question = question,
                                slowMode = slowMode,
                                audioAutoPlay = audioAutoPlay,
                                onPlayAudio = onPlayAudio,
                                onAcknowledgeIntro = onAcknowledgeIntro,
                                modifier = stageModifier,
                            )
                        }

                        ExerciseKind.SENTENCE_BUILD -> {
                            SentenceBuilderStage(
                                session = session,
                                question = question,
                                furiganaRevealed = furiganaRevealed,
                                slowMode = slowMode,
                                onTapSentenceTile = onTapSentenceTile,
                                onRemoveSentenceTile = onRemoveSentenceTile,
                                onClearSentenceTiles = onClearSentenceTiles,
                                onSubmitSentenceBuild = onSubmitSentenceBuild,
                                onPlayAudio = onPlayAudio,
                                modifier = stageModifier,
                            )
                        }

                        ExerciseKind.STROKE_TRACE -> {
                            FingerStrokeCanvas(
                                question = question,
                                phase = session.phase,
                                soundFxEnabled = soundFxEnabled,
                                hapticsEnabled = hapticsEnabled,
                                onCompleteStrokeTrace = onCompleteStrokeTrace,
                                onContinueAfterReveal = onContinueAfterReveal,
                                modifier = stageModifier,
                            )
                        }

                        ExerciseKind.PAIR_MATCH_4X2 -> {
                            PairMatchStage(
                                question = question,
                                soundFxEnabled = soundFxEnabled,
                                hapticsEnabled = hapticsEnabled,
                                onCompletePairMatch = onCompletePairMatch,
                                modifier = stageModifier,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LessonThumbZone(
                                session = session,
                                question = question,
                                soundFxEnabled = soundFxEnabled,
                                hapticsEnabled = hapticsEnabled,
                                onSelectOption = onSelectOption,
                                onTypedInputChange = onTypedInputChange,
                                onSubmitTyped = onSubmitTyped,
                                onSpeedSwipe = onSpeedSwipe,
                                onContinueAfterReveal = onContinueAfterReveal,
                            )
                        }

                        else -> {
                            LessonPromptStage(
                                session = session,
                                question = question,
                                furiganaRevealed = furiganaRevealed,
                                slowMode = slowMode,
                                onToggleSlow = {
                                    slowMode = !slowMode
                                    question.audioKey?.takeIf { it.isNotBlank() }?.let { onPlayAudio(it, slowMode) }
                                },
                                onPlayAudio = onPlayAudio,
                                onSpeedSwipe = onSpeedSwipe,
                                modifier = stageModifier,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            LessonThumbZone(
                                session = session,
                                question = question,
                                soundFxEnabled = soundFxEnabled,
                                hapticsEnabled = hapticsEnabled,
                                onSelectOption = onSelectOption,
                                onTypedInputChange = onTypedInputChange,
                                onSubmitTyped = onSubmitTyped,
                                onSpeedSwipe = onSpeedSwipe,
                                onContinueAfterReveal = onContinueAfterReveal,
                            )
                        }
                    }
                }
            }

            if (question != null && session.mode != LessonMode.DIAGNOSTIC) {
                val pickedGlyph = session.pickedCharGlyph.orEmpty()
                val expectedGlyph = question.targetWord.ifBlank { question.explainJp }
                val isKanaLookalikeReveal = question.isKanaLookalike &&
                    !isJlpt &&
                    pickedGlyph.length <= 2 &&
                    expectedGlyph.length <= 2

                when (session.phase) {
                    AnswerPhase.MNEMONIC_PROMPT -> {
                        SocraticRevealSheet(
                            session = session,
                            question = question,
                            slowMode = slowMode,
                            onAnswerSocratic = onAnswerSocratic,
                            onContinue = onContinueAfterReveal,
                            onMnemonicDraftChange = onMnemonicDraftChange,
                            onSaveMnemonic = onSaveMnemonic,
                            onSkipMnemonic = onSkipMnemonic,
                            onPlayAudio = onPlayAudio,
                        )
                    }

                    AnswerPhase.SOCRATIC_PROBE,
                    AnswerPhase.REVEALED_WRONG,
                    -> {
                        if (isKanaLookalikeReveal) {
                            SocraticRevealSheet(
                                session = session,
                                question = question,
                                slowMode = slowMode,
                                onAnswerSocratic = onAnswerSocratic,
                                onContinue = onContinueAfterReveal,
                                onMnemonicDraftChange = onMnemonicDraftChange,
                                onSaveMnemonic = onSaveMnemonic,
                                onSkipMnemonic = onSkipMnemonic,
                                onPlayAudio = onPlayAudio,
                            )
                        } else {
                            JlptBreakdownSheet(
                                session = session,
                                question = question,
                                isCorrect = false,
                                slowMode = slowMode,
                                onContinue = onContinueAfterReveal,
                                onPlayAudio = onPlayAudio,
                            )
                        }
                    }

                    AnswerPhase.REVEALED_CORRECT -> {
                        if (isJlpt) {
                            JlptBreakdownSheet(
                                session = session,
                                question = question,
                                isCorrect = true,
                                slowMode = slowMode,
                                onContinue = onContinueAfterReveal,
                                onPlayAudio = onPlayAudio,
                            )
                        }
                    }

                    else -> Unit
                }
            }
        }
    }
}
