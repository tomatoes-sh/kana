package app.kana.learn.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.ReviewStatsSummary
import app.kana.learn.ui.components.FsrsForecastChart
import app.kana.learn.ui.components.MasteryRing
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.WeeklyHabitPebbles
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily

/**
 * FSRS-5 Review Statistics sheet:
 * 4-stage New / Learning / Young / Mature breakdown, weekly habit pebbles,
 * and 14-day stacked pill forecast chart.
 */
@Composable
fun ReviewStatsSheet(
    stats: ReviewStatsSummary,
    deckTitle: String,
    onDismiss: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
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
            .fillMaxWidth()
            .background(palette.canvas)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("Review stats", color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Black, fontSize = 22.sp)
                    Text(deckTitle, color = palette.inkMuted, fontFamily = ZenKakuFamily, fontSize = 13.sp)
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.studyPlate)
                        .border(1.dp, palette.studyPlateBorder, CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(KanaIcons.Close, "Close stats", tint = palette.inkPrimary, modifier = Modifier.size(18.dp))
                }
            }

            // Today + True Retention summary plate
            StudyPlate(elevated = true, cornerRadius = 22.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    MasteryRing(
                        progress = if (stats.retentionPct != null) retentionRatio else matureRatio,
                        secondaryProgress = matureRatio,
                        size = 82.dp,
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
                                color = palette.matcha,
                            )
                        }
                        Text(
                            text = if (stats.retentionPct == null) {
                                "True retention appears after 5+ logged reviews."
                            } else {
                                "FSRS-5 recall rate across recent review cards."
                            },
                            color = palette.inkMuted,
                            fontFamily = ZenKakuFamily,
                            fontSize = 12.sp,
                        )
                        Text(
                            text = "Outer: retention · Inner: mature share",
                            color = palette.inkSecondary,
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                        )
                    }
                }
            }

            // 4-stage New / Learning / Young / Mature breakdown
            StudyPlate(elevated = false, cornerRadius = 22.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Card stages",
                            color = palette.inkPrimary,
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                        )
                        val realTotal = stats.newCount + stats.learningCount + stats.youngCount + stats.matureCount
                        Text(
                            text = "$realTotal cards",
                            color = palette.inkMuted,
                            fontFamily = ZenMaruFamily,
                            fontSize = 12.5.sp,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }

                    // 4-segment proportional bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(palette.wakeUnlit),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        val stages = listOf(
                            stats.newCount to palette.indigo,
                            stats.learningCount to palette.amber,
                            stats.youngCount to palette.vermilion,
                            stats.matureCount to palette.matcha,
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
                        StageCountPill("New", stats.newCount, palette.indigo)
                        StageCountPill("Learning", stats.learningCount, palette.amber)
                        StageCountPill("Young", stats.youngCount, palette.vermilion)
                        StageCountPill("Mature", stats.matureCount, palette.matcha)
                    }
                }
            }

            // Weekly ceramic habit pebbles
            StudyPlate(elevated = false, cornerRadius = 22.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "This week",
                            color = palette.inkPrimary,
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                        )
                        Text(
                            text = "Goal: 10/day",
                            color = palette.inkMuted,
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                        )
                    }
                    WeeklyHabitPebbles(days = stats.weeklyActivity)
                }
            }

            // FSRS-5 14-day stacked pill forecast
            StudyPlate(elevated = false, cornerRadius = 22.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Next 14 days",
                            color = palette.inkPrimary,
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                        )
                        val scheduled = stats.forecast14Days.sum()
                        Text(
                            text = "$scheduled scheduled",
                            color = palette.inkMuted,
                            fontFamily = ZenMaruFamily,
                            fontSize = 12.5.sp,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                    if (stats.forecast14Days.all { it == 0 }) {
                        Text(
                            text = "Finish a few reviews to see your 14-day FSRS schedule.",
                            color = palette.inkMuted,
                            fontFamily = ZenKakuFamily,
                            fontSize = 13.sp,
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
    Column {
        Text(label, color = palette.inkMuted, fontFamily = ZenMaruFamily, fontSize = 11.5.sp)
        Text(value, color = color, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Black, fontSize = 22.sp, style = TextStyle(fontFeatureSettings = "tnum"))
    }
}

@Composable
private fun StageCountPill(
    label: String,
    count: Int,
    dotColor: Color,
) {
    val palette = KanaThemeTokens.palette
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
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
                fontFamily = ZenMaruFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
        }
        Text(
            text = label,
            color = palette.inkMuted,
            fontFamily = ZenMaruFamily,
            fontSize = 11.sp,
        )
    }
}
