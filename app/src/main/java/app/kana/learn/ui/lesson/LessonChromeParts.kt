package app.kana.learn.ui.lesson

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.kana.learn.model.LessonMode
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.glass.LiquidGlassHeaderPill
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.ComboStreakBadge
import app.kana.learn.ui.motion.InkSparkBurst
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.tabular

/**
 * Compact Apple-styled lesson header bar keeping titles crisp without truncation:
 * [Close] + [Concise Title | ComboStreakBadge + InkSparkBurst | Counter + Progress] + [Audio Icon] + [ふ Hint].
 */
@Composable
internal fun LessonTopBar(
    session: LessonSessionState,
    progress: Float,
    audioKey: String?,
    slowMode: Boolean,
    supportsFuriganaHint: Boolean,
    furiganaRevealed: Boolean,
    comboSparkTrigger: Int,
    onClose: () -> Unit,
    onPlay: (String) -> Unit,
    onToggleFuriganaHint: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val closeInteraction = remember { MutableInteractionSource() }
    val closePressed by closeInteraction.collectIsPressedAsState()
    val titleText = remember(session.mode, session.title, session.currentIndex) {
        compactLessonTitle(session)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .iosPressScale(pressed = closePressed)
                .clip(CircleShape)
                .background(palette.studyPlate)
                .clickable(
                    interactionSource = closeInteraction,
                    indication = null,
                    role = Role.Button,
                    onClick = onClose,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = KanaIcons.Close,
                contentDescription = "Close lesson",
                tint = palette.inkPrimary,
                modifier = Modifier.size(20.dp),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = titleText,
                    color = palette.inkSecondary,
                    style = KanaType.footnote,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                Box(contentAlignment = Alignment.Center) {
                    ComboStreakBadge(streak = session.comboStreak)
                    InkSparkBurst(
                        triggerKey = comboSparkTrigger,
                        color = palette.vermilion,
                        secondaryColor = palette.amber,
                        radius = 30.dp,
                    )
                }

                val counter = if (session.mode == LessonMode.SPEED_ROUND) {
                    "${session.speedSecondsLeft}s"
                } else {
                    "${(session.currentIndex + 1).coerceAtMost(session.questions.size)}/${session.questions.size}"
                }
                Text(
                    text = counter,
                    color = if (session.mode == LessonMode.SPEED_ROUND && session.speedSecondsLeft <= 10) {
                        palette.vermilion
                    } else {
                        palette.inkSecondary
                    },
                    style = KanaType.footnote.tabular(),
                    maxLines = 1,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(palette.wakeUnlit),
            ) {
                val fillFrac = if (session.mode == LessonMode.SPEED_ROUND) {
                    (session.speedSecondsLeft / 60f).coerceIn(0f, 1f)
                } else {
                    progress
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fillFrac)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(palette.vermilion),
                )
            }
        }

        if (!audioKey.isNullOrBlank()) {
            val audioInteraction = remember { MutableInteractionSource() }
            val audioPressed by audioInteraction.collectIsPressedAsState()
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .iosPressScale(pressed = audioPressed)
                    .clip(CircleShape)
                    .background(if (slowMode) palette.vermilionSoft else palette.studyPlate)
                    .clickable(
                        interactionSource = audioInteraction,
                        indication = null,
                        role = Role.Button,
                    ) { onPlay(audioKey) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = KanaIcons.Speaker,
                    contentDescription = if (slowMode) "Play slow audio" else "Play audio",
                    tint = if (slowMode) palette.vermilion else palette.inkPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        if (supportsFuriganaHint) {
            val hintInteraction = remember { MutableInteractionSource() }
            val hintPressed by hintInteraction.collectIsPressedAsState()
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .iosPressScale(pressed = hintPressed)
                    .clip(CircleShape)
                    .background(if (furiganaRevealed) palette.indigoSoft else palette.studyPlate)
                    .clickable(
                        interactionSource = hintInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = onToggleFuriganaHint,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "ふ",
                    color = if (furiganaRevealed) palette.indigo else palette.inkSecondary,
                    style = KanaType.subhead.copy(
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Black,
                    ),
                )
            }
        }
    }
}

@Composable
internal fun UnifiedStudioAudioPill(
    slowMode: Boolean,
    onPlay: () -> Unit,
    onToggleSlow: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    LiquidGlassHeaderPill(contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onPlay)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = KanaIcons.Speaker,
                    contentDescription = "Play audio",
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Box(
                modifier = Modifier
                    .width(0.5.dp)
                    .height(20.dp)
                    .background(palette.divider),
            )
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(CircleShape)
                    .background(if (slowMode) palette.vermilionSoft else Color.Transparent)
                    .clickable(role = Role.Button, onClick = onToggleSlow)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "0.75x",
                    color = if (slowMode) palette.vermilion else palette.inkSecondary,
                    style = KanaType.footnote.copy(fontWeight = FontWeight.Bold).tabular(),
                )
            }
        }
    }
}

@Composable
internal fun PromptHeaderTag(
    label: String,
    isReask: Boolean,
    isSpiralReview: Boolean = false,
) {
    val palette = KanaThemeTokens.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            color = palette.inkSecondary,
            style = KanaType.subhead.copy(
                fontFamily = ZenMaruFamily,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (isReask) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.amberSoft)
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "Retry",
                    color = palette.amber,
                    style = KanaType.caption1.copy(fontWeight = FontWeight.Bold),
                )
            }
        } else if (isSpiralReview) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.ankiNewBlueSoft)
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "Spiral",
                    color = palette.ankiNewBlue,
                    style = KanaType.caption1.copy(fontWeight = FontWeight.Bold),
                )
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
