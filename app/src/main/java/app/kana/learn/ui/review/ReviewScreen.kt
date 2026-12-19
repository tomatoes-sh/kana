package app.kana.learn.ui.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.CardFlag
import app.kana.learn.model.ReviewUiState
import app.kana.learn.model.SrsCard
import app.kana.learn.model.SrsGrade
import app.kana.learn.model.SrsState
import app.kana.learn.ui.components.DraggableCardSwap
import app.kana.learn.ui.components.NonBlockingUndoCapsule
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.tabular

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

    // Programmatic button-driven swipe animation state for DraggableCardSwap v2
    var swipeNonce by remember { mutableIntStateOf(0) }
    var programmaticSignal by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var programmaticStamp by remember { mutableStateOf<String?>(null) }
    var pendingGrade by remember { mutableStateOf<SrsGrade?>(null) }

    val card = state.currentCard
    val activeDeck = state.decks.firstOrNull { it.id == state.activeDeckId }

    // Reset any pending animation when card identity changes (grade committed, undo, bury, deck switch)
    LaunchedEffect(card?.id) {
        pendingGrade = null
        programmaticSignal = null
        programmaticStamp = null
    }

    LaunchedEffect(card?.id, audioAutoPlay) {
        val wordKey = card?.wordAudio?.ifBlank { null }
        if (audioAutoPlay && wordKey != null) {
            onPlayAudio(wordKey, slowMode)
        }
    }

    // Resolve accurate Anki 3-counter values (preserving backward compatibility with legacy mock states)
    val explicitTotal = state.newCount + state.learningCount + state.reviewCount
    val resolvedNewCount = if (explicitTotal == 0 && state.dueRemaining > 0) {
        activeDeck?.newCount ?: 0
    } else {
        state.newCount
    }
    val resolvedLearnCount = state.learningCount
    val resolvedReviewCount = if (explicitTotal == 0 && state.dueRemaining > 0) {
        (state.dueRemaining - resolvedNewCount).coerceAtLeast(0)
    } else {
        state.reviewCount
    }
    val resolvedBucket = remember(state.activeQueueBucket, state.cardStageBadge, card?.state) {
        if (state.cardStageBadge.isNotBlank()) {
            state.activeQueueBucket
        } else {
            when (card?.state) {
                SrsState.NEW.id -> "new"
                SrsState.LEARNING.id, SrsState.RELEARNING.id -> "learning"
                SrsState.REVIEW.id -> "review"
                else -> state.activeQueueBucket
            }
        }
    }
    val resolvedStageBadge = remember(state.cardStageBadge, card?.state, card?.fsrs?.stepIndex) {
        if (state.cardStageBadge.isNotBlank()) {
            state.cardStageBadge
        } else {
            fallbackStageBadge(card)
        }
    }
    val resolvedSubtitles = remember(state.gradeActionSubtitles, card?.state, card?.fsrs?.stepIndex) {
        if (state.gradeActionSubtitles.isNotEmpty()) {
            state.gradeActionSubtitles
        } else {
            fallbackGradeSubtitles(card)
        }
    }

    fun triggerButtonGrade(grade: SrsGrade) {
        if (pendingGrade != null || card == null) return
        pendingGrade = grade
        swipeNonce += 1
        val dir = if (grade == SrsGrade.AGAIN) -1 else 1
        programmaticStamp = grade.label
        programmaticSignal = swipeNonce to dir
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottomDockPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            ReviewStudioHeader(
                state = state,
                activeDeckTitle = activeDeck?.title ?: "All decks",
                slowMode = slowMode,
                onSelectDeck = onSelectDeck,
                onOpenStats = onOpenStats,
                onUndo = onUndo,
                onToggleFurigana = onToggleFurigana,
                onToggleSlow = { slowMode = !slowMode },
                onBuryCard = onBuryCard,
                onSuspendCard = onSuspendCard,
                onSetFlag = onSetFlag,
            )

            Spacer(modifier = Modifier.height(8.dp))

            AnkiThreeCounterStrip(
                newCount = resolvedNewCount,
                learningCount = resolvedLearnCount,
                reviewCount = resolvedReviewCount,
                activeBucket = if (card != null) resolvedBucket else "",
                onOpenGuide = { showAnkiGuideSheet = true },
            )

            Spacer(modifier = Modifier.height(10.dp))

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
                    val isEmptyDeck = activeDeck != null && activeDeck.totalCount == 0
                    ReviewEmptyState(
                        isEmptyDeck = isEmptyDeck,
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
                            if (gradeToCommit != null) {
                                onGradeCard(gradeToCommit)
                            }
                        },
                        peekContent = state.nextPeekCard?.let { next ->
                            {
                                StudyPlate(
                                    elevated = false,
                                    cornerRadius = 24.dp,
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = next.frontText,
                                            color = palette.inkMuted.copy(alpha = 0.34f),
                                            fontFamily = ZenKakuFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = if (next.frontText.length <= 2) 84.sp else 38.sp,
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
                            stageBadge = resolvedStageBadge,
                            activeQueueBucket = resolvedBucket,
                            onTapReveal = { if (!state.isRevealed) onRevealAnswer() },
                            onPlayWordAudio = { key -> onPlayAudio(key, slowMode) },
                            onPlaySentenceAudio = { key -> onPlayAudio(key, slowMode) },
                            onToggleSlow = { slowMode = !slowMode },
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    ReviewGradingBar(
                        isRevealed = state.isRevealed,
                        intervalLabels = state.intervalLabels,
                        gradeActionSubtitles = resolvedSubtitles,
                        enabled = pendingGrade == null,
                        onRevealAnswer = onRevealAnswer,
                        onGradeCard = ::triggerButtonGrade,
                    )
                }
            }
        }

        // Non-blocking floating Undo capsule anchored cleanly above the bottom action bar
        val toastText = state.undoToastLabel
        NonBlockingUndoCapsule(
            label = toastText.orEmpty(),
            visible = !toastText.isNullOrBlank(),
            onUndo = onUndo,
            onDismiss = onClearUndoToast,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp)
                .padding(
                    bottom = bottomDockPadding.calculateBottomPadding() + if (card != null) 84.dp else 18.dp,
                ),
        )
    }

    if (state.showStatsSheet) {
        ReviewStatsSheet(
            stats = state.stats,
            deckTitle = activeDeck?.title ?: "All decks",
            onDismiss = onDismissStats,
        )
    }

    if (showAnkiGuideSheet) {
        AnkiSchedulingGuideSheet(
            onDismiss = { showAnkiGuideSheet = false },
        )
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

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(76.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (!isRevealed) {
            SpringKeycap(
                onClick = onRevealAnswer,
                enabled = enabled,
                containerColor = palette.vermilion,
                contentColor = Color.White,
                borderColor = Color.Transparent,
                cornerRadius = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
            ) {
                Text(
                    text = "Show answer",
                    color = Color.White,
                    style = KanaType.headline,
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                val gradeSpecs = listOf(
                    Triple(SrsGrade.AGAIN, palette.ankiLearnRedSoft, palette.ankiLearnRed),
                    Triple(SrsGrade.HARD, palette.amberSoft, palette.amber),
                    Triple(SrsGrade.GOOD, palette.ankiReviewGreenSoft, palette.ankiReviewGreen),
                    Triple(SrsGrade.EASY, palette.ankiNewBlueSoft, palette.ankiNewBlue),
                )
                gradeSpecs.forEach { (grade, bg, fg) ->
                    val interval = intervalLabels[grade].orEmpty()
                    val subtitle = gradeActionSubtitles[grade].orEmpty()
                    SpringKeycap(
                        onClick = { onGradeCard(grade) },
                        enabled = enabled,
                        containerColor = bg,
                        contentColor = fg,
                        borderColor = Color.Transparent,
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(horizontal = 3.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(74.dp),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
                        ) {
                            Text(
                                text = grade.label,
                                color = fg,
                                fontFamily = ZenMaruFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                lineHeight = 18.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (interval.isNotBlank()) {
                                Text(
                                    text = interval,
                                    color = fg.copy(alpha = 0.94f),
                                    style = KanaType.footnote.copy(lineHeight = 16.sp).tabular(),
                                    maxLines = 1,
                                )
                            }
                            if (subtitle.isNotBlank()) {
                                Text(
                                    text = subtitle,
                                    color = fg.copy(alpha = 0.80f),
                                    fontFamily = ZenMaruFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.5.sp,
                                    lineHeight = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun fallbackStageBadge(card: SrsCard?): String {
    if (card == null) return ""
    return when (card.state) {
        SrsState.NEW.id -> "New · Step 1 of 2"
        SrsState.LEARNING.id -> "Learning · Step ${(card.fsrs.stepIndex + 1).coerceIn(1, 2)} of 2"
        SrsState.RELEARNING.id -> "Relearning · Lapse"
        SrsState.REVIEW.id -> "Review · 90% recall"
        else -> "Review"
    }
}

private fun fallbackGradeSubtitles(card: SrsCard?): Map<SrsGrade, String> {
    if (card == null) return emptyMap()
    return when (card.state) {
        SrsState.NEW.id, SrsState.LEARNING.id, SrsState.RELEARNING.id -> {
            val isLastStep = card.fsrs.stepIndex >= 1 || card.state == SrsState.RELEARNING.id
            mapOf(
                SrsGrade.AGAIN to "Reset",
                SrsGrade.HARD to "Hold step",
                SrsGrade.GOOD to if (isLastStep) "Graduate" else "Step 2",
                SrsGrade.EASY to "Graduate",
            )
        }
        else -> mapOf(
            SrsGrade.AGAIN to "Relearn",
            SrsGrade.HARD to "Closer",
            SrsGrade.GOOD to "Target 90%",
            SrsGrade.EASY to "Boost",
        )
    }
}
