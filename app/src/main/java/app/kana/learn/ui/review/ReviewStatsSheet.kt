package app.kana.learn.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.kana.learn.model.DeckSummary
import app.kana.learn.model.ReviewStatsSummary
import app.kana.learn.ui.components.*
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.RollingNumberText
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewStatsSheet(stats: ReviewStatsSummary, deckTitle: String, onDismiss: () -> Unit) {
    val palette = KanaThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, dragHandle = null, containerColor = palette.canvas, contentColor = palette.inkPrimary) {
        ReviewStatsContent(stats = stats, deckTitle = deckTitle, onDismiss = onDismiss)
    }
}

@Composable
internal fun ReviewStatsContent(
    stats: ReviewStatsSummary,
    deckTitle: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val totalCards = (stats.newCount + stats.learningCount + stats.youngCount + stats.matureCount).coerceAtLeast(1)
    val matureRatio = stats.matureCount.toFloat() / totalCards.toFloat()
    val retentionRatio = (stats.retentionPct ?: 0) / 100f

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        IosSheetGrabber()
        ReviewSheetHeader("Review stats", deckTitle, "Close stats", onDismiss)

        StudyPlate(elevated = false, cornerRadius = 20.dp) {
            AdaptiveAccessibilityRow(
                horizontalSpacing = 16.dp,
                verticalSpacing = 12.dp,
                leadingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        MasteryRing(
                            progress = if (stats.retentionPct != null) retentionRatio else matureRatio,
                            secondaryProgress = matureRatio,
                            size = 84.dp,
                            strokeWidth = 7.dp,
                            accentColor = palette.vermilion,
                            centerLabel = stats.retentionPct?.let { "$it%" } ?: "N/A",
                            centerSubLabel = "retention",
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                StatReadout("Reviewed today", stats.reviewsToday, palette.inkPrimary)
                                StatReadout("Mature (21d+)", stats.matureCount, palette.ankiReviewGreen)
                            }
                            Text(
                                text = if (stats.retentionPct == null) "True retention appears after 5+ logged reviews."
                                else "FSRS-5 recall rate across recent review cards.",
                                color = palette.inkSecondary,
                                style = KanaType.footnote.copy(fontWeight = FontWeight.Normal),
                            )
                            Text("Outer: retention · Inner: mature share", color = palette.inkMuted, style = KanaType.caption1)
                        }
                    }
                },
                trailingContent = {},
            )
        }

        StudyPlate(elevated = false, cornerRadius = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val realTotal = stats.newCount + stats.learningCount + stats.youngCount + stats.matureCount
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Card stages", color = palette.inkPrimary, style = KanaType.headline)
                    Text("$realTotal cards", color = palette.inkSecondary, style = KanaType.footnote.tabular())
                }
                Row(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(palette.wakeUnlit), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    listOf(
                        stats.newCount to palette.ankiNewBlue,
                        stats.learningCount to palette.ankiLearnRed,
                        stats.youngCount to palette.amber,
                        stats.matureCount to palette.ankiReviewGreen,
                    ).forEach { (count, color) ->
                        if (count > 0) Box(Modifier.weight(count.toFloat()).height(10.dp).background(color))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    StageCountPill("New", stats.newCount, palette.ankiNewBlue)
                    StageCountPill("Learn", stats.learningCount, palette.ankiLearnRed)
                    StageCountPill("Young", stats.youngCount, palette.amber)
                    StageCountPill("Mature", stats.matureCount, palette.ankiReviewGreen)
                }
            }
        }

        StudyPlate(elevated = false, cornerRadius = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("This week", color = palette.inkPrimary, style = KanaType.headline)
                    Text("Goal: 10/day", color = palette.inkSecondary, style = KanaType.footnote.tabular())
                }
                WeeklyHabitPebbles(days = stats.weeklyActivity)
            }
        }

        StudyPlate(elevated = false, cornerRadius = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Next 14 days", color = palette.inkPrimary, style = KanaType.headline)
                    Text("${stats.forecast14Days.sum()} scheduled", color = palette.inkSecondary, style = KanaType.footnote.tabular())
                }
                if (stats.forecast14Days.all { it == 0 }) {
                    Text("Finish a few reviews to see your 14-day FSRS schedule.", color = palette.inkSecondary, style = KanaType.subhead)
                } else {
                    FsrsForecastChart(counts = stats.forecast14Days)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReviewDeckPickerSheet(
    decks: List<DeckSummary>,
    activeDeckId: String,
    onSelectDeck: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val trackDecks = remember(decks) { decks.filter { it.id == "kana" || it.id.startsWith("jlpt_") } }
    val coreAndAll = remember(decks) { decks.filter { it.id == "core2k6k" || it.id == "all" } }
    val customDecks = remember(decks) { decks.filter { it.isCustom } }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, dragHandle = null, containerColor = palette.canvas, contentColor = palette.inkPrimary) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            IosSheetGrabber()
            ReviewSheetHeader("Review decks", "Synced track decks · New / Learn / Due", "Close deck picker", onDismiss)
            if (trackDecks.isNotEmpty()) DeckPickerGroup("Synced track decks", trackDecks, activeDeckId, onSelectDeck)
            if (coreAndAll.isNotEmpty()) DeckPickerGroup("Core & combined", coreAndAll, activeDeckId, onSelectDeck)
            if (customDecks.isNotEmpty()) DeckPickerGroup("Imported .apkg decks", customDecks, activeDeckId, onSelectDeck)
        }
    }
}

