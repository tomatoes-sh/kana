package app.kana.learn.ui.lesson

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import app.kana.learn.model.LessonMode
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.glass.LiquidGlassHeaderPill
import app.kana.learn.ui.icons.CandyEmblem
import app.kana.learn.ui.icons.CandyEmblemKind
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.KanaLottieAssets
import app.kana.learn.ui.lottie.MicroBurstLottieOverlay
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaMotion
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.tabular

/**
 * Duolingo-grade Lesson header bar:
 * [48dp Close] + [Title | 5x Gold Streak Flame + R6.1 Burst | Counter + R4.3 Progress Bar w/ 420ms tip pulse] + [Audio] + [ふ Hint].
 */
@Composable
internal fun LessonTopBar(
    session: LessonSessionState,
    progress: Float,
    progressPulseTrigger: Int,
    audioKey: String?,
    slowMode: Boolean,
    supportsFuriganaHint: Boolean,
    furiganaRevealed: Boolean,
    streakBurstTrigger: Int,
    onClose: () -> Unit,
    onPlay: (String) -> Unit,
    onToggleFuriganaHint: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    val closeInt = remember { MutableInteractionSource() }
    val closePressed by closeInt.collectIsPressedAsState()
    val isGoldStreak = session.comboStreak >= 5
    val titleText = remember(session.mode, session.title, session.currentIndex) { compactLessonTitle(session) }

    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm)) {
        Box(
            modifier = Modifier
                .size(KanaSpacing.minTouchTarget)
                .iosPressScale(pressed = closePressed, reduceMotion = reduceMotion)
                .clip(CircleShape)
                .background(palette.studyPlate)
                .clickable(interactionSource = closeInt, indication = null, role = Role.Button, onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Icon(KanaIcons.Close, "Close lesson", tint = palette.inkPrimary, modifier = Modifier.size(KanaSpacing.inlineIconSize))
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
                Text(titleText, color = palette.inkSecondary, style = KanaType.footnote, maxLines = if (isAx) Int.MAX_VALUE else 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))

                if (session.comboStreak >= 2) {
                    Box(contentAlignment = Alignment.Center) {
                        Row(
                            modifier = Modifier.clip(CircleShape).background(if (isGoldStreak) palette.brandSoft else palette.elevatedL2).padding(horizontal = KanaSpacing.sm, vertical = KanaSpacing.xxs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xxs),
                        ) {
                            CandyEmblem(kind = CandyEmblemKind.FLAME, size = KanaSpacing.iconSm)
                            Text("${session.comboStreak}x", color = if (isGoldStreak) palette.brandInk else palette.inkPrimary, style = KanaType.caption1.copy(fontWeight = FontWeight.Black).tabular(), maxLines = if (isAx) Int.MAX_VALUE else 1)
                        }
                        MicroBurstLottieOverlay(KanaLottieAssets.STREAK_HALO_BURST, streakBurstTrigger, KanaMotion.BURST_STREAK_MS, Modifier.size(KanaSpacing.burstStreakSize))
                    }
                }

                val counter = if (session.mode == LessonMode.SPEED_ROUND) "${session.speedSecondsLeft}s" else "${(session.currentIndex + 1).coerceAtMost(session.questions.size)}/${session.questions.size}"
                Text(
                    text = counter,
                    color = if (session.mode == LessonMode.SPEED_ROUND && session.speedSecondsLeft <= 10) palette.ankiLearnRed else palette.inkSecondary,
                    style = KanaType.footnote.tabular(),
                    maxLines = if (isAx) Int.MAX_VALUE else 1,
                )
            }
            val fillFrac = if (session.mode == LessonMode.SPEED_ROUND) (session.speedSecondsLeft / 60f).coerceIn(0f, 1f) else progress
            LessonProgressBarR43(fillFrac, progressPulseTrigger, isGoldStreak)
        }

        if (!audioKey.isNullOrBlank()) {
            val audioInt = remember { MutableInteractionSource() }
            val audioPressed by audioInt.collectIsPressedAsState()
            Box(
                modifier = Modifier
                    .size(KanaSpacing.minTouchTarget)
                    .iosPressScale(pressed = audioPressed, reduceMotion = reduceMotion)
                    .clip(CircleShape)
                    .background(if (slowMode) palette.brandSoft else palette.studyPlate)
                    .clickable(interactionSource = audioInt, indication = null, role = Role.Button) { onPlay(audioKey) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(KanaIcons.Speaker, if (slowMode) "Play slow audio" else "Play audio", tint = if (slowMode) palette.brandInk else palette.inkPrimary, modifier = Modifier.size(KanaSpacing.inlineIconSize))
            }
        }

        if (supportsFuriganaHint) {
            val hintInt = remember { MutableInteractionSource() }
            val hintPressed by hintInt.collectIsPressedAsState()
            Box(
                modifier = Modifier
                    .size(KanaSpacing.minTouchTarget)
                    .iosPressScale(pressed = hintPressed, reduceMotion = reduceMotion)
                    .clip(CircleShape)
                    .background(if (furiganaRevealed) palette.indigoSoft else palette.studyPlate)
                    .clickable(interactionSource = hintInt, indication = null, role = Role.Button, onClick = onToggleFuriganaHint)
                    .semantics(mergeDescendants = true) {
                        contentDescription = if (furiganaRevealed) "Hide reading hint" else "Show reading hint"
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("ふ", color = if (furiganaRevealed) palette.indigo else palette.inkSecondary, style = KanaType.subhead.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Black))
            }
        }
    }
}

