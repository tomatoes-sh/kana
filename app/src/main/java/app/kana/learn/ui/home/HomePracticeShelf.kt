package app.kana.learn.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.KanaSprings
import app.kana.learn.ui.components.RollingCounterText
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.concentricRadius
import app.kana.learn.ui.components.staggeredSpringReveal
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.tabular

@Composable
internal fun AnkiQueueSummaryCard(
    reviewState: ReviewUiState,
    onOpenReview: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val outerRadius = 22.dp
    val counterRadius = concentricRadius(outerRadius, 10.dp)

    val activeDeck = reviewState.decks.firstOrNull { it.id == reviewState.activeDeckId }
        ?: reviewState.decks.firstOrNull()
    val hasExplicitTriplet = reviewState.newCount > 0 ||
        reviewState.learningCount > 0 ||
        reviewState.reviewCount > 0

    val newCount = if (hasExplicitTriplet) {
        reviewState.newCount
    } else {
        activeDeck?.newCount ?: 0
    }
    val learnCount = if (hasExplicitTriplet) {
        reviewState.learningCount
    } else {
        activeDeck?.learningCount ?: 0
    }
    val dueCount = if (hasExplicitTriplet) {
        reviewState.reviewCount
    } else {
        val deckReview = activeDeck?.reviewDueCount ?: 0
        if (deckReview > 0) {
            deckReview
        } else {
            ((activeDeck?.dueCount ?: reviewState.dueRemaining) - newCount - learnCount).coerceAtLeast(0)
        }
    }
    val totalQueue = newCount + learnCount + dueCount
    val deckTitle = activeDeck?.title ?: "All decks"

    StudyPlate(
        modifier = Modifier
            .fillMaxWidth()
            .staggeredSpringReveal(index = 1, key = "home_anki_queue"),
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
                        Text(
                            text = "Review queue",
                            color = palette.inkPrimary,
                            style = KanaType.headline,
                            modifier = Modifier.semantics { heading() },
                        )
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
                    SpringKeycap(
                        onClick = onOpenReview,
                        containerColor = if (totalQueue > 0) palette.vermilion else palette.canvasAlt,
                        contentColor = if (totalQueue > 0) Color.White else palette.inkPrimary,
                        borderColor = Color.Transparent,
                        cornerRadius = 999.dp,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        modifier = Modifier.defaultMinSize(minWidth = 88.dp, minHeight = 48.dp),
                    ) {
                        Text(
                            text = "Review",
                            color = if (totalQueue > 0) Color.White else palette.inkPrimary,
                            style = KanaType.subhead.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                },
            )

            // Live Anki 3-counter strip: Blue New, Red Learn, Green Due (Differentiate Without Color)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AnkiCounterTile(
                    count = newCount,
                    label = "New",
                    accent = palette.ankiNewBlue,
                    surface = palette.ankiNewBlueSoft,
                    cornerRadius = counterRadius,
                    modifier = Modifier.weight(1f),
                )
                AnkiCounterTile(
                    count = learnCount,
                    label = "Learn",
                    accent = palette.ankiLearnRed,
                    surface = palette.ankiLearnRedSoft,
                    cornerRadius = counterRadius,
                    modifier = Modifier.weight(1f),
                )
                AnkiCounterTile(
                    count = dueCount,
                    label = "Due",
                    accent = palette.ankiReviewGreen,
                    surface = palette.ankiReviewGreenSoft,
                    cornerRadius = counterRadius,
                    modifier = Modifier.weight(1f),
                )
            }

            if (totalQueue == 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(counterRadius))
                        .background(palette.canvasAlt)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KanaAssetImage(
                        drawableName = KanaAssets.EMPTY_REVIEWS,
                        contentDescription = "Review tray caught up",
                        contentScale = ContentScale.Crop,
                        cornerRadius = 8.dp,
                        fallbackLabel = "Clear",
                        modifier = Modifier.size(36.dp),
                    )
                    Text(
                        text = "Zero overdue cards right now.",
                        color = palette.inkSecondary,
                        style = KanaType.subhead.copy(fontSize = 14.sp),
                    )
                }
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
            .padding(horizontal = 10.dp, vertical = 7.dp)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        RollingCounterText(
            count = count,
            color = accent,
            style = KanaType.title2,
        )
        Text(
            text = label,
            color = accent,
            style = KanaType.subhead.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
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
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Practice",
            color = palette.inkPrimary,
            style = KanaType.title3,
            modifier = Modifier
                .padding(start = 2.dp, top = 4.dp)
                .semantics { heading() },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PracticeBentoTile(
                drawableName = KanaAssets.FEAT_KANJI_BLOCK,
                title = "Kanji",
                subtitle = "Radicals & words",
                revealIndex = 2,
                onClick = onOpenKanjiLibrary,
                modifier = Modifier.weight(1f),
            )
            PracticeBentoTile(
                drawableName = KanaAssets.FEAT_GRAMMAR_BRIDGE,
                title = "Grammar",
                subtitle = "Pattern guides",
                revealIndex = 3,
                onClick = onOpenGrammarLibrary,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PracticeBentoTile(
                drawableName = KanaAssets.FEAT_SPEED_BELL,
                title = "60s Sprint",
                subtitle = "Timed recall",
                revealIndex = 4,
                onClick = onStartSpeedRound,
                modifier = Modifier.weight(1f),
            )
            PracticeBentoTile(
                drawableName = KanaAssets.FEAT_LOOKALIKE_MIRROR,
                title = "Mix-ups",
                subtitle = if (leechCount > 0) "$leechCount tricky" else "Twin contrast",
                revealIndex = 5,
                onClick = onStartLeechDrill,
                modifier = Modifier.weight(1f),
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
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.96f else 1f,
        animationSpec = KanaSprings.snappy,
        label = "bentoTileScale",
    )
    val pressAlpha by animateFloatAsState(
        targetValue = if (pressed && reduceMotion) 0.84f else 1f,
        animationSpec = tween(durationMillis = 140),
        label = "bentoTileAlpha",
    )

    StudyPlate(
        modifier = modifier
            .staggeredSpringReveal(index = revealIndex, key = "home_bento_$title")
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                alpha = pressAlpha
            }
            .defaultMinSize(minHeight = 108.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        elevated = false,
        borderColor = Color.Transparent,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KanaAssetImage(
                drawableName = drawableName,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                cornerRadius = 10.dp,
                fallbackLabel = title.take(1),
                modifier = Modifier.size(42.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = palette.inkPrimary,
                    style = KanaType.headline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    color = palette.inkSecondary,
                    style = KanaType.subhead.copy(fontSize = 14.sp, lineHeight = 18.sp).tabular(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
