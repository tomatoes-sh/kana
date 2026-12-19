package app.kana.learn.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.ReviewUiState
import app.kana.learn.ui.art.AnimalMood
import app.kana.learn.ui.art.MarkerAnimal
import app.kana.learn.ui.art.MarkerAnimalRig
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.concentricRadius
import app.kana.learn.ui.components.staggeredSpringReveal
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.RollingNumberText
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.tabular
import java.text.NumberFormat
import java.util.Locale

@Composable
internal fun AnkiQueueSummaryCard(
    reviewState: ReviewUiState,
    onOpenReview: () -> Unit,
    onOpenCoreDeck: () -> Unit = onOpenReview,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val outerRadius = 20.dp
    val innerRadius = concentricRadius(outerRadius, 12.dp)

    val activeDeck = reviewState.decks.firstOrNull { it.id == reviewState.activeDeckId } ?: reviewState.decks.firstOrNull()
    val coreDeck = reviewState.decks.firstOrNull { it.id == "core2k6k" }
    val hasTriplet = reviewState.newCount > 0 || reviewState.learningCount > 0 || reviewState.reviewCount > 0
    val newCount = if (hasTriplet) reviewState.newCount else activeDeck?.newCount ?: 0
    val learnCount = if (hasTriplet) reviewState.learningCount else activeDeck?.learningCount ?: 0
    val dueCount = if (hasTriplet) {
        reviewState.reviewCount
    } else {
        val deckReview = activeDeck?.reviewDueCount ?: 0
        if (deckReview > 0) deckReview else ((activeDeck?.dueCount ?: reviewState.dueRemaining) - newCount - learnCount).coerceAtLeast(0)
    }
    val totalQueue = newCount + learnCount + dueCount
    val deckTitle = activeDeck?.title ?: "All decks"
    val coreTotalText = remember(coreDeck?.totalCount) {
        NumberFormat.getIntegerInstance(Locale.US).format(coreDeck?.totalCount ?: 5999)
    }

    val reviewInteraction = remember { MutableInteractionSource() }
    val reviewPressed by reviewInteraction.collectIsPressedAsState()
    val coreInteraction = remember { MutableInteractionSource() }
    val corePressed by coreInteraction.collectIsPressedAsState()

    StudyPlate(
        modifier = Modifier.fillMaxWidth().staggeredSpringReveal(index = 1, key = "home_anki_queue"),
        elevated = false,
        borderColor = Color.Transparent,
        cornerRadius = outerRadius,
        contentPadding = PaddingValues(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AdaptiveAccessibilityRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalSpacing = 12.dp,
                verticalSpacing = 8.dp,
                leadingContent = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Review queue", color = palette.inkPrimary, style = KanaType.headline, modifier = Modifier.semantics { heading() })
                        Text(
                            text = if (totalQueue > 0) deckTitle else "$deckTitle · Caught up",
                            color = palette.inkSecondary,
                            style = KanaType.subhead.copy(fontSize = 14.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                trailingContent = {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 88.dp, minHeight = 48.dp)
                            .iosPressScale(pressed = reviewPressed, reduceMotion = reduceMotion)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (totalQueue > 0) palette.vermilion else palette.elevatedL2)
                            .clickable(interactionSource = reviewInteraction, indication = null, role = Role.Button, onClick = onOpenReview)
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Review", color = if (totalQueue > 0) Color.White else palette.inkPrimary, style = KanaType.subhead.copy(fontWeight = FontWeight.Bold))
                    }
                },
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AnkiCounterTile(newCount, "New", palette.ankiNewBlue, palette.ankiNewBlueSoft, innerRadius, Modifier.weight(1f))
                AnkiCounterTile(learnCount, "Learn", palette.ankiLearnRed, palette.ankiLearnRedSoft, innerRadius, Modifier.weight(1f))
                AnkiCounterTile(dueCount, "Due", palette.ankiReviewGreen, palette.ankiReviewGreenSoft, innerRadius, Modifier.weight(1f))
            }

            if (totalQueue == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(innerRadius)).background(palette.elevatedL2).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MarkerAnimalRig(MarkerAnimal.SHIBA, mood = AnimalMood.SLEEPING, size = 34.dp, contentDescription = "All caught up")
                    Text("Zero overdue cards right now.", color = palette.inkSecondary, style = KanaType.footnote)
                }
            }

            // One-tap Core 2k/6k shortcut row so the 5,999-card deck stays 1 tap away
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .iosPressScale(pressed = corePressed, reduceMotion = reduceMotion, pressedScale = 0.98f)
                    .clip(RoundedCornerShape(innerRadius))
                    .background(palette.elevatedL2)
                    .clickable(interactionSource = coreInteraction, indication = null, role = Role.Button, onClick = onOpenCoreDeck)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                KanaAssetImage(KanaAssets.FEAT_DECK_BOX, contentDescription = null, contentScale = ContentScale.Fit, cornerRadius = 6.dp, modifier = Modifier.size(28.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Core 2k/6k", color = palette.inkPrimary, style = KanaType.subhead.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                    Text("$coreTotalText vocab cards", color = palette.inkSecondary, style = KanaType.caption1.tabular(), maxLines = 1)
                }
                if ((coreDeck?.dueCount ?: 0) > 0) {
                    Text("${coreDeck?.dueCount} due", color = palette.vermilion, style = KanaType.footnote.tabular())
                }
                Icon(KanaIcons.ChevronRight, contentDescription = "Open Core 2k/6k deck", tint = palette.inkMuted, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun AnkiCounterTile(
    count: Int,
    label: String,
    accent: Color,
    surface: Color,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(surface)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        RollingNumberText(value = count, color = accent, style = KanaType.title2)
        Text(label, color = accent, style = KanaType.footnote.copy(fontWeight = FontWeight.Bold), maxLines = 1)
    }
}

@Composable
internal fun QuickPracticeShelf(
    leechCount: Int,
    onOpenKanjiLibrary: () -> Unit,
    onOpenGrammarLibrary: () -> Unit,
    onStartSpeedRound: () -> Unit,
    onStartLeechDrill: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Practice", color = palette.inkPrimary, style = KanaType.title3, modifier = Modifier.padding(start = 2.dp, top = 4.dp).semantics { heading() })

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PracticeBentoTile(KanaAssets.FEAT_KANJI_BLOCK, "Kanji", "Radicals & words", 2, onOpenKanjiLibrary, Modifier.weight(1f))
            PracticeBentoTile(KanaAssets.FEAT_GRAMMAR_BRIDGE, "Grammar", "Pattern guides", 3, onOpenGrammarLibrary, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PracticeBentoTile(KanaAssets.FEAT_SPEED_BELL, "60s Sprint", "Timed recall", 4, onStartSpeedRound, Modifier.weight(1f))
            PracticeBentoTile(
                KanaAssets.FEAT_LOOKALIKE_MIRROR,
                "Mix-ups",
                if (leechCount > 0) "$leechCount tricky" else "Twin contrast",
                5,
                onStartLeechDrill,
                Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PracticeBentoTile(
    drawableName: String,
    title: String,
    subtitle: String,
    revealIndex: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val outerRadius = 20.dp
    val emblemRadius = concentricRadius(outerRadius, 12.dp)

    StudyPlate(
        modifier = modifier
            .staggeredSpringReveal(index = revealIndex, key = "home_bento_$title")
            .iosPressScale(pressed = pressed, reduceMotion = reduceMotion)
            .defaultMinSize(minHeight = 104.dp)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        elevated = false,
        borderColor = Color.Transparent,
        cornerRadius = outerRadius,
        contentPadding = PaddingValues(12.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            KanaAssetImage(drawableName, contentDescription = null, contentScale = ContentScale.Fit, cornerRadius = emblemRadius, fallbackLabel = title.take(1), modifier = Modifier.size(40.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = palette.inkPrimary, style = KanaType.headline, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = palette.inkSecondary, style = KanaType.footnote.copy(fontWeight = FontWeight.Normal).tabular(), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
