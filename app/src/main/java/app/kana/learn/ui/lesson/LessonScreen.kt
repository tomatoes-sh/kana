package app.kana.learn.ui.lesson

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import app.kana.learn.data.CurriculumRepository
import app.kana.learn.model.AnswerPhase
import app.kana.learn.model.CompanionProfile
import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.ExerciseKind
import app.kana.learn.model.LessonMode
import app.kana.learn.model.LessonOption
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.components.KanaSprings
import app.kana.learn.ui.components.WashiBackground
import app.kana.learn.ui.components.WashiPattern
import app.kana.learn.ui.components.dampedErrorShake
import app.kana.learn.ui.lottie.CastReaction
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaMotion
import app.kana.learn.ui.theme.KanaSpacing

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
    repo: CurriculumRepository? = null,
    confusions: List<ConfusionEntry> = emptyList(),
    modifier: Modifier = Modifier,
) {
    if (session.finished) {
        LessonCompleteView(session, companion, onFinishExit, onRetrySession, repo, confusions, modifier)
        return
    }

    val reduceMotion = rememberEffectiveReduceMotion()
    val question = session.questions.getOrNull(session.currentIndex)
    var slowMode by remember(slowAudioDefault) { mutableStateOf(slowAudioDefault) }
    var furiganaRevealed by remember(question?.id) { mutableStateOf(false) }
    var errorShakeTrigger by remember { mutableIntStateOf(0) }
    var correctBurstTrigger by remember { mutableIntStateOf(0) }
    var streakBurstTrigger by remember { mutableIntStateOf(0) }
    var progressPulseTrigger by remember { mutableIntStateOf(0) }
    var prevCombo by remember { mutableIntStateOf(session.comboStreak) }
    var prevIndex by remember { mutableIntStateOf(session.currentIndex) }

    LaunchedEffect(session.currentIndex, session.phase) {
        if (session.phase == AnswerPhase.SOCRATIC_PROBE || session.phase == AnswerPhase.REVEALED_WRONG) errorShakeTrigger += 1
        if (session.phase == AnswerPhase.REVEALED_CORRECT) correctBurstTrigger += 1
        if (session.currentIndex > prevIndex) progressPulseTrigger += 1
        prevIndex = session.currentIndex
    }

    LaunchedEffect(session.comboStreak) {
        if (session.comboStreak >= 5 && session.comboStreak > prevCombo) streakBurstTrigger += 1
        prevCombo = session.comboStreak
    }

    LaunchedEffect(question?.id, audioAutoPlay) {
        val q = question ?: return@LaunchedEffect
        if (q.kind == ExerciseKind.STUDY_INTRO) return@LaunchedEffect
        val key = q.audioKey
        if (audioAutoPlay && !key.isNullOrBlank()) onPlayAudio(key, slowMode)
    }

    val progress = if (session.questions.isEmpty()) 0f else (session.currentIndex.toFloat() / session.questions.size.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = if (reduceMotion) tween(KanaMotion.REDUCE_MOTION_FADE_MS, easing = KanaMotion.settleEasing) else KanaMotion.progressAdvanceSpec(),
        label = "r43LessonProgress",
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
        targetValue = if (sheetOpen) KanaAlphas.lessonStageDim else 1f,
        animationSpec = KanaSprings.smoothOrFade(reduceMotion),
        label = "lessonStageDim",
    )
    val castReaction = when (session.phase) {
        AnswerPhase.REVEALED_CORRECT -> CastReaction.CELEBRATE
        AnswerPhase.SOCRATIC_PROBE, AnswerPhase.REVEALED_WRONG -> CastReaction.MISS
        else -> CastReaction.IDLE
    }
    val castReactionKey = session.currentIndex * 10 + session.phase.ordinal

    WashiBackground(modifier = modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.sm),
            ) {
                LessonTopBar(
                    session = session,
                    progress = animatedProgress,
                    progressPulseTrigger = progressPulseTrigger,
                    audioKey = question?.audioKey,
                    slowMode = slowMode,
                    supportsFuriganaHint = supportsFuriganaHint,
                    furiganaRevealed = furiganaRevealed,
                    streakBurstTrigger = streakBurstTrigger,
                    onClose = onClose,
                    onPlay = { key -> onPlayAudio(key, slowMode) },
                    onToggleFuriganaHint = {
                        val next = !furiganaRevealed
                        furiganaRevealed = next
                        if (next) onMarkHintUsed()
                    },
                )

                Spacer(modifier = Modifier.height(KanaSpacing.smPlus))

                if (question != null) {
                    val stageModifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .alpha(stageAlpha)
                        .dampedErrorShake(errorShakeTrigger)

                    when (question.kind) {
                        ExerciseKind.STUDY_INTRO -> StudyIntroCard(
                            question = question,
                            slowMode = slowMode,
                            audioAutoPlay = audioAutoPlay,
                            onPlayAudio = onPlayAudio,
                            onAcknowledgeIntro = onAcknowledgeIntro,
                            modifier = stageModifier,
                        )

                        ExerciseKind.SENTENCE_BUILD -> SentenceBuilderStage(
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

                        ExerciseKind.STROKE_TRACE -> FingerStrokeCanvas(
                            question = question,
                            phase = session.phase,
                            soundFxEnabled = soundFxEnabled,
                            hapticsEnabled = hapticsEnabled,
                            onCompleteStrokeTrace = onCompleteStrokeTrace,
                            onContinueAfterReveal = onContinueAfterReveal,
                            modifier = stageModifier,
                        )

                        ExerciseKind.PAIR_MATCH_4X2 -> {
                            PairMatchStage(
                                question = question,
                                soundFxEnabled = soundFxEnabled,
                                hapticsEnabled = hapticsEnabled,
                                onCompletePairMatch = onCompletePairMatch,
                                modifier = stageModifier,
                            )
                            Spacer(modifier = Modifier.height(KanaSpacing.smPlus))
                            LessonThumbZone(
                                session = session,
                                question = question,
                                correctBurstTrigger = correctBurstTrigger,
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
                                reaction = castReaction,
                                reactionKey = castReactionKey,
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
                            Spacer(modifier = Modifier.height(KanaSpacing.md))
                            LessonThumbZone(
                                session = session,
                                question = question,
                                correctBurstTrigger = correctBurstTrigger,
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

            AnimatedVisibility(
                visible = sheetOpen,
                enter = if (reduceMotion) {
                    fadeIn(tween(KanaMotion.REDUCE_MOTION_FADE_MS, easing = KanaMotion.settleEasing))
                } else {
                    fadeIn(KanaMotion.bannerEnterSpec()) + slideInVertically(KanaMotion.bannerEnterSpec()) { it / KanaMotion.BANNER_SLIDE_DIVISOR }
                },
                exit = if (reduceMotion) {
                    fadeOut(tween(KanaMotion.REDUCE_MOTION_FADE_MS, easing = KanaMotion.settleEasing))
                } else {
                    fadeOut(KanaMotion.bannerExitSpec()) + slideOutVertically(KanaMotion.bannerExitSpec()) { it / KanaMotion.BANNER_SLIDE_DIVISOR }
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                question?.let { q ->
                    val pickedGlyph = session.pickedCharGlyph.orEmpty()
                    val expectedGlyph = q.targetWord.ifBlank { q.explainJp }
                    val isKanaLookalikeReveal = q.isKanaLookalike && !isJlpt && pickedGlyph.length <= 2 && expectedGlyph.length <= 2

                    when (session.phase) {
                        AnswerPhase.MNEMONIC_PROMPT -> SocraticRevealSheet(
                            session = session, question = q, slowMode = slowMode,
                            onAnswerSocratic = onAnswerSocratic, onContinue = onContinueAfterReveal,
                            onMnemonicDraftChange = onMnemonicDraftChange, onSaveMnemonic = onSaveMnemonic,
                            onSkipMnemonic = onSkipMnemonic, onPlayAudio = onPlayAudio,
                        )
                        AnswerPhase.SOCRATIC_PROBE, AnswerPhase.REVEALED_WRONG -> {
                            if (isKanaLookalikeReveal) {
                                SocraticRevealSheet(
                                    session = session, question = q, slowMode = slowMode,
                                    onAnswerSocratic = onAnswerSocratic, onContinue = onContinueAfterReveal,
                                    onMnemonicDraftChange = onMnemonicDraftChange, onSaveMnemonic = onSaveMnemonic,
                                    onSkipMnemonic = onSkipMnemonic, onPlayAudio = onPlayAudio,
                                )
                            } else {
                                JlptBreakdownSheet(
                                    session = session, question = q, isCorrect = false, slowMode = slowMode,
                                    onContinue = onContinueAfterReveal, onPlayAudio = onPlayAudio,
                                )
                            }
                        }
                        AnswerPhase.REVEALED_CORRECT -> JlptBreakdownSheet(
                            session = session, question = q, isCorrect = true, slowMode = slowMode,
                            onContinue = onContinueAfterReveal, onPlayAudio = onPlayAudio,
                        )
                        else -> Unit
                    }
                }
            }
        }
    }
}
