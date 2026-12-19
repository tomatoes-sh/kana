package app.kana.learn.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.CompanionProfile
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.LessonMode
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.components.CelebrationStage
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.WashiBackground
import app.kana.learn.ui.components.WashiPattern
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily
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
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CelebrationStage(
                        videoAssetPath = KanaAssets.VIDEO_CELEBRATE_KOKO,
                        posterDrawableName = if (gateFailed) KanaAssets.SPOT_LOOKALIKE else KanaAssets.CELEBRATE_POSTER_KOKO,
                        stampText = stamp,
                        title = heading,
                        subtitle = session.title,
                        showConfetti = !gateFailed,
                    )

                StudyPlate(elevated = true, cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(quip, color = palette.inkPrimary, fontFamily = ZenKakuFamily, fontSize = 14.5.sp, lineHeight = 20.sp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricTile(
                                label = "Accuracy",
                                value = "$accuracyPct%",
                                sub = "${session.correctCount} of $totalAnswered",
                                accent = if (accuracyPct >= 80) palette.matcha else palette.amber,
                                modifier = Modifier.weight(1f),
                            )
                            MetricTile(
                                label = "Median speed",
                                value = formatSpeedMs(medianMs),
                                sub = if (medianMs != null && medianMs < 2000L) "Sub-2s reflex" else "Per item",
                                accent = palette.indigo,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                session.newlyUnlockedSticker?.takeIf { it.isNotBlank() }?.let { sticker ->
                    StudyPlate(elevated = false, cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            KanaAssetImage(sticker, "Unlocked sticker", Modifier.size(60.dp), ContentScale.Fit, 14.dp, fallbackLabel = "Sticker")
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Chapter sticker unlocked", color = palette.vermilion, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("Added to your Capsule Shelf.", color = palette.inkSecondary, fontFamily = ZenKakuFamily, fontSize = 13.5.sp)
                            }
                        }
                    }
                }

                if (unlockedBadges.isNotEmpty()) {
                    StudyPlate(elevated = false, cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("New badges (${unlockedBadges.size})", color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            unlockedBadges.forEach { badge ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    KanaAssetImage(badge.drawableName, badge.title, Modifier.size(44.dp), ContentScale.Fit, 12.dp, fallbackLabel = badge.title)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(badge.title, color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(badge.requirement, color = palette.inkSecondary, fontFamily = ZenKakuFamily, fontSize = 12.5.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                if (session.missesSummary.isNotEmpty()) {
                    PairSummaryPlate("Back in review (${session.missesSummary.size})", palette.vermilion, session.missesSummary)
                }
                if (session.enrolledCardLabels.isNotEmpty()) {
                    PairSummaryPlate("Enrolled in FSRS review (${session.enrolledCardLabels.size})", palette.inkPrimary, session.enrolledCardLabels)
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.canvas)
                    .border(1.dp, palette.divider)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (gateFailed && onRetry != null) {
                    SpringKeycap(
                        onClick = onRetry,
                        containerColor = palette.canvasAlt,
                        contentColor = palette.inkPrimary,
                        borderColor = palette.studyPlateBorder,
                        modifier = Modifier.weight(1f).height(56.dp),
                    ) {
                        Text("Try again", color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                    }
                }
                SpringKeycap(
                    onClick = onDone,
                    containerColor = palette.vermilion,
                    contentColor = Color.White,
                    borderColor = palette.vermilion,
                    modifier = Modifier.weight(1.3f).height(56.dp),
                ) {
                    Text(
                        text = if (session.mode == LessonMode.DIAGNOSTIC) "Open Home" else "Done",
                        color = Color.White,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun PairSummaryPlate(title: String, titleColor: Color, items: List<Pair<String, String>>) {
    val palette = KanaThemeTokens.palette
    StudyPlate(elevated = false, cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = titleColor, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
            items.take(8).forEach { (left, right) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.canvasAlt)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(left, color = palette.inkPrimary, fontFamily = ZenKakuFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(right, color = palette.inkSecondary, fontFamily = ZenKakuFamily, fontSize = 13.sp)
                }
            }
            if (items.size > 8) {
                Text("+${items.size - 8} more", color = palette.inkMuted, fontFamily = ZenMaruFamily, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, sub: String, accent: Color, modifier: Modifier) {
    val palette = KanaThemeTokens.palette
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.canvasAlt)
            .border(1.dp, palette.studyPlateBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, color = palette.inkMuted, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp)
        Text(value, color = accent, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Black, fontSize = 24.sp, style = TextStyle(fontFeatureSettings = "tnum"))
        Text(sub, color = palette.inkSecondary, fontFamily = ZenKakuFamily, fontSize = 11.5.sp)
    }
}

private fun formatSpeedMs(ms: Long?): String {
    if (ms == null || ms <= 0L) return "N/A"
    return if (ms < 1000L) "${ms}ms" else String.format("%.1fs", ms / 1000.0)
}
