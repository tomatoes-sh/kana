package app.kana.learn.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.kana.learn.model.ReviewStatsSummary
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.FsrsForecastChart
import app.kana.learn.ui.components.IosSheetGrabber
import app.kana.learn.ui.components.MasteryRing
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.WeeklyHabitPebbles
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.tabular

/**
 * FSRS-5 Review Statistics sheet:
 * 4-stage New / Learning / Young / Mature breakdown, weekly habit pebbles,
 * and 14-day stacked pill forecast chart.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewStatsSheet(
    stats: ReviewStatsSummary,
    deckTitle: String,
    onDismiss: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = palette.canvas,
        contentColor = palette.inkPrimary,
    ) {
        ReviewStatsContent(
            stats = stats,
            deckTitle = deckTitle,
            onDismiss = onDismiss,
        )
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
    val totalCards = (stats.newCount + stats.learningCount + stats.youngCount + stats.matureCount)
        .coerceAtLeast(1)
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Review stats",
                    color = palette.inkPrimary,
                    style = KanaType.title2,
                )
                Text(
                    text = deckTitle,
                    color = palette.inkSecondary,
                    style = KanaType.subhead,
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(palette.studyPlate)
                    .clickable(role = Role.Button, onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = KanaIcons.Close,
                    contentDescription = "Close stats",
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Today + True Retention summary plate
        StudyPlate(elevated = false, cornerRadius = 20.dp) {
            AdaptiveAccessibilityRow(
                horizontalSpacing = 16.dp,
                verticalSpacing = 12.dp,
                leadingContent = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        MasteryRing(
                            progress = if (stats.retentionPct != null) retentionRatio else matureRatio,
                            secondaryProgress = matureRatio,
                            size = 84.dp,
                            strokeWidth = 7.dp,
                            accentColor = palette.vermilion,
                            centerLabel = stats.retentionPct?.let { "$it%" } ?: "N/A",
                            centerSubLabel = "retention",
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                StatReadout(
                                    label = "Reviewed today",
                                    value = stats.reviewsToday.toString(),
                                    color = palette.inkPrimary,
                                )
                                StatReadout(
                                    label = "Mature (21d+)",
                                    value = stats.matureCount.toString(),
                                    color = palette.ankiReviewGreen,
                                )
                            }
                            Text(
                                text = if (stats.retentionPct == null) {
                                    "True retention appears after 5+ logged reviews."
                                } else {
                                    "FSRS-5 recall rate across recent review cards."
                                },
                                color = palette.inkSecondary,
                                style = KanaType.footnote.copy(fontWeight = FontWeight.Normal),
                            )
                            Text(
                                text = "Outer: retention · Inner: mature share",
                                color = palette.inkMuted,
                                style = KanaType.caption1,
                            )
                        }
                    }
                },
                trailingContent = {},
            )
        }

        // 4-stage New / Learning / Young / Mature breakdown
        StudyPlate(elevated = false, cornerRadius = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Card stages",
                        color = palette.inkPrimary,
                        style = KanaType.headline,
                    )
                    val realTotal = stats.newCount + stats.learningCount + stats.youngCount + stats.matureCount
                    Text(
                        text = "$realTotal cards",
                        color = palette.inkSecondary,
                        style = KanaType.footnote.tabular(),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(palette.wakeUnlit),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val stages = listOf(
                        stats.newCount to palette.ankiNewBlue,
                        stats.learningCount to palette.ankiLearnRed,
                        stats.youngCount to palette.amber,
                        stats.matureCount to palette.ankiReviewGreen,
                    )
                    stages.forEach { (count, color) ->
                        if (count > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(count.toFloat())
                                    .height(10.dp)
                                    .background(color),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    StageCountPill("New", stats.newCount, palette.ankiNewBlue)
                    StageCountPill("Learn", stats.learningCount, palette.ankiLearnRed)
                    StageCountPill("Young", stats.youngCount, palette.amber)
                    StageCountPill("Mature", stats.matureCount, palette.ankiReviewGreen)
                }
            }
        }

        // Weekly ceramic habit pebbles
        StudyPlate(elevated = false, cornerRadius = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "This week",
                        color = palette.inkPrimary,
                        style = KanaType.headline,
                    )
                    Text(
                        text = "Goal: 10/day",
                        color = palette.inkSecondary,
                        style = KanaType.footnote.tabular(),
                    )
                }
                WeeklyHabitPebbles(days = stats.weeklyActivity)
            }
        }

        // FSRS-5 14-day stacked pill forecast
        StudyPlate(elevated = false, cornerRadius = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Next 14 days",
                        color = palette.inkPrimary,
                        style = KanaType.headline,
                    )
                    val scheduled = stats.forecast14Days.sum()
                    Text(
                        text = "$scheduled scheduled",
                        color = palette.inkSecondary,
                        style = KanaType.footnote.tabular(),
                    )
                }
                if (stats.forecast14Days.all { it == 0 }) {
                    Text(
                        text = "Finish a few reviews to see your 14-day FSRS schedule.",
                        color = palette.inkSecondary,
                        style = KanaType.subhead,
                    )
                } else {
                    FsrsForecastChart(counts = stats.forecast14Days)
                }
            }
        }
    }
}

@Composable
private fun StatReadout(label: String, value: String, color: Color) {
    val palette = KanaThemeTokens.palette
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            color = palette.inkSecondary,
            style = KanaType.caption1,
        )
        Text(
            text = value,
            color = color,
            style = KanaType.title2.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Black).tabular(),
        )
    }
}

@Composable
private fun StageCountPill(
    label: String,
    count: Int,
    dotColor: Color,
) {
    val palette = KanaThemeTokens.palette
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(
                text = count.toString(),
                color = palette.inkPrimary,
                style = KanaType.subhead.copy(
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Bold,
                ).tabular(),
            )
        }
        Text(
            text = label,
            color = palette.inkSecondary,
            style = KanaType.caption1,
        )
    }
}