@Composable
private fun DeckPickerGroup(header: String, items: List<DeckSummary>, activeDeckId: String, onSelectDeck: (String) -> Unit) {
    val palette = KanaThemeTokens.palette
    InsetGroupedSection(header = header) {
        items.forEachIndexed { idx, deck ->
            val selected = deck.id == activeDeckId
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val reviewBucket = if (deck.newCount + deck.learningCount + deck.reviewDueCount == 0 && deck.dueCount > 0) deck.dueCount else deck.reviewDueCount
            val glyph = when {
                deck.id == "kana" -> "あ"
                deck.id.startsWith("jlpt_") -> deck.id.removePrefix("jlpt_").uppercase().take(2)
                deck.id == "core2k6k" -> "6k"
                deck.isCustom -> "AP"
                else -> "全"
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .iosPressScale(pressed = pressed)
                    .clickable(interactionSource = interaction, indication = null, role = Role.Button) { onSelectDeck(deck.id) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).padding(start = 12.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(if (selected) palette.vermilionSoft else palette.canvasAlt), contentAlignment = Alignment.Center) {
                        Text(glyph, color = if (selected) palette.vermilion else palette.inkPrimary, style = KanaType.footnote.copy(fontWeight = FontWeight.Bold))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(deck.title, color = if (selected) palette.vermilion else palette.inkPrimary, style = KanaType.body.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${deck.totalCount} cards", color = palette.inkSecondary, style = KanaType.caption1.tabular())
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${deck.newCount}", color = palette.ankiNewBlue, style = KanaType.footnote.tabular())
                        Text("${deck.learningCount}", color = palette.ankiLearnRed, style = KanaType.footnote.tabular())
                        Text("$reviewBucket", color = palette.ankiReviewGreen, style = KanaType.footnote.tabular())
                        if (selected) Icon(KanaIcons.Check, contentDescription = "Selected deck", tint = palette.vermilion, modifier = Modifier.size(16.dp))
                    }
                }
                if (idx < items.lastIndex) HorizontalDivider(Modifier.padding(start = 56.dp), thickness = 0.5.dp, color = palette.divider)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AnkiSchedulingGuideSheet(onDismiss: () -> Unit) {
    val palette = KanaThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, dragHandle = null, containerColor = palette.canvas, contentColor = palette.inkPrimary) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            IosSheetGrabber()
            ReviewSheetHeader("How Anki scheduling works", "FSRS-5 spaced repetition with intraday learning steps", "Close guide", onDismiss)
            InsetGroupedSection(header = "The 3 queue counters", footer = "Cards move from New to Learning (1m, 10m), then Due (days), and Relearning after a miss.") {
                GuideRow("New", palette.ankiNewBlue, palette.ankiNewBlueSoft, "Unseen cards capped daily so your queue stays calm.", true)
                GuideRow("Learn", palette.ankiLearnRed, palette.ankiLearnRedSoft, "Short intraday steps (1m, 10m) for new or recently missed cards.", true)
                GuideRow("Due", palette.ankiReviewGreen, palette.ankiReviewGreenSoft, "Graduated cards scheduled days or weeks out at 90% recall.", false)
            }
            InsetGroupedSection(header = "What each grade button does") {
                GuideRow("Again", palette.ankiLearnRed, palette.ankiLearnRedSoft, "Resets to Step 1 (1m) or sends a review card to Relearning.", true)
                GuideRow("Hard", palette.amber, palette.amberSoft, "Holds the current learning step (6m) or brings the next review closer.", true)
                GuideRow("Good", palette.ankiReviewGreen, palette.ankiReviewGreenSoft, "Advances to Step 2 (10m), graduates, or targets 90% recall.", true)
                GuideRow("Easy", palette.ankiNewBlue, palette.ankiNewBlueSoft, "Graduates immediately (4d) or boosts your next review interval.", false)
            }
        }
    }
}

@Composable
private fun ReviewSheetHeader(title: String, subtitle: String, closeDescription: String, onDismiss: () -> Unit) {
    val palette = KanaThemeTokens.palette
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = palette.inkPrimary, style = KanaType.title2)
            Text(subtitle, color = palette.inkSecondary, style = KanaType.footnote)
        }
        Box(
            modifier = Modifier.size(48.dp).iosPressScale(pressed = pressed).clip(CircleShape).background(palette.studyPlate)
                .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Icon(KanaIcons.Close, contentDescription = closeDescription, tint = palette.inkPrimary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun GuideRow(pill: String, accent: Color, soft: Color, body: String, showDivider: Boolean) {
    val palette = KanaThemeTokens.palette
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.clip(CircleShape).background(soft).padding(horizontal = 10.dp, vertical = 4.dp)) {
                Text(pill, color = accent, style = KanaType.footnote.copy(fontWeight = FontWeight.Bold))
            }
            Text(body, color = palette.inkSecondary, style = KanaType.subhead, modifier = Modifier.weight(1f))
        }
        if (showDivider) HorizontalDivider(Modifier.padding(start = 16.dp), thickness = 0.5.dp, color = palette.divider)
    }
}

@Composable
private fun StatReadout(label: String, value: Int, color: Color) {
    val palette = KanaThemeTokens.palette
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = palette.inkSecondary, style = KanaType.caption1)
        RollingNumberText(value = value, color = color, style = KanaType.title2.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Black))
    }
}

@Composable
private fun StageCountPill(label: String, count: Int, dotColor: Color) {
    val palette = KanaThemeTokens.palette
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(dotColor))
            Text(count.toString(), color = palette.inkPrimary, style = KanaType.subhead.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold).tabular())
        }
        Text(label, color = palette.inkSecondary, style = KanaType.caption1)
    }
}
