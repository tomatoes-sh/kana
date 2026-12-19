package app.kana.learn.ui.review

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.kana.learn.model.CardFlag
import app.kana.learn.model.ReviewUiState
import app.kana.learn.ui.art.AnimalMood
import app.kana.learn.ui.art.MarkerAnimal
import app.kana.learn.ui.art.MarkerAnimalRig
import app.kana.learn.ui.components.KanaSprings
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.glass.LiquidGlassHeaderPill
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.RollingNumberText
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.*
import kotlinx.coroutines.delay

@Composable
internal fun ReviewStudioHeader(
    state: ReviewUiState,
    activeDeckTitle: String,
    slowMode: Boolean,
    onOpenDeckPicker: () -> Unit,
    onOpenStats: () -> Unit,
    onUndo: () -> Unit,
    onToggleFurigana: () -> Unit,
    onToggleSlow: () -> Unit,
    onBuryCard: () -> Unit,
    onSuspendCard: () -> Unit,
    onSetFlag: (CardFlag) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    var showActionsMenu by remember { mutableStateOf(false) }
    val card = state.currentCard

    Row(
        modifier = Modifier.fillMaxWidth().height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            LiquidGlassHeaderPill(
                onClick = onOpenDeckPicker,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    text = activeDeckTitle,
                    color = palette.inkPrimary,
                    style = KanaType.subhead.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Icon(KanaIcons.ChevronDown, contentDescription = "Switch deck", tint = palette.inkSecondary, modifier = Modifier.size(16.dp))
            }
        }

        HeaderIconAction(KanaIcons.ChartBars, "Review stats", true, onOpenStats)
        HeaderIconAction(KanaIcons.Undo, "Undo last grade", state.canUndo, onUndo)

        Box {
            HeaderIconAction(KanaIcons.More, "Card actions", card != null) { showActionsMenu = true }
            DropdownMenu(expanded = showActionsMenu, onDismissRequest = { showActionsMenu = false }, containerColor = palette.studyPlateElevated) {
                DropdownMenuItem(
                    text = { Text(if (state.showFurigana) "Hide furigana" else "Show furigana", color = palette.inkPrimary, style = KanaType.subhead) },
                    onClick = { showActionsMenu = false; onToggleFurigana() },
                )
                DropdownMenuItem(
                    text = { Text(if (slowMode) "Normal speed (1.0x)" else "Slow audio (0.75x)", color = palette.inkPrimary, style = KanaType.subhead) },
                    onClick = { showActionsMenu = false; onToggleSlow() },
                )
                HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
                CardFlag.entries.forEach { flag ->
                    val active = card?.flag == flag.code
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(Modifier.size(10.dp).clip(CircleShape).background(flagTintColor(flag, palette)))
                                Text(
                                    text = if (flag == CardFlag.NONE) "Clear flag" else "Flag ${flag.label}",
                                    color = if (active) palette.vermilion else palette.inkPrimary,
                                    style = KanaType.subhead.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Normal),
                                )
                            }
                        },
                        onClick = { showActionsMenu = false; onSetFlag(flag) },
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
                DropdownMenuItem(
                    text = { Text("Bury until tomorrow", color = palette.inkPrimary, style = KanaType.subhead) },
                    onClick = { showActionsMenu = false; onBuryCard() },
                )
                HorizontalDivider(Modifier.padding(top = 4.dp), thickness = 0.5.dp, color = palette.divider)
                DropdownMenuItem(
                    text = { Text("Suspend card", color = palette.ankiLearnRed, style = KanaType.subhead.copy(fontWeight = FontWeight.Bold)) },
                    onClick = { showActionsMenu = false; onSuspendCard() },
                )
            }
        }
    }
}

@Composable
internal fun AnkiThreeCounterStrip(
    newCount: Int,
    learningCount: Int,
    reviewCount: Int,
    activeBucket: String,
    onOpenGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val guideInt = remember { MutableInteractionSource() }
    val guidePressed by guideInt.collectIsPressedAsState()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.studyPlate)
            .padding(start = 6.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AnkiBucketChip("New", newCount, palette.ankiNewBlue, palette.ankiNewBlueSoft, activeBucket == "new", Modifier.weight(1f))
        AnkiBucketChip("Learn", learningCount, palette.ankiLearnRed, palette.ankiLearnRedSoft, activeBucket == "learning", Modifier.weight(1f))
        AnkiBucketChip("Due", reviewCount, palette.ankiReviewGreen, palette.ankiReviewGreenSoft, activeBucket == "review", Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(48.dp)
                .iosPressScale(pressed = guidePressed)
                .clip(CircleShape)
                .background(palette.canvasAlt)
                .clickable(interactionSource = guideInt, indication = null, role = Role.Button, onClick = onOpenGuide)
                .semantics { contentDescription = "How Anki scheduling works" },
            contentAlignment = Alignment.Center,
        ) {
            Text("?", color = palette.inkSecondary, style = KanaType.headline)
        }
    }
}