@Composable
private fun LessonProgressBarR43(fillFraction: Float, pulseTrigger: Int, isGoldStreak: Boolean) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val pulseProgress = remember { Animatable(1f) }
    val fillColor = if (isGoldStreak) palette.brandFill else palette.gameGoodFill

    LaunchedEffect(pulseTrigger, reduceMotion) {
        if (!reduceMotion && pulseTrigger > 0) {
            pulseProgress.snapTo(0f)
            pulseProgress.animateTo(1f, tween(durationMillis = KanaMotion.PROGRESS_PULSE_MS, easing = KanaMotion.fastOutEasing))
        }
    }

    Box(modifier = Modifier.fillMaxWidth().height(KanaSpacing.progressTipPulse), contentAlignment = Alignment.CenterStart) {
        Box(modifier = Modifier.fillMaxWidth().height(KanaSpacing.progressBarLesson).clip(CircleShape).background(palette.wakeUnlit)) {
            Box(modifier = Modifier.fillMaxWidth(fillFraction.coerceIn(0f, 1f)).height(KanaSpacing.progressBarLesson).clip(CircleShape).background(fillColor))
        }
        val p = pulseProgress.value
        if (!reduceMotion && p < 1f && fillFraction > 0.01f) {
            Canvas(modifier = Modifier.fillMaxWidth().height(KanaSpacing.progressTipPulse)) {
                val tipX = (size.width * fillFraction.coerceIn(0f, 1f)).coerceIn(size.height * 0.5f, size.width - size.height * 0.5f)
                val r = size.height * 0.48f * (0.35f + 0.65f * p)
                drawCircle(fillColor.copy(alpha = (1f - p) * KanaAlphas.pulseRingStart), radius = r, center = Offset(tipX, size.height * 0.5f), style = Stroke(width = KanaSpacing.strokeActive.toPx()))
            }
        }
    }
}

@Composable
internal fun UnifiedStudioAudioPill(slowMode: Boolean, onPlay: () -> Unit, onToggleSlow: () -> Unit) {
    val palette = KanaThemeTokens.palette
    LiquidGlassHeaderPill(contentPadding = PaddingValues(horizontal = KanaSpacing.xs, vertical = KanaSpacing.none)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
            Box(
                modifier = Modifier.defaultMinSize(minWidth = KanaSpacing.minTouchTarget, minHeight = KanaSpacing.minTouchTarget).clip(CircleShape).clickable(role = Role.Button, onClick = onPlay).padding(horizontal = KanaSpacing.smPlus),
                contentAlignment = Alignment.Center,
            ) {
                Icon(KanaIcons.Speaker, "Play audio", tint = palette.inkPrimary, modifier = Modifier.size(KanaSpacing.closeGlyphSize))
            }
            Box(modifier = Modifier.width(KanaSpacing.hairline).height(KanaSpacing.inlineIconSize).background(palette.divider))
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = KanaSpacing.minTouchTarget, minHeight = KanaSpacing.minTouchTarget)
                    .clip(CircleShape)
                    .background(if (slowMode) palette.brandSoft else Color.Transparent)
                    .clickable(role = Role.Button, onClick = onToggleSlow)
                    .semantics(mergeDescendants = true) {
                        contentDescription = if (slowMode) "Slow audio 0.75x, on" else "Slow audio 0.75x, off"
                    }
                    .padding(horizontal = KanaSpacing.smPlus),
                contentAlignment = Alignment.Center,
            ) {
                Text("0.75x", color = if (slowMode) palette.brandInk else palette.inkSecondary, style = KanaType.footnote.copy(fontWeight = FontWeight.Bold).tabular())
            }
        }
    }
}

@Composable
internal fun PromptHeaderTag(label: String, isReask: Boolean, isSpiralReview: Boolean = false) {
    val palette = KanaThemeTokens.palette
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm)) {
        Text(label, color = palette.inkPrimary, style = KanaType.headline, maxLines = if (isAx) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis)
        if (isReask) {
            Box(modifier = Modifier.clip(CircleShape).background(palette.brandSoft).padding(horizontal = KanaSpacing.sm, vertical = KanaSpacing.xxs)) {
                Text("Retry", color = palette.brandInk, style = KanaType.caption1.copy(fontWeight = FontWeight.Bold))
            }
        } else if (isSpiralReview) {
            Box(modifier = Modifier.clip(CircleShape).background(palette.ankiNewBlueSoft).padding(horizontal = KanaSpacing.sm, vertical = KanaSpacing.xxs)) {
                Text("Spiral", color = palette.ankiNewBlue, style = KanaType.caption1.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

private fun compactLessonTitle(session: LessonSessionState): String = when (session.mode) {
    LessonMode.SPEED_ROUND -> "60s sprint"
    LessonMode.DIAGNOSTIC -> when {
        session.currentIndex < 10 -> "First 10"
        session.currentIndex < 20 -> "Middle 10"
        else -> "Final 10"
    }
    else -> {
        val raw = session.title.trim()
        val split = raw.substringBefore(" · ").trim()
        if (raw.length <= 20) raw else split.ifBlank { raw }
    }
}
