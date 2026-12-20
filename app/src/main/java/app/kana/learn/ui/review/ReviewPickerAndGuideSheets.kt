package app.kana.learn.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import app.kana.learn.model.DeckSummary
import app.kana.learn.ui.components.InsetGroupedSection
import app.kana.learn.ui.components.IosSheetGrabber
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.tabular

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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = palette.canvas,
        contentColor = palette.inkPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KanaSpacing.lg)
                .padding(bottom = KanaSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.lg),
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
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    val glyphRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)

    InsetGroupedSection(header = header, cornerRadius = KanaRadii.card) {
        items.forEachIndexed { idx, deck ->
            val selected = deck.id == activeDeckId
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val reviewBucket = if (deck.newCount + deck.learningCount + deck.reviewDueCount == 0 && deck.dueCount > 0) deck.dueCount else deck.reviewDueCount
            val countLabel = if (deck.totalCount == 1) "1 card" else "${deck.totalCount} cards"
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = KanaSpacing.hairlineTextInset)
                        .padding(start = KanaSpacing.md, end = KanaSpacing.lg, top = KanaSpacing.smPlus, bottom = KanaSpacing.smPlus),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
                ) {
                    Box(
                        modifier = Modifier
                            .size(KanaSpacing.searchIconBox)
                            .clip(RoundedCornerShape(glyphRadius))
                            .background(if (selected) palette.brandSoft else palette.canvasAlt),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(glyph, color = if (selected) palette.brandInk else palette.inkPrimary, style = KanaType.footnote.copy(fontWeight = FontWeight.Bold))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
                        Text(
                            text = deck.title,
                            color = if (selected) palette.brandInk else palette.inkPrimary,
                            style = KanaType.body.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                            maxLines = if (isAx) Int.MAX_VALUE else 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(countLabel, color = palette.inkSecondary, style = KanaType.caption1.tabular())
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                        Text("${deck.newCount}", color = palette.ankiNewBlue, style = KanaType.footnote.tabular())
                        Text("${deck.learningCount}", color = palette.ankiLearnRed, style = KanaType.footnote.tabular())
                        Text("$reviewBucket", color = palette.ankiReviewGreen, style = KanaType.footnote.tabular())
                        if (selected) {
                            Icon(KanaIcons.Check, "Selected deck", tint = palette.brandInk, modifier = Modifier.size(KanaSpacing.iconSm))
                        }
                    }
                }
                if (idx < items.lastIndex) {
                    HorizontalDivider(Modifier.padding(start = KanaSpacing.hairlineTextInset), thickness = KanaSpacing.hairline, color = palette.divider)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AnkiSchedulingGuideSheet(onDismiss: () -> Unit) {
    val palette = KanaThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = palette.canvas,
        contentColor = palette.inkPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KanaSpacing.lg)
                .padding(bottom = KanaSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
        ) {
            IosSheetGrabber()
            ReviewSheetHeader("How Anki scheduling works", "FSRS-5 spaced repetition with intraday learning steps", "Close guide", onDismiss)
            InsetGroupedSection(
                header = "The 3 queue counters",
                footer = "Cards move from New to Learning (1m, 10m), then Due (days), and Relearning after a miss.",
                cornerRadius = KanaRadii.card,
            ) {
                GuideRow("New", palette.ankiNewBlue, palette.ankiNewBlueSoft, "Unseen cards capped daily so your queue stays calm.", true)
                GuideRow("Learn", palette.ankiLearnRed, palette.ankiLearnRedSoft, "Short intraday steps (1m, 10m) for new or recently missed cards.", true)
                GuideRow("Due", palette.ankiReviewGreen, palette.ankiReviewGreenSoft, "Graduated cards scheduled days or weeks out at 90% recall.", false)
            }
            InsetGroupedSection(header = "What each grade button does", cornerRadius = KanaRadii.card) {
                GuideRow("Again", palette.ankiLearnRed, palette.ankiLearnRedSoft, "Resets to Step 1 (1m) or sends a review card to Relearning.", true)
                GuideRow("Hard", palette.amber, palette.amberSoft, "Holds the current learning step (6m) or brings the next review closer.", true)
                GuideRow("Good", palette.ankiReviewGreen, palette.ankiReviewGreenSoft, "Advances to Step 2 (10m), graduates, or targets 90% recall.", true)
                GuideRow("Easy", palette.ankiNewBlue, palette.ankiNewBlueSoft, "Graduates immediately (4d) or boosts your next review interval.", false)
            }
        }
    }
}

@Composable
private fun GuideRow(pill: String, accent: Color, soft: Color, body: String, showDivider: Boolean) {
    val palette = KanaThemeTokens.palette
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md),
            verticalAlignment = Alignment.Top,
        ) {
            Box(Modifier.clip(CircleShape).background(soft).padding(horizontal = KanaSpacing.smPlus, vertical = KanaSpacing.xs)) {
                Text(pill, color = accent, style = KanaType.footnote.copy(fontWeight = FontWeight.Bold))
            }
            Text(body, color = palette.inkSecondary, style = KanaType.subhead, modifier = Modifier.weight(1f))
        }
        if (showDivider) {
            HorizontalDivider(Modifier.padding(start = KanaSpacing.lg), thickness = KanaSpacing.hairline, color = palette.divider)
        }
    }
}
