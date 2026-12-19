package app.kana.learn.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.*
import app.kana.learn.ui.components.DraggableCardSwap
import app.kana.learn.ui.components.NonBlockingUndoCapsule
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.*

@Composable
fun ReviewScreen(
    state: ReviewUiState,
    audioAutoPlay: Boolean,
    slowAudioDefault: Boolean,
    onSelectDeck: (deckId: String) -> Unit,
    onRevealAnswer: () -> Unit,
    onGradeCard: (SrsGrade) -> Unit,
    onUndo: () -> Unit,
    onBuryCard: () -> Unit,
    onSuspendCard: () -> Unit,
    onSetFlag: (CardFlag) -> Unit,
    onToggleFurigana: () -> Unit,
    onOpenStats: () -> Unit,
    onDismissStats: () -> Unit,
    onPlayAudio: (audioKey: String, slow: Boolean) -> Unit,
    onOpenPath: () -> Unit,
    onStartSpeedRound: () -> Unit,
    onStudyAheadNow: () -> Unit = {},
    onClearUndoToast: () -> Unit = {},
    bottomDockPadding: PaddingValues = PaddingValues(bottom = 96.dp),
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    var slowMode by remember(slowAudioDefault) { mutableStateOf(slowAudioDefault) }
    var showAnkiGuideSheet by remember { mutableStateOf(false) }
    var showDeckPickerSheet by remember { mutableStateOf(false) }

    var swipeNonce by remember { mutableIntStateOf(0) }
    var programmaticSignal by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var programmaticStamp by remember { mutableStateOf<String?>(null) }
    var pendingGrade by remember { mutableStateOf<SrsGrade?>(null) }

    val card = state.currentCard
    val activeDeck = state.decks.firstOrNull { it.id == state.activeDeckId }
    val hasUndoToast = !state.undoToastLabel.isNullOrBlank()

    LaunchedEffect(card?.id) {
        pendingGrade = null
        programmaticSignal = null
        programmaticStamp = null
    }

    LaunchedEffect(card?.id, audioAutoPlay) {
        val wordKey = card?.wordAudio?.ifBlank { null }
        if (audioAutoPlay && wordKey != null) onPlayAudio(wordKey, slowMode)
    }

    val explicitTotal = state.newCount + state.learningCount + state.reviewCount
    val resolvedNew = if (explicitTotal == 0 && state.dueRemaining > 0) activeDeck?.newCount ?: 0 else state.newCount
    val resolvedLearn = state.learningCount
    val resolvedReview = if (explicitTotal == 0 && state.dueRemaining > 0) {
        (state.dueRemaining - resolvedNew).coerceAtLeast(0)
    } else {
        state.reviewCount
    }
    val resolvedBucket = remember(state.activeQueueBucket, state.cardStageBadge, card?.state) {
        if (state.cardStageBadge.isNotBlank()) state.activeQueueBucket
        else when (card?.state) {
            SrsState.NEW.id -> "new"
            SrsState.LEARNING.id, SrsState.RELEARNING.id -> "learning"
            SrsState.REVIEW.id -> "review"
            else -> state.activeQueueBucket
        }
    }
    val resolvedStage = remember(state.cardStageBadge, card?.state, card?.fsrs?.stepIndex) {
        state.cardStageBadge.ifBlank { fallbackStageBadge(card) }
    }
    val resolvedSubs = remember(state.gradeActionSubtitles, card?.state, card?.fsrs?.stepIndex) {
        state.gradeActionSubtitles.ifEmpty { fallbackGradeSubtitles(card) }
    }

    fun triggerButtonGrade(grade: SrsGrade) {
        if (pendingGrade != null || card == null) return
        pendingGrade = grade
        swipeNonce += 1
        programmaticStamp = grade.label
        programmaticSignal = swipeNonce to if (grade == SrsGrade.AGAIN) -1 else 1
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(bottomDockPadding)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        ReviewStudioHeader(
            state = state,
            activeDeckTitle = activeDeck?.title ?: "All decks",
            slowMode = slowMode,
            onOpenDeckPicker = { showDeckPickerSheet = true },
            onOpenStats = onOpenStats,
            onUndo = onUndo,
            onToggleFurigana = onToggleFurigana,
            onToggleSlow = { slowMode = !slowMode },
            onBuryCard = onBuryCard,
            onSuspendCard = onSuspendCard,
            onSetFlag = onSetFlag,
        )

        Spacer(Modifier.height(8.dp))

        AnkiThreeCounterStrip(
            newCount = resolvedNew,
            learningCount = resolvedLearn,
            reviewCount = resolvedReview,
            activeBucket = if (card != null) resolvedBucket else "",
            onOpenGuide = { showAnkiGuideSheet = true },
        )

        Spacer(Modifier.height(10.dp))

        when {
            card == null && state.nextLearningReadyAtMs != null -> {
                ReviewLearningCooldownState(
                    readyAtMs = state.nextLearningReadyAtMs,
                    pendingCount = state.learningPendingCount.coerceAtLeast(1),
                    onStudyAheadNow = onStudyAheadNow,
                    onOpenPath = onOpenPath,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
            card == null -> {
                ReviewEmptyState(
                    isEmptyDeck = activeDeck != null && activeDeck.totalCount == 0,
                    reviewsToday = state.stats.reviewsToday,
                    deckTitle = activeDeck?.title ?: "All decks",
                    onOpenPath = onOpenPath,
                    onStartSpeedRound = onStartSpeedRound,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
            else -> {
                DraggableCardSwap(
                    cardKey = card.id,
                    enabled = state.isRevealed && pendingGrade == null,
                    leftLabel = "Again",
                    rightLabel = "Good",
                    onSwipeLeft = { onGradeCard(SrsGrade.AGAIN) },
                    onSwipeRight = { onGradeCard(SrsGrade.GOOD) },
                    programmaticSwipeSignal = programmaticSignal,
                    programmaticStampLabel = programmaticStamp,
                    onProgrammaticSwipeComplete = {
                        val gradeToCommit = pendingGrade
                        pendingGrade = null
                        programmaticSignal = null
                        programmaticStamp = null
                        if (gradeToCommit != null) onGradeCard(gradeToCommit)
                    },
                    peekContent = state.nextPeekCard?.let { next ->
                        {
                            StudyPlate(elevated = false, cornerRadius = 24.dp, modifier = Modifier.fillMaxSize()) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = next.frontText,
                                        color = palette.inkMuted.copy(alpha = 0.34f),
                                        fontFamily = ZenKakuFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (next.frontText.length <= 2) 84.sp else 36.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    ReviewFlashcardPlate(
                        card = card,
                        isRevealed = state.isRevealed,
                        showFurigana = state.showFurigana,
                        slowMode = slowMode,
                        stageBadge = resolvedStage,
                        activeQueueBucket = resolvedBucket,
                        hideFlipHint = hasUndoToast,
                        onTapReveal = { if (!state.isRevealed) onRevealAnswer() },
                        onPlayWordAudio = { key -> onPlayAudio(key, slowMode) },
                        onPlaySentenceAudio = { key -> onPlayAudio(key, slowMode) },
                        onToggleSlow = { slowMode = !slowMode },
                    )
                }
            }
        }

        // Dedicated non-overlapping slot between the flashcard and bottom grading bar
        Box(
            modifier = Modifier.fillMaxWidth().padding(top = if (hasUndoToast) 8.dp else 0.dp),
            contentAlignment = Alignment.Center,
        ) {
            NonBlockingUndoCapsule(
                label = state.undoToastLabel.orEmpty(),
                visible = hasUndoToast,
                onUndo = onUndo,
                onDismiss = onClearUndoToast,
            )
        }

        if (card != null) {
            Spacer(Modifier.height(10.dp))
            ReviewGradingBar(
                isRevealed = state.isRevealed,
                intervalLabels = state.intervalLabels,
                gradeActionSubtitles = resolvedSubs,
                enabled = pendingGrade == null,
                onRevealAnswer = onRevealAnswer,
                onGradeCard = ::triggerButtonGrade,
            )
        }
    }

    if (showDeckPickerSheet) {
        ReviewDeckPickerSheet(
            decks = state.decks,
            activeDeckId = state.activeDeckId,
            onSelectDeck = { id ->
                showDeckPickerSheet = false
                onSelectDeck(id)
            },
            onDismiss = { showDeckPickerSheet = false },
        )
    }
    if (state.showStatsSheet) {
        ReviewStatsSheet(stats = state.stats, deckTitle = activeDeck?.title ?: "All decks", onDismiss = onDismissStats)
    }
    if (showAnkiGuideSheet) {
        AnkiSchedulingGuideSheet(onDismiss = { showAnkiGuideSheet = false })
    }
}

@Composable
private fun ReviewGradingBar(
    isRevealed: Boolean,
    intervalLabels: Map<SrsGrade, String>,
    gradeActionSubtitles: Map<SrsGrade, String>,
    enabled: Boolean,
    onRevealAnswer: () -> Unit,
    onGradeCard: (SrsGrade) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    Box(modifier = Modifier.fillMaxWidth().height(74.dp), contentAlignment = Alignment.Center) {
        if (!isRevealed) {
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .iosPressScale(pressed = pressed && enabled)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.vermilion)
                    .clickable(enabled = enabled, interactionSource = interaction, indication = null, role = Role.Button, onClick = onRevealAnswer),
                contentAlignment = Alignment.Center,
            ) {
                Text("Show answer", color = Color.White, style = KanaType.headline)
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Triple(SrsGrade.AGAIN, palette.ankiLearnRedSoft, palette.ankiLearnRed),
                    Triple(SrsGrade.HARD, palette.amberSoft, palette.amber),
                    Triple(SrsGrade.GOOD, palette.ankiReviewGreenSoft, palette.ankiReviewGreen),
                    Triple(SrsGrade.EASY, palette.ankiNewBlueSoft, palette.ankiNewBlue),
                ).forEach { (grade, bg, fg) ->
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val interval = intervalLabels[grade].orEmpty()
                    val subtitle = gradeActionSubtitles[grade].orEmpty()
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(72.dp)
                            .iosPressScale(pressed = pressed && enabled)
                            .clip(RoundedCornerShape(16.dp))
                            .background(bg)
                            .clickable(enabled = enabled, interactionSource = interaction, indication = null, role = Role.Button) {
                                onGradeCard(grade)
                            }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
                    ) {
                        Text(grade.label, color = fg, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (interval.isNotBlank()) {
                            Text(interval, color = fg.copy(alpha = 0.92f), style = KanaType.footnote.copy(lineHeight = 16.sp).tabular(), maxLines = 1)
                        }
                        if (subtitle.isNotBlank()) {
                            Text(subtitle, color = fg.copy(alpha = 0.78f), style = KanaType.caption2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

private fun fallbackStageBadge(card: SrsCard?): String = when (card?.state) {
    SrsState.NEW.id -> "New · Step 1 of 2"
    SrsState.LEARNING.id -> "Learning · Step ${(card.fsrs.stepIndex + 1).coerceIn(1, 2)} of 2"
    SrsState.RELEARNING.id -> "Relearning · Lapse"
    SrsState.REVIEW.id -> "Review · 90% recall"
    else -> "Review"
}

private fun fallbackGradeSubtitles(card: SrsCard?): Map<SrsGrade, String> = when (card?.state) {
    null -> emptyMap()
    SrsState.NEW.id, SrsState.LEARNING.id, SrsState.RELEARNING.id -> {
        val isLast = card.fsrs.stepIndex >= 1 || card.state == SrsState.RELEARNING.id
        mapOf(SrsGrade.AGAIN to "Reset", SrsGrade.HARD to "Hold step", SrsGrade.GOOD to if (isLast) "Graduate" else "Step 2", SrsGrade.EASY to "Graduate")
    }
    else -> mapOf(SrsGrade.AGAIN to "Relearn", SrsGrade.HARD to "Closer", SrsGrade.GOOD to "Target 90%", SrsGrade.EASY to "Boost")
}
