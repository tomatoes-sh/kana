package app.kana.learn.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.kana.learn.model.CompanionProfile
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.LessonMode
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.components.*
import app.kana.learn.ui.motion.RollingNumberText
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.*
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/**
 * Lesson completion view showcasing the 120fps CelebrationStage (hopping Shiba + fanning Kurama +
 * vermilion Hanko slam) paired with Apple .numericText() RollingNumberText for XP, accuracy, and maxCombo.
 */
@Composable
fun LessonCompleteView(
    session: LessonSessionState,
    companion: CompanionProfile,
    onDone: () -> Unit,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val scrollState = rememberScrollState()

    val totalAnswered = (session.correctCount + session.wrongCount).coerceAtLeast(1)
    val accuracyPct = ((session.correctCount * 100.0) / totalAnswered).roundToInt().coerceIn(0, 100)
    val earnedXp = session.correctCount * 10 + 25
    val bestCombo = maxOf(session.maxCombo, session.comboStreak, session.combo)
    val medianMs = remember(session.responseTimesMs) {
        val sorted = session.responseTimesMs.filter { it > 0L }.sorted()
        if (sorted.isEmpty()) null else sorted[sorted.size / 2]
    }

    var shownXp by remember(session.unitId, session.finished) { mutableIntStateOf(if (reduceMotion) earnedXp else 0) }
    var shownAcc by remember(session.unitId, session.finished) { mutableIntStateOf(if (reduceMotion) accuracyPct else 0) }
    var shownCombo by remember(session.unitId, session.finished) { mutableIntStateOf(if (reduceMotion) bestCombo else 0) }

    LaunchedEffect(session.unitId, session.finished, reduceMotion) {
        scrollState.scrollTo(0)
        if (reduceMotion) {
            shownXp = earnedXp; shownAcc = accuracyPct; shownCombo = bestCombo
        } else {
            delay(140L); shownXp = earnedXp
            delay(90L); shownAcc = accuracyPct
            delay(90L); shownCombo = bestCombo
        }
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
                    modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    CelebrationStage(
                        posterDrawableName = if (gateFailed) KanaAssets.SPOT_LOOKALIKE else KanaAssets.CELEBRATE_POSTER_KOKO,
                        stampText = stamp,
                        title = heading,
                        subtitle = session.title,
                        showConfetti = !gateFailed,
                    )

                    StudyPlate(elevated = false, cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(quip, color = palette.inkPrimary, style = KanaType.subhead)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RollingMetricTile("XP", shownXp, "Earned", palette.vermilion, Modifier.weight(1f), prefix = "+")
                                RollingMetricTile(
                                    label = "Accuracy",
                                    value = shownAcc,
                                    sub = "${session.correctCount}/$totalAnswered",
                                    accent = if (accuracyPct >= 80) palette.ankiReviewGreen else palette.amber,
                                    modifier = Modifier.weight(1f),
                                    suffix = "%",
                                )
                                RollingMetricTile("Best streak", shownCombo, formatSpeedMs(medianMs), palette.ankiNewBlue, Modifier.weight(1f), suffix = "x")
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
                                KanaAssetImage(
                                    drawableName = sticker,
                                    contentDescription = "Unlocked chapter sticker",
                                    modifier = Modifier.size(60.dp),
                                    contentScale = ContentScale.Fit,
                                    cornerRadius = 12.dp,
                                    fallbackLabel = "Sticker",
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Chapter sticker unlocked", color = palette.vermilion, style = KanaType.headline)
                                    Text("Added to your Keepsakes Shelf.", color = palette.inkSecondary, style = KanaType.subhead)
                                }
                            }
                        }
                    }

                    if (unlockedBadges.isNotEmpty()) {
                        InsetGroupedSection(header = "New keepsakes (${unlockedBadges.size})") {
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

                    if (session.enrolledCardLabels.isNotEmpty()) {
                        EnrolledCardSummarySection(
                            header = "Added to Anki Review (${session.enrolledCardLabels.size})",
                            footer = "Queued in your Review tab under bidirectional FSRS-5 scheduling.",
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

            Column(modifier = Modifier.fillMaxWidth().background(palette.canvas)) {
                HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (gateFailed && onRetry != null) {
                        CompleteCtaButton("Try again", palette.studyPlate, palette.inkPrimary, onRetry, Modifier.weight(1f))
                    }
                    CompleteCtaButton(
                        label = if (session.mode == LessonMode.DIAGNOSTIC) "Open Home" else "Done",
                        containerColor = palette.vermilion,
                        contentColor = Color.White,
                        onClick = onDone,
                        modifier = Modifier.weight(1.3f),
                    )
                }
            }
        }
    }
}

@Composable
private fun CompleteCtaButton(
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = modifier
            .height(52.dp)
            .iosPressScale(pressed = pressed)
            .clip(CircleShape)
            .background(containerColor)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = contentColor, style = KanaType.headline)
    }
}

@Composable
private fun RollingMetricTile(
    label: String,
    value: Int,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier,
    prefix: String = "",
    suffix: String = "",
) {
    val palette = KanaThemeTokens.palette
    val innerRadius = concentricRadius(20.dp, 8.dp)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(innerRadius))
            .background(palette.elevatedL2)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, color = palette.inkSecondary, style = KanaType.caption1, maxLines = 1)
        RollingNumberText(
            value = value,
            prefix = prefix,
            suffix = suffix,
            color = accent,
            style = KanaType.title3.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Black),
        )
        Text(sub, color = palette.inkSecondary, style = KanaType.caption1.tabular(), maxLines = 1)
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
        headerTrailing = { Text("FSRS-5", color = accentColor, style = KanaType.caption1.copy(fontWeight = FontWeight.Bold)) },
        footer = if (overflow > 0) "+$overflow more cards enrolled. $footer" else footer,
    ) {
        visible.forEachIndexed { idx, (front, meaning) ->
            InsetGroupedRow(
                title = front,
                trailing = { Text(meaning, color = palette.inkSecondary, style = KanaType.subhead) },
                showDivider = idx < visible.lastIndex,
                dividerLeadingInset = 16.dp,
            )
        }
    }
}

private fun formatSpeedMs(ms: Long?): String {
    if (ms == null || ms <= 0L) return "Median"
    return if (ms < 1000L) "${ms}ms med" else String.format(Locale.US, "%.1fs med", ms / 1000.0)
}