@Composable
private fun AnkiBucketChip(
    label: String,
    count: Int,
    accentColor: Color,
    softColor: Color,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val pillBg by animateColorAsState(if (active) softColor else Color.Transparent, KanaSprings.snappyOrFade(reduceMotion), label = "bucketBg")
    val underlineW by animateDpAsState(if (active) 28.dp else 0.dp, KanaSprings.snappyOrFade(reduceMotion), label = "bucketLine")

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(pillBg)
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .semantics { contentDescription = "$label queue: $count" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(label, color = if (active) accentColor else palette.inkSecondary, style = KanaType.caption1.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium), maxLines = 1)
            RollingNumberText(value = count, color = accentColor, style = KanaType.subhead.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold))
        }
        Box(Modifier.width(underlineW).height(2.5.dp).clip(CircleShape).background(accentColor))
    }
}

@Composable
private fun HeaderIconAction(icon: ImageVector, contentDescription: String, enabled: Boolean, onClick: () -> Unit) {
    val palette = KanaThemeTokens.palette
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = Modifier
            .size(48.dp)
            .iosPressScale(pressed = pressed && enabled)
            .clip(CircleShape)
            .background(palette.studyPlate)
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = if (enabled) palette.inkPrimary else palette.inkMuted.copy(alpha = 0.42f), modifier = Modifier.size(20.dp))
    }
}

@Composable
internal fun ReviewLearningCooldownState(
    readyAtMs: Long,
    pendingCount: Int,
    onStudyAheadNow: () -> Unit,
    onOpenPath: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    var nowMs by remember(readyAtMs) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(readyAtMs) {
        while (true) {
            nowMs = System.currentTimeMillis()
            if (nowMs >= readyAtMs) break
            delay(1000L)
        }
    }
    val sec = ((readyAtMs - nowMs).coerceAtLeast(0L) / 1000L).toInt()
    val countdown = "${sec / 60}:${(sec % 60).toString().padStart(2, '0')}"
    val cardWord = if (pendingCount == 1) "card" else "cards"

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        StudyPlate(elevated = false, cornerRadius = 24.dp, contentPadding = PaddingValues(22.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MarkerAnimalRig(MarkerAnimal.TANUKI, mood = AnimalMood.IDLE, size = 104.dp, contentDescription = "Tanuki waiting between review steps")
                Box(Modifier.clip(CircleShape).background(palette.ankiLearnRedSoft).padding(horizontal = 14.dp, vertical = 7.dp)) {
                    Text("$pendingCount learning $cardWord cooling down · $countdown", color = palette.ankiLearnRed, style = KanaType.subhead.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold).tabular())
                }
                Text("Spacing strengthens recall", color = palette.inkPrimary, style = KanaType.title2, textAlign = TextAlign.Center)
                Text("Anki pauses briefly before repeating a learning card so you retrieve it from real memory.", color = palette.inkSecondary, style = KanaType.subhead, textAlign = TextAlign.Center)
                ReviewPillButton("Study ahead now", palette.vermilion, Color.White, onStudyAheadNow, Modifier.fillMaxWidth().height(52.dp))
                ReviewPillButton("Open Path", palette.canvasAlt, palette.inkPrimary, onOpenPath, Modifier.fillMaxWidth().height(50.dp))
            }
        }
    }
}

@Composable
internal fun ReviewEmptyState(
    isEmptyDeck: Boolean,
    reviewsToday: Int,
    deckTitle: String,
    onOpenPath: () -> Unit,
    onStartSpeedRound: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        StudyPlate(elevated = false, cornerRadius = 24.dp, contentPadding = PaddingValues(22.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (isEmptyDeck) {
                    MarkerAnimalRig(MarkerAnimal.TANUKI, mood = AnimalMood.THINKING, size = 124.dp, contentDescription = "Curious Tanuki waiting for study cards")
                } else {
                    MarkerAnimalRig(MarkerAnimal.SHIBA, mood = AnimalMood.SLEEPING, size = 136.dp, contentDescription = "Sleeping Shiba Inu resting after clearing reviews")
                }
                if (!isEmptyDeck && reviewsToday > 0) {
                    Row(Modifier.clip(CircleShape).background(palette.ankiReviewGreenSoft).padding(horizontal = 12.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        RollingNumberText(value = reviewsToday, color = palette.ankiReviewGreen, style = KanaType.footnote, suffix = " reviewed today")
                    }
                }
                Text(if (isEmptyDeck) "No cards in $deckTitle yet" else "Reviews clear for today", color = palette.inkPrimary, style = KanaType.title2, textAlign = TextAlign.Center)
                Text(
                    text = if (isEmptyDeck) "Finish a unit on Path or import an .apkg deck in Settings to fill this queue."
                    else "All scheduled FSRS-5 cards are resting. Next reviews surface right before memory fades.",
                    color = palette.inkSecondary,
                    style = KanaType.subhead,
                    textAlign = TextAlign.Center,
                )
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!isEmptyDeck) ReviewPillButton("60s Sprint", palette.canvasAlt, palette.inkPrimary, onStartSpeedRound, Modifier.weight(1f).height(52.dp))
                    ReviewPillButton("Open Path", palette.vermilion, Color.White, onOpenPath, Modifier.weight(1f).height(52.dp))
                }
            }
        }
    }
}

@Composable
private fun ReviewPillButton(label: String, bg: Color, fg: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = modifier
            .iosPressScale(pressed = pressed)
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = fg, style = KanaType.headline)
    }
}
