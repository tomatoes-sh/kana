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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.CardFlag
import app.kana.learn.model.ReviewUiState
import app.kana.learn.model.SrsGrade
import app.kana.learn.ui.components.DraggableCardSwap
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily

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
    bottomDockPadding: PaddingValues = PaddingValues(bottom = 96.dp),
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    var slowMode by remember(slowAudioDefault) { mutableStateOf(slowAudioDefault) }
    val card = state.currentCard
    val activeDeck = state.decks.firstOrNull { it.id == state.activeDeckId }

    LaunchedEffect(card?.id, audioAutoPlay) {
        val wordKey = card?.wordAudio?.ifBlank { null }
        if (audioAutoPlay && wordKey != null) {
            onPlayAudio(wordKey, slowMode)
        }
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
            onSelectDeck = onSelectDeck,
            onOpenStats = onOpenStats,
            onUndo = onUndo,
            onToggleFurigana = onToggleFurigana,
            onToggleSlow = { slowMode = !slowMode },
            onBuryCard = onBuryCard,
            onSuspendCard = onSuspendCard,
            onSetFlag = onSetFlag,
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (card == null) {
            ReviewEmptyState(
                onOpenPath = onOpenPath,
                onStartSpeedRound = onStartSpeedRound,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        } else {
            DraggableCardSwap(
                cardKey = card.id,
                enabled = state.isRevealed,
                leftLabel = "Again",
                rightLabel = "Good",
                onSwipeLeft = { onGradeCard(SrsGrade.AGAIN) },
                onSwipeRight = { onGradeCard(SrsGrade.GOOD) },
                peekContent = state.nextPeekCard?.let { next ->
                    {
                        StudyPlate(
                            elevated = false,
                            cornerRadius = 26.dp,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = next.frontText,
                                    color = palette.inkMuted.copy(alpha = 0.36f),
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
                    onTapReveal = { if (!state.isRevealed) onRevealAnswer() },
                    onPlayWordAudio = { key -> onPlayAudio(key, slowMode) },
                    onPlaySentenceAudio = { key -> onPlayAudio(key, slowMode) },
                    onToggleSlow = { slowMode = !slowMode },
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            ReviewGradingBar(
                isRevealed = state.isRevealed,
                intervalLabels = state.intervalLabels,
                onRevealAnswer = onRevealAnswer,
                onGradeCard = onGradeCard,
            )
        }
    }

    if (state.showStatsSheet) {
        ReviewStatsSheet(
            stats = state.stats,
            deckTitle = activeDeck?.title ?: "All decks",
            onDismiss = onDismissStats,
        )
    }
}

@Composable
private fun ReviewGradingBar(
    isRevealed: Boolean,
    intervalLabels: Map<SrsGrade, String>,
    onRevealAnswer: () -> Unit,
    onGradeCard: (SrsGrade) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val tnum = TextStyle(fontFeatureSettings = "tnum")

    Box(
        modifier = Modifier.fillMaxWidth().height(64.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (!isRevealed) {
            SpringKeycap(
                onClick = onRevealAnswer,
                containerColor = palette.vermilion,
                contentColor = Color.White,
                borderColor = palette.vermilion,
                modifier = Modifier.fillMaxWidth().height(58.dp),
            ) {
                Text(
                    text = "Show answer",
                    color = Color.White,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val gradeSpecs = listOf(
                    Triple(SrsGrade.AGAIN, palette.vermilionSoft, palette.vermilion),
                    Triple(SrsGrade.HARD, palette.amberSoft, palette.amber),
                    Triple(SrsGrade.GOOD, palette.matchaSoft, palette.matcha),
                    Triple(SrsGrade.EASY, palette.indigoSoft, palette.indigo),
                )
                gradeSpecs.forEach { (grade, bg, fg) ->
                    SpringKeycap(
                        onClick = { onGradeCard(grade) },
                        containerColor = bg,
                        contentColor = fg,
                        borderColor = fg.copy(alpha = 0.42f),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).height(60.dp),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = grade.label,
                                color = fg,
                                fontFamily = ZenMaruFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                maxLines = 1,
                            )
                            Text(
                                text = intervalLabels[grade].orEmpty(),
                                color = fg.copy(alpha = 0.85f),
                                fontFamily = ZenMaruFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                style = tnum,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
