package app.kana.learn.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.kana.learn.model.CompanionProfile
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.LessonMode
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.components.CelebrationStage
import app.kana.learn.ui.components.InsetGroupedRow
import app.kana.learn.ui.components.InsetGroupedSection
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.WashiBackground
import app.kana.learn.ui.components.WashiPattern
import app.kana.learn.ui.components.concentricRadius
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.tabular
import kotlin.math.roundToInt

@Composable
fun LessonCompleteView(
    session: LessonSessionState,
    companion: CompanionProfile,
    onDone: () -> Unit,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val scrollState = rememberScrollState()
    LaunchedEffect(session.unitId, session.finished) { scrollState.scrollTo(0) }

    val totalAnswered = (session.correctCount + session.wrongCount).coerceAtLeast(1)
    val accuracyPct = ((session.correctCount * 100.0) / totalAnswered).roundToInt().coerceIn(0, 100)
    val medianMs = remember(session.responseTimesMs) {
        val sorted = session.responseTimesMs.filter { it > 0L }.sorted()
        if (sorted.isEmpty()) null else sorted[sorted.size / 2]
    }
    val gateFailed = session.mode == LessonMode.KATAKANA_GATE && session.gatePassed == false
    val heading = when {
        session.mode == LessonMode.DIAGNOSTIC -> "Baseline complete"
        session.mode == LessonMode.KATAKANA_GATE && session.gatePassed == true -> "Gate cleared"
        gateFailed -> "Not quite yet"
        session.mode == LessonMode.SPEED_ROUND -> "Time is up"
        else -> "Lesson done"
    }
    val stamp = when {
        session.mode == LessonMode.KATAKANA_GATE && session.gatePassed == true -> "合格"
        gateFailed -> "再"
        else -> "済"
    }
    val quip = remember(companion.id, accuracyPct, gateFailed) {
        val pool = when {
            gateFailed -> listOf("Needs 95%+ accuracy under 3.0s. Your misses went back to review.")
            accuracyPct >= 90 -> companion.voice.finishQuips.strong
            accuracyPct >= 70 -> companion.voice.finishQuips.steady
            else -> companion.voice.finishQuips.rough
        }
        pool.firstOrNull() ?: "Session recorded."
    }
    val unlockedBadges = remember(session.newlyUnlockedBadgeIds) {
        val ids = session.newlyUnlockedBadgeIds.toSet()
        KanaAssets.BADGES.filter { it.id in ids }
    }

    WashiBackground(modifier = modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Celebratory craft scene (hinoki hanko + golden origami tsuru) with spring vermilion 済 stamp
                    CelebrationStage(
                        videoAssetPath = KanaAssets.VIDEO_CELEBRATE_KOKO,
                        posterDrawableName = if (gateFailed) KanaAssets.SPOT_LOOKALIKE else KanaAssets.CELEBRATE_POSTER_KOKO,
                        stampText = stamp,
                        title = heading,
                        subtitle = session.title,
                        showConfetti = !gateFailed,
                    )

                    StudyPlate(
                        elevated = false,
                        cornerRadius = 20.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = quip,
                                color = palette.inkPrimary,
                                style = KanaType.subhead,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                MetricTile(
                                    label = "Accuracy",
                                    value = "$accuracyPct%",
                                    sub = "${session.correctCount} of $totalAnswered",
                                    accent = if (accuracyPct >= 80) palette.ankiReviewGreen else palette.amber,
                                    modifier = Modifier.weight(1f),
                                )
                                MetricTile(
                                    label = "Median speed",
                                    value = formatSpeedMs(medianMs),
                                    sub = if (medianMs != null && medianMs < 2000L) "Sub-2s reflex" else "Per item",
                                    accent = palette.ankiNewBlue,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    session.newlyUnlockedSticker?.takeIf { it.isNotBlank() }?.let { sticker ->
                        StudyPlate(
                            elevated = false,
                            cornerRadius = 20.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                KanaAssetImage(
                                    drawableName = sticker,
                                    contentDescription = "Unlocked chapter sticker",
                                    modifier = Modifier.size(60.dp),
                                    contentScale = ContentScale.Fit,
                                    cornerRadius = 12.dp,
                                    fallbackLabel = "Sticker",
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Chapter sticker unlocked",
                                        color = palette.vermilion,
                                        style = KanaType.headline,
                                    )
                                    Text(
                                        text = "Added to your Keepsakes Shelf.",
                                        color = palette.inkSecondary,
                                        style = KanaType.subhead,
                                    )
                                }
                            }
                        }
                    }

                    if (unlockedBadges.isNotEmpty()) {
                        InsetGroupedSection(
                            header = "New keepsakes (${unlockedBadges.size})",
                        ) {
                            unlockedBadges.forEachIndexed { idx, badge ->
                                InsetGroupedRow(
                                    title = badge.title,
                                    subtitle = badge.requirement,
                                    leading = {
                                        KanaAssetImage(
                                            drawableName = badge.drawableName,
                                            contentDescription = badge.title,
                                            modifier = Modifier.size(36.dp),
                                            contentScale = ContentScale.Fit,
                                            cornerRadius = 10.dp,
                                            fallbackLabel = badge.title.take(2),
                                        )
                                    },
                                    showDivider = idx < unlockedBadges.lastIndex,
                                    dividerLeadingInset = 60.dp,
                                )
                            }
                        }
                    }

                    if (session.missesSummary.isNotEmpty()) {
                        EnrolledCardSummarySection(
                            header = "Back in review (${session.missesSummary.size})",
                            footer = "Missed cards reset to intraday Learning steps so they stick.",
                            accentColor = palette.ankiLearnRed,
                            items = session.missesSummary,
                        )
                    }

                    // Explicit newly-enrolled Anki card summary feeding directly into Review
                    if (session.enrolledCardLabels.isNotEmpty()) {
                        EnrolledCardSummarySection(
                            header = "Added to Anki Review (${session.enrolledCardLabels.size})",
                            footer = "These cards are now queued in your Review tab under FSRS-5 scheduling.",
                            accentColor = palette.ankiNewBlue,
                            items = session.enrolledCardLabels,
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(24.dp)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, palette.canvas))),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.canvas),
            ) {
                HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (gateFailed && onRetry != null) {
                        SpringKeycap(
                            onClick = onRetry,
                            containerColor = palette.canvasAlt,
                            contentColor = palette.inkPrimary,
                            borderColor = Color.Transparent,
                            cornerRadius = 16.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp),
                        ) {
                            Text(
                                text = "Try again",
                                color = palette.inkPrimary,
                                style = KanaType.headline,
                            )
                        }
                    }
                    SpringKeycap(
                        onClick = onDone,
                        containerColor = palette.vermilion,
                        contentColor = Color.White,
                        borderColor = Color.Transparent,
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(56.dp),
                    ) {
                        Text(
                            text = if (session.mode == LessonMode.DIAGNOSTIC) "Open Home" else "Done",
                            color = Color.White,
                            style = KanaType.headline,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EnrolledCardSummarySection(
    header: String,
    footer: String,
    accentColor: Color,
    items: List<Pair<String, String>>,
) {
    val palette = KanaThemeTokens.palette
    val visible = items.take(8)
    val overflow = (items.size - visible.size).coerceAtLeast(0)

    InsetGroupedSection(
        header = header,
        headerTrailing = {
            Text(
                text = "Anki v3",
                color = accentColor,
                style = KanaType.caption1.copy(fontWeight = FontWeight.Bold),
            )
        },
        footer = if (overflow > 0) "+$overflow more cards enrolled. $footer" else footer,
    ) {
        visible.forEachIndexed { idx, (front, meaning) ->
            InsetGroupedRow(
                title = front,
                trailing = {
                    Text(
                        text = meaning,
                        color = palette.inkSecondary,
                        style = KanaType.subhead,
                    )
                },
                showDivider = idx < visible.lastIndex,
                dividerLeadingInset = 16.dp,
            )
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier,
) {
    val palette = KanaThemeTokens.palette
    val innerRadius = concentricRadius(20.dp, 8.dp)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(innerRadius))
            .background(palette.canvasAlt)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            color = palette.inkSecondary,
            style = KanaType.caption1,
        )
        Text(
            text = value,
            color = accent,
            style = KanaType.title2.copy(
                fontFamily = ZenMaruFamily,
                fontWeight = FontWeight.Black,
            ).tabular(),
        )
        Text(
            text = sub,
            color = palette.inkSecondary,
            style = KanaType.footnote.copy(fontWeight = FontWeight.Normal).tabular(),
        )
    }
}

private fun formatSpeedMs(ms: Long?): String {
    if (ms == null || ms <= 0L) return "N/A"
    return if (ms < 1000L) "${ms}ms" else String.format("%.1fs", ms / 1000.0)
}
