package app.kana.learn.ui.review

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import app.kana.learn.model.CardFlag
import app.kana.learn.model.ReviewUiState
import app.kana.learn.model.SrsCard
import app.kana.learn.model.SrsGrade
import app.kana.learn.model.SrsState
import app.kana.learn.ui.components.DraggableCardSwap
import app.kana.learn.ui.components.NonBlockingUndoCapsule
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.lottie.CastReaction
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaStudyGlyphType
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenKakuFamily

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
    bottomDockPadding: PaddingValues = PaddingValues(bottom = KanaSpacing.castAvatarHero),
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

    var reviewCombo by remember { mutableIntStateOf(0) }
    var streakBurstTrigger by remember { mutableIntStateOf(0) }
    var correctBurstTrigger by remember { mutableIntStateOf(0) }
    var castReaction by remember { mutableStateOf(CastReaction.IDLE) }
    var castReactionKey by remember { mutableIntStateOf(0) }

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

    fun commitGrade(grade: SrsGrade) {
        when (grade) {
            SrsGrade.GOOD, SrsGrade.EASY -> {
                reviewCombo += 1
                correctBurstTrigger += 1
                castReaction = CastReaction.CELEBRATE
                castReactionKey += 1
                if (reviewCombo >= 5 && reviewCombo % 5 == 0) streakBurstTrigger += 1
            }
            SrsGrade.AGAIN -> {
                reviewCombo = 0
                castReaction = CastReaction.MISS
                castReactionKey += 1
            }
            SrsGrade.HARD -> castReaction = CastReaction.IDLE
        }
        onGradeCard(grade)
    }

    val explicitTotal = state.newCount + state.learningCount + state.reviewCount
    val resolvedNew = if (explicitTotal == 0 && state.dueRemaining > 0) activeDeck?.newCount ?: 0 else state.newCount
    val resolvedLearn = state.learningCount
    val resolvedReview = if (explicitTotal == 0 && state.dueRemaining > 0) (state.dueRemaining - resolvedNew).coerceAtLeast(0) else state.reviewCount
    val resolvedBucket = remember(state.activeQueueBucket, state.cardStageBadge, card?.state) {
        if (state.cardStageBadge.isNotBlank()) state.activeQueueBucket
        else when (card?.state) {
            SrsState.NEW.id -> "new"
            SrsState.LEARNING.id, SrsState.RELEARNING.id -> "learning"
            SrsState.REVIEW.id -> "review"
            else -> state.activeQueueBucket
        }
    }
    val resolvedStage = remember(state.cardStageBadge, card?.state, card?.fsrs?.stepIndex) { state.cardStageBadge.ifBlank { fallbackStageBadge(card) } }
    val resolvedSubs = remember(state.gradeActionSubtitles, card?.state, card?.fsrs?.stepIndex) { state.gradeActionSubtitles.ifEmpty { fallbackGradeSubtitles(card) } }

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
            .padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.sm),
    ) {
        ReviewStudioHeader(
            state = state,
            activeDeckTitle = activeDeck?.title ?: "All decks",
            slowMode = slowMode,
            reviewCombo = reviewCombo,
            streakBurstTrigger = streakBurstTrigger,
            onOpenDeckPicker = { showDeckPickerSheet = true },
            onOpenStats = onOpenStats,
            onUndo = onUndo,
            onToggleFurigana = onToggleFurigana,
            onToggleSlow = { slowMode = !slowMode },
            onBuryCard = onBuryCard,
            onSuspendCard = onSuspendCard,
            onSetFlag = onSetFlag,
        )

        Spacer(Modifier.height(KanaSpacing.sm))

        AnkiThreeCounterStrip(
            newCount = resolvedNew,
            learningCount = resolvedLearn,
            reviewCount = resolvedReview,
            activeBucket = if (card != null) resolvedBucket else "",
            onOpenGuide = { showAnkiGuideSheet = true },
        )

        Spacer(Modifier.height(KanaSpacing.smPlus))

        when {
            card == null && state.nextLearningReadyAtMs != null -> ReviewLearningCooldownState(
                readyAtMs = state.nextLearningReadyAtMs,
                pendingCount = state.learningPendingCount.coerceAtLeast(1),
                onStudyAheadNow = onStudyAheadNow,
                onOpenPath = onOpenPath,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            card == null -> ReviewEmptyState(
                isEmptyDeck = activeDeck != null && activeDeck.totalCount == 0,
                reviewsToday = state.stats.reviewsToday,
                deckTitle = activeDeck?.title ?: "All decks",
                onOpenPath = onOpenPath,
                onStartSpeedRound = onStartSpeedRound,
                onOpenDeckPicker = { showDeckPickerSheet = true },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            else -> DraggableCardSwap(
                cardKey = card.id,
                enabled = state.isRevealed && pendingGrade == null,
                leftLabel = "Again",
                rightLabel = "Good",
                onSwipeLeft = { commitGrade(SrsGrade.AGAIN) },
                onSwipeRight = { commitGrade(SrsGrade.GOOD) },
                programmaticSwipeSignal = programmaticSignal,
                programmaticStampLabel = programmaticStamp,
                onProgrammaticSwipeComplete = {
                    val gradeToCommit = pendingGrade
                    pendingGrade = null
                    programmaticSignal = null
                    programmaticStamp = null
                    if (gradeToCommit != null) commitGrade(gradeToCommit)
                },
                peekContent = state.nextPeekCard?.let { next ->
                    {
                        StudyPlate(elevated = false, cornerRadius = KanaRadii.sheet, modifier = Modifier.fillMaxSize()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                val peekStyle = if (next.frontText.length <= 2) KanaStudyGlyphType.heroLg else KanaStudyGlyphType.preview
                                Text(
                                    text = next.frontText,
                                    color = palette.inkMuted.copy(alpha = KanaAlphas.peekCardText),
                                    style = peekStyle.copy(fontFamily = ZenKakuFamily, fontWeight = FontWeight.Bold),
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
                    castReaction = castReaction,
                    castReactionKey = castReactionKey,
                    hideFlipHint = hasUndoToast,
                    onTapReveal = { if (!state.isRevealed) onRevealAnswer() },
                    onPlayWordAudio = { key -> onPlayAudio(key, slowMode) },
                    onPlaySentenceAudio = { key -> onPlayAudio(key, slowMode) },
                    onToggleSlow = { slowMode = !slowMode },
                )
            }
        }

        Box(
            modifier = Modifier.fillMaxWidth().padding(top = if (hasUndoToast) KanaSpacing.sm else KanaSpacing.none),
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
            Spacer(Modifier.height(KanaSpacing.smPlus))
            ReviewGradingBar(
                isRevealed = state.isRevealed,
                intervalLabels = state.intervalLabels,
                gradeActionSubtitles = resolvedSubs,
                correctBurstTrigger = correctBurstTrigger,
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
            onSelectDeck = { id -> showDeckPickerSheet = false; onSelectDeck(id) },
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
        mapOf(SrsGrade.AGAIN to "Reset", SrsGrade.HARD to "Hold", SrsGrade.GOOD to if (isLast) "Graduate" else "Step 2", SrsGrade.EASY to "Graduate")
    }
    else -> mapOf(SrsGrade.AGAIN to "Relearn", SrsGrade.HARD to "Closer", SrsGrade.GOOD to "Target", SrsGrade.EASY to "Boost")
}
