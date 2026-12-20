package app.kana.learn.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import app.kana.learn.model.ReviewStatsSummary
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.FsrsForecastChart
import app.kana.learn.ui.components.IosSheetGrabber
import app.kana.learn.ui.components.MasteryRing
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.WeeklyHabitPebbles
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.RollingNumberText
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.tabular

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewStatsSheet(stats: ReviewStatsSummary, deckTitle: String, onDismiss: () -> Unit) {
    val palette = KanaThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = palette.canvas,
        contentColor = palette.inkPrimary,
    ) {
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
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    val totalCards = (stats.newCount + stats.learningCount + stats.youngCount + stats.matureCount).coerceAtLeast(1)
    val matureRatio = stats.matureCount.toFloat() / totalCards.toFloat()
    val retentionRatio = (stats.retentionPct ?: 0) / 100f

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = KanaSpacing.lg)
            .padding(bottom = KanaSpacing.xxl),
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
    ) {
        IosSheetGrabber()
        ReviewSheetHeader("Review stats", deckTitle, "Close stats", onDismiss)

        StudyPlate(elevated = false, cornerRadius = KanaRadii.card) {
            AdaptiveAccessibilityRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalSpacing = KanaSpacing.lg,
                verticalSpacing = KanaSpacing.md,
                leadingWeight = 0f,
                trailingWeight = 1f,
                leadingContent = {
                    MasteryRing(
                        progress = if (stats.retentionPct != null) retentionRatio else matureRatio,
                        secondaryProgress = matureRatio,
                        size = if (isAx) KanaSpacing.masteryRingSizeAx else KanaSpacing.masteryRingSize,
                        strokeWidth = KanaSpacing.masteryRingStroke,
                        accentColor = palette.brandFill,
                        centerLabel = stats.retentionPct?.let { "$it%" } ?: "N/A",
                        centerSubLabel = "retention",
                    )
                },
                trailingContent = {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(KanaSpacing.sm)) {
                        AdaptiveAccessibilityRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalSpacing = KanaSpacing.md,
                            verticalSpacing = KanaSpacing.xs,
                            leadingWeight = 1f,
                            trailingWeight = 1f,
                            leadingContent = { StatReadout("Reviewed today", stats.reviewsToday, palette.inkPrimary) },
                            trailingContent = { StatReadout("Mature (21d+)", stats.matureCount, palette.ankiReviewGreen) },
                        )
                        Text(
                            text = if (stats.retentionPct == null) {
                                "True retention appears after 5+ logged reviews."
                            } else {
                                "FSRS-5 recall rate across recent review cards."
                            },
                            color = palette.inkSecondary,
                            style = KanaType.footnote.copy(fontWeight = FontWeight.Normal),
                        )
                        Text("Outer: retention · Inner: mature share", color = palette.inkMuted, style = KanaType.caption1)
                    }
                },
            )
        }

        StudyPlate(elevated = false, cornerRadius = KanaRadii.card) {
            Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.md)) {
                val realTotal = stats.newCount + stats.learningCount + stats.youngCount + stats.matureCount
                val totalLabel = if (realTotal == 1) "1 card" else "$realTotal cards"
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Card stages", color = palette.inkPrimary, style = KanaType.headline, modifier = Modifier.semantics { heading() })
                    Text(totalLabel, color = palette.inkSecondary, style = KanaType.footnote.tabular())
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(KanaSpacing.statsStageBarHeight)
                        .clip(CircleShape)
                        .background(palette.wakeUnlit),
                    horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xxs),
                ) {
                    listOf(
                        stats.newCount to palette.ankiNewBlue,
                        stats.learningCount to palette.ankiLearnRed,
                        stats.youngCount to palette.amber,
                        stats.matureCount to palette.ankiReviewGreen,
                    ).forEach { (count, color) ->
                        if (count > 0) Box(Modifier.weight(count.toFloat()).height(KanaSpacing.statsStageBarHeight).background(color))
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

        StudyPlate(elevated = false, cornerRadius = KanaRadii.card) {
            Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.md)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("This week", color = palette.inkPrimary, style = KanaType.headline, modifier = Modifier.semantics { heading() })
                    Text("Goal: 10/day", color = palette.inkSecondary, style = KanaType.footnote.tabular())
                }
                WeeklyHabitPebbles(days = stats.weeklyActivity)
            }
        }

        StudyPlate(elevated = false, cornerRadius = KanaRadii.card) {
            Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.md)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Next 14 days", color = palette.inkPrimary, style = KanaType.headline, modifier = Modifier.semantics { heading() })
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

@Composable
internal fun ReviewSheetHeader(title: String, subtitle: String, closeDescription: String, onDismiss: () -> Unit) {
    val palette = KanaThemeTokens.palette
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
            Text(title, color = palette.inkPrimary, style = KanaType.title2, modifier = Modifier.semantics { heading() })
            Text(subtitle, color = palette.inkSecondary, style = KanaType.footnote)
        }
        Box(
            modifier = Modifier
                .size(KanaSpacing.minTouchTarget)
                .iosPressScale(pressed = pressed)
                .clip(CircleShape)
                .background(palette.studyPlate)
                .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Icon(KanaIcons.Close, closeDescription, tint = palette.inkPrimary, modifier = Modifier.size(KanaSpacing.closeGlyphSize))
        }
    }
}

@Composable
private fun StatReadout(label: String, value: Int, color: Color) {
    val palette = KanaThemeTokens.palette
    Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
        Text(label, color = palette.inkSecondary, style = KanaType.caption1)
        RollingNumberText(value = value, color = color, style = KanaType.title2.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Black))
    }
}

@Composable
private fun StageCountPill(label: String, count: Int, dotColor: Color) {
    val palette = KanaThemeTokens.palette
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
            Box(Modifier.size(KanaSpacing.sm).clip(CircleShape).background(dotColor))
            Text(count.toString(), color = palette.inkPrimary, style = KanaType.subhead.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold).tabular())
        }
        Text(label, color = palette.inkSecondary, style = KanaType.caption1)
    }
}
