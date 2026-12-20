package app.kana.learn.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import app.kana.learn.model.ReviewUiState
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.components.staggeredSpringReveal
import app.kana.learn.ui.icons.CandyEmblem
import app.kana.learn.ui.icons.CandyEmblemKind
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.CastMember
import app.kana.learn.ui.lottie.CastReaction
import app.kana.learn.ui.lottie.CastStageView
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.motion.RollingNumberText
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaMotion
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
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
    val reduceMotion = rememberEffectiveReduceMotion()
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    val outerRadius = KanaRadii.card
    val cardPadding = KanaSpacing.md
    val innerRadius = KanaRadii.concentric(outerRadius, cardPadding)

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

    val coreInteraction = remember { MutableInteractionSource() }
    val corePressed by coreInteraction.collectIsPressedAsState()

    StudyPlate(
        modifier = Modifier
            .fillMaxWidth()
            .staggeredSpringReveal(index = 1, key = "home_anki_queue"),
        elevated = false,
        borderColor = Color.Transparent,
        cornerRadius = outerRadius,
        contentPadding = PaddingValues(cardPadding),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus)) {
            AdaptiveAccessibilityRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalSpacing = KanaSpacing.md,
                verticalSpacing = KanaSpacing.sm,
                leadingContent = {
                    Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
                        Text(
                            text = "Review queue",
                            color = palette.inkPrimary,
                            style = KanaType.headline,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            text = if (totalQueue > 0) deckTitle else "$deckTitle · Caught up",
                            color = palette.inkSecondary,
                            style = KanaType.footnote,
                            maxLines = if (isAx) Int.MAX_VALUE else 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                trailingContent = {
                    // Tonal secondary action so HomeScreen keeps strictly 1 filled primary CTA (A07), concentric (20 - 12 = 8dp)
                    TactileBevelTextButton(
                        text = "Review",
                        tone = KanaButtonTone.SURFACE_ELEVATED,
                        onClick = onOpenReview,
                        lipDepth = KanaSpacing.bevelLipKeycap,
                        cornerRadius = innerRadius,
                        modifier = Modifier.width(KanaSpacing.darumaCardWidth),
                    )
                },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
            ) {
                AnkiCounterTile(newCount, "New", palette.ankiNewBlue, palette.ankiNewBlueSoft, innerRadius, Modifier.weight(1f))
                AnkiCounterTile(learnCount, "Learn", palette.ankiLearnRed, palette.ankiLearnRedSoft, innerRadius, Modifier.weight(1f))
                AnkiCounterTile(dueCount, "Due", palette.ankiReviewGreen, palette.ankiReviewGreenSoft, innerRadius, Modifier.weight(1f))
            }

            if (totalQueue == 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(innerRadius))
                        .background(palette.elevatedL2)
                        .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
                ) {
                    CastStageView(
                        member = CastMember.HACHI,
                        reaction = CastReaction.IDLE,
                        decorative = true,
                        modifier = Modifier.size(KanaSpacing.emblemInlineSize),
                    )
                    Text(
                        text = "Reviews clear for today.",
                        color = palette.inkSecondary,
                        style = KanaType.footnote,
                    )
                }
            }

            // One-tap Core 2k/6k shortcut row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = KanaSpacing.minTouchTarget)
                    .iosPressScale(pressed = corePressed, reduceMotion = reduceMotion, pressedScale = KanaMotion.SCALE_PRESS_CARD)
                    .clip(RoundedCornerShape(innerRadius))
                    .background(palette.elevatedL2)
                    .clickable(interactionSource = coreInteraction, indication = null, role = Role.Button, onClick = onOpenCoreDeck)
                    .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.smPlus),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
            ) {
                CandyEmblem(kind = CandyEmblemKind.DECK_BOX, size = KanaSpacing.section)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Core 2k/6k",
                        color = palette.inkPrimary,
                        style = KanaType.headline,
                        maxLines = if (isAx) Int.MAX_VALUE else 1,
                    )
                    Text(
                        text = "$coreTotalText vocab cards",
                        color = palette.inkSecondary,
                        style = KanaType.caption1.tabular(),
                        maxLines = if (isAx) Int.MAX_VALUE else 1,
                    )
                }
                if ((coreDeck?.dueCount ?: 0) > 0) {
                    Text(
                        text = "${coreDeck?.dueCount} due",
                        color = palette.brandInk,
                        style = KanaType.footnote.tabular(),
                    )
                }
                Icon(
                    imageVector = KanaIcons.ChevronRight,
                    contentDescription = "Open Core 2k/6k deck",
                    tint = palette.inkMuted,
                    modifier = Modifier.size(KanaSpacing.iconSm),
                )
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
            .padding(horizontal = KanaSpacing.smPlus, vertical = KanaSpacing.sm)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs),
    ) {
        RollingNumberText(value = count, color = accent, style = KanaType.title2)
        val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
        Text(
            text = label,
            color = accent,
            style = KanaType.footnote.copy(fontWeight = FontWeight.Bold),
            maxLines = if (isAx) Int.MAX_VALUE else 1,
        )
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
    Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.md)) {
        Text(
            text = "Practice",
            color = palette.inkPrimary,
            style = KanaType.title3,
            modifier = Modifier
                .padding(start = KanaSpacing.xxs, top = KanaSpacing.xs)
                .semantics { heading() },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md),
        ) {
            PracticeBentoTile(CandyEmblemKind.KANJI_BLOCK, "Kanji", "Radicals & words", 2, onOpenKanjiLibrary, Modifier.weight(1f))
            PracticeBentoTile(CandyEmblemKind.GRAMMAR_BRIDGE, "Grammar", "Pattern guides", 3, onOpenGrammarLibrary, Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md),
        ) {
            PracticeBentoTile(CandyEmblemKind.SPEED_BELL, "60s sprint", "Timed recall", 4, onStartSpeedRound, Modifier.weight(1f))
            PracticeBentoTile(
                CandyEmblemKind.LOOKALIKE_MIRROR,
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
    emblem: CandyEmblemKind,
    title: String,
    subtitle: String,
    revealIndex: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val outerRadius = KanaRadii.card
    val tilePadding = KanaSpacing.md
    val emblemBoxRadius = KanaRadii.concentric(outerRadius, tilePadding)

    StudyPlate(
        modifier = modifier
            .staggeredSpringReveal(index = revealIndex, key = "home_bento_$title")
            .iosPressScale(pressed = pressed, reduceMotion = reduceMotion)
            .defaultMinSize(minHeight = KanaSpacing.bentoMinHeight)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        elevated = false,
        borderColor = Color.Transparent,
        cornerRadius = outerRadius,
        contentPadding = PaddingValues(tilePadding),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
        ) {
            Box(
                modifier = Modifier
                    .size(KanaSpacing.emblemTileSize)
                    .clip(RoundedCornerShape(emblemBoxRadius))
                    .background(palette.elevatedL2),
                contentAlignment = Alignment.Center,
            ) {
                CandyEmblem(kind = emblem, size = KanaSpacing.section)
            }
            Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
                Text(
                    text = title,
                    color = palette.inkPrimary,
                    style = KanaType.headline,
                    maxLines = if (isAx) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    color = palette.inkSecondary,
                    style = KanaType.footnote.copy(fontWeight = FontWeight.Normal).tabular(),
                    maxLines = if (isAx) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
