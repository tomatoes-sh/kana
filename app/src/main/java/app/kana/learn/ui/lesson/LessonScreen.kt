package app.kana.learn.ui.lesson

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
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
import app.kana.learn.ui.glass.LiquidGlassHeaderPill
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.tabular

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
    var showFurigana by remember { mutableStateOf(true) }
    var errorShakeTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(session.currentIndex, session.phase) {
        if (session.phase == AnswerPhase.SOCRATIC_PROBE || session.phase == AnswerPhase.REVEALED_WRONG) {
            errorShakeTrigger += 1
        }
    }

    LaunchedEffect(question?.id, audioAutoPlay) {
        val key = question?.audioKey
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

    val supportsFurigana = question?.kind in setOf(
        ExerciseKind.JLPT_KANJI_MEANING,
        ExerciseKind.JLPT_KANJI_READING,
        ExerciseKind.JLPT_VOCAB_MEANING,
        ExerciseKind.JLPT_VOCAB_AUDIO,
        ExerciseKind.JLPT_GRAMMAR_CLOZE,
        ExerciseKind.JLPT_READING_PASSAGE,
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
                    supportsFurigana = supportsFurigana,
                    showFurigana = showFurigana,
                    onClose = onClose,
                    onPlay = { key -> onPlayAudio(key, slowMode) },
                    onToggleSlow = {
                        slowMode = !slowMode
                        question?.audioKey?.takeIf { it.isNotBlank() }?.let { onPlayAudio(it, slowMode) }
                    },
                    onToggleFurigana = { showFurigana = !showFurigana },
                )

                Spacer(modifier = Modifier.height(10.dp))

                if (question != null) {
                    val sheetOpen = session.mode != LessonMode.DIAGNOSTIC && session.phase in setOf(
                        AnswerPhase.SOCRATIC_PROBE,
                        AnswerPhase.REVEALED_WRONG,
                        AnswerPhase.MNEMONIC_PROMPT,
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .alpha(if (sheetOpen) 0.14f else 1f)
                            .dampedErrorShake(errorShakeTrigger),
                    ) {
                        AnimatedContent(
                            targetState = session.currentIndex to question,
                            contentKey = { (idx, q) -> "${idx}_${q.id}" },
                            transitionSpec = {
                                if (reduceMotion) {
                                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                                } else {
                                    val forward = targetState.first >= initialState.first
                                    val slideSpec = KanaSprings.snappyOrFade<IntOffset>(false)
                                    val enter = slideInHorizontally(animationSpec = slideSpec) { w ->
                                        if (forward) w / 3 else -w / 3
                                    } + fadeIn(tween(160))
                                    val exit = slideOutHorizontally(animationSpec = slideSpec) { w ->
                                        if (forward) -w / 4 else w / 4
                                    } + fadeOut(tween(130))
                                    enter togetherWith exit
                                }
                            },
                            label = "lessonPromptProgression",
                            modifier = Modifier.fillMaxSize(),
                        ) { (_, animatedQuestion) ->
                            LessonPromptStage(
                                session = session,
                                question = animatedQuestion,
                                showFurigana = showFurigana,
                                slowMode = slowMode,
                                onPlayAudio = onPlayAudio,
                                onTypedInputChange = onTypedInputChange,
                                onSubmitTyped = onSubmitTyped,
                                onSpeedSwipe = onSpeedSwipe,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    LessonThumbZone(
                        session = session,
                        question = question,
                        onSelectOption = onSelectOption,
                        onSubmitTyped = onSubmitTyped,
                        onSpeedSwipe = onSpeedSwipe,
                        onContinueAfterReveal = onContinueAfterReveal,
                    )
                }
            }

            if (question != null && session.mode != LessonMode.DIAGNOSTIC) {
                when (session.phase) {
                    AnswerPhase.SOCRATIC_PROBE,
                    AnswerPhase.REVEALED_WRONG,
                    AnswerPhase.MNEMONIC_PROMPT,
                    -> {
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
                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun LessonTopBar(
    session: LessonSessionState,
    progress: Float,
    audioKey: String?,
    slowMode: Boolean,
    supportsFurigana: Boolean,
    showFurigana: Boolean,
    onClose: () -> Unit,
    onPlay: (String) -> Unit,
    onToggleSlow: () -> Unit,
    onToggleFurigana: () -> Unit,
) {
    val palette = KanaThemeTokens.palette

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(palette.studyPlate)
                .clickable(role = Role.Button, onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = KanaIcons.Close,
                contentDescription = "Close lesson",
                tint = palette.inkPrimary,
                modifier = Modifier.size(20.dp),
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val label = when (session.mode) {
                    LessonMode.SPEED_ROUND -> "60s sprint"
                    LessonMode.DIAGNOSTIC -> diagnosticMilestoneLabel(session.currentIndex)
                    else -> session.title
                }
                Text(
                    text = label,
                    color = palette.inkSecondary,
                    style = KanaType.footnote,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(modifier = Modifier.width(6.dp))
                val counter = if (session.mode == LessonMode.SPEED_ROUND) {
                    "${session.speedSecondsLeft}s"
                } else {
                    "${(session.currentIndex + 1).coerceAtMost(session.questions.size)}/${session.questions.size}"
                }
                Text(
                    text = counter,
                    color = if (session.mode == LessonMode.SPEED_ROUND && session.speedSecondsLeft <= 10) {
                        palette.vermilion
                    } else {
                        palette.inkSecondary
                    },
                    style = KanaType.footnote.tabular(),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(palette.wakeUnlit),
            ) {
                val fillFrac = if (session.mode == LessonMode.SPEED_ROUND) {
                    (session.speedSecondsLeft / 60f).coerceIn(0f, 1f)
                } else {
                    progress
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fillFrac)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(palette.vermilion),
                )
            }
        }

        if (!audioKey.isNullOrBlank()) {
            UnifiedStudioAudioPill(
                slowMode = slowMode,
                onPlay = { onPlay(audioKey) },
                onToggleSlow = onToggleSlow,
            )
        }

        if (supportsFurigana) {
            LiquidGlassHeaderPill(
                onClick = onToggleFurigana,
                tintColor = if (showFurigana) palette.indigoSoft else null,
                isTinted = showFurigana,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    text = "ふ",
                    color = if (showFurigana) palette.indigo else palette.inkMuted,
                    style = KanaType.subhead.copy(
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Black,
                    ),
                )
            }
        }
    }
}

private fun diagnosticMilestoneLabel(index: Int): String = when {
    index < 10 -> "First 10"
    index < 20 -> "Middle 10"
    else -> "Final 10"
}
