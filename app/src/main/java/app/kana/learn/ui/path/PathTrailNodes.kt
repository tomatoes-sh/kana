package app.kana.learn.ui.path

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.kana.learn.ui.components.HankoStamp
import app.kana.learn.ui.components.staggeredSpringReveal
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.tabular

private val TRAIL_X_FRACTIONS = floatArrayOf(0.20f, 0.40f, 0.80f, 0.40f)

private fun trailFractionFor(index: Int): Float =
    TRAIL_X_FRACTIONS[index.mod(TRAIL_X_FRACTIONS.size)]

@Composable
internal fun WindingTrailUnitRow(
    unit: PathUnitNodeUi,
    rowIndex: Int,
    isFirstInChapter: Boolean,
    isLastInChapter: Boolean,
    onUnitClick: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val currFrac = trailFractionFor(rowIndex)
    val prevFrac = if (isFirstInChapter) currFrac else trailFractionFor(rowIndex - 1)
    val nextFrac = if (isLastInChapter) currFrac else trailFractionFor(rowIndex + 1)
    val rowHeight = if (unit.isActive) 152.dp else 110.dp
    val medallionCenterYDp = 48.dp
    val medallionBoxDp = 76.dp

    val spineCompletedColor = palette.matcha.copy(alpha = 0.80f)
    val spineMutedColor = palette.divider

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(rowHeight)
            .staggeredSpringReveal(index = rowIndex, key = unit.id),
    ) {
        val totalWidthDp = maxWidth

        // C1-continuous Bezier spine meeting smoothly at midpoint X
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val centerY = medallionCenterYDp.toPx()
            val currX = w * currFrac
            val prevX = w * prevFrac
            val nextX = w * nextFrac
            val midPrevX = (prevX + currX) * 0.5f
            val midNextX = (currX + nextX) * 0.5f
            val strokeW = 3.dp.toPx()
            val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), 0f)

            if (!isFirstInChapter) {
                val topPath = Path().apply {
                    moveTo(midPrevX, 0f)
                    cubicTo(0.25f * prevX + 0.75f * currX, centerY * 0.25f, currX, centerY * 0.50f, currX, centerY)
                }
                drawPath(
                    path = topPath,
                    color = if (unit.completed || unit.isActive) spineCompletedColor else spineMutedColor,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round, pathEffect = if (unit.completed || unit.isActive) null else dash),
                )
            }

            if (!isLastInChapter) {
                val bottomSpan = h - centerY
                val bottomPath = Path().apply {
                    moveTo(currX, centerY)
                    cubicTo(currX, centerY + bottomSpan * 0.50f, 0.75f * currX + 0.25f * nextX, centerY + bottomSpan * 0.75f, midNextX, h)
                }
                drawPath(
                    path = bottomPath,
                    color = if (unit.completed) spineCompletedColor else spineMutedColor,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round, pathEffect = if (unit.completed) null else dash),
                )
            }
        }

        val copyOnRight = currFrac < 0.60f
        val medallionCenterXDp = totalWidthDp * currFrac

        Box(
            modifier = Modifier.offset(
                x = medallionCenterXDp - medallionBoxDp / 2,
                y = medallionCenterYDp - medallionBoxDp / 2,
            ),
        ) {
            UnitMedallionNode(
                unit = unit,
                stampOnStart = copyOnRight,
                onClick = onUnitClick,
            )
        }

        if (copyOnRight) {
            val copyStartDp = medallionCenterXDp + 48.dp
            val copyWidthDp = (totalWidthDp - copyStartDp - 2.dp).coerceAtLeast(132.dp)
            Column(
                modifier = Modifier
                    .offset(x = copyStartDp, y = 18.dp)
                    .width(copyWidthDp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                UnitNodeCopy(unit = unit, alignEnd = false)
            }
        } else {
            val copyWidthDp = (medallionCenterXDp - 48.dp).coerceAtLeast(132.dp)
            Column(
                modifier = Modifier
                    .offset(x = 2.dp, y = 18.dp)
                    .width(copyWidthDp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                UnitNodeCopy(unit = unit, alignEnd = true)
            }
        }

        if (unit.isActive) {
            val ctaInteraction = remember { MutableInteractionSource() }
            val ctaPressed by ctaInteraction.collectIsPressedAsState()
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
                    .defaultMinSize(minHeight = 48.dp)
                    .iosPressScale(pressed = ctaPressed, reduceMotion = reduceMotion)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.vermilion)
                    .clickable(
                        interactionSource = ctaInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = onUnitClick,
                    )
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Start Unit ${unit.number}",
                    color = Color.White,
                    style = KanaType.subhead.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
private fun UnitMedallionNode(
    unit: PathUnitNodeUi,
    stampOnStart: Boolean,
    onClick: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val haloPhase = if (unit.isActive && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "activeUnitHalo")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "haloPulse",
        )
        value
    } else {
        0f
    }

    val ringColor = when {
        unit.isActive -> palette.vermilion
        unit.completed -> palette.matcha
        else -> palette.divider
    }
    val fillColor = when {
        unit.isActive -> palette.vermilion
        unit.completed -> palette.studyPlate
        unit.isLocked -> palette.elevatedL2
        else -> palette.studyPlate
    }

    Box(
        modifier = Modifier
            .size(76.dp)
            .iosPressScale(pressed = pressed, reduceMotion = reduceMotion),
        contentAlignment = Alignment.Center,
    ) {
        // Animated current-node pulse ring (frozen cleanly under reduceMotion)
        if (unit.isActive) {
            val haloScale = if (reduceMotion) 1.08f else 1.0f + haloPhase * 0.18f
            val haloAlpha = if (reduceMotion) 0.22f else 0.34f - haloPhase * 0.20f
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .graphicsLayer {
                        scaleX = haloScale
                        scaleY = haloScale
                        alpha = haloAlpha
                    }
                    .border(width = 2.5.dp, color = palette.vermilion, shape = CircleShape)
                    .clip(CircleShape)
                    .background(palette.vermilion.copy(alpha = 0.25f)),
            )
        }

        // Tactile circular node (>= 48dp touch target)
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(fillColor)
                .border(
                    width = if (unit.isActive) 2.5.dp else if (unit.completed) 2.dp else 1.dp,
                    color = ringColor,
                    shape = CircleShape,
                )
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (unit.isLocked) {
                Icon(
                    imageVector = KanaIcons.Lock,
                    contentDescription = "Locked unit ${unit.number}",
                    tint = palette.inkMuted,
                    modifier = Modifier.size(20.dp),
                )
            } else {
                Text(
                    text = unit.number.toString(),
                    color = if (unit.isActive) Color.White else palette.inkPrimary,
                    style = KanaType.title3.copy(fontWeight = FontWeight.Black).tabular(),
                )
            }
        }

        // Vermilion 済 hanko seal on completed units
        if (unit.completed) {
            HankoStamp(
                text = "済",
                size = 28.dp,
                animateIn = true,
                rotationDeg = if (stampOnStart) -10f else 10f,
                modifier = Modifier
                    .align(if (stampOnStart) Alignment.TopStart else Alignment.TopEnd)
                    .offset(x = if (stampOnStart) (-2).dp else 2.dp, y = 2.dp),
            )
        }
    }
}

@Composable
private fun UnitNodeCopy(
    unit: PathUnitNodeUi,
    alignEnd: Boolean = false,
) {
    val palette = KanaThemeTokens.palette
    Text(
        text = unit.title,
        color = if (unit.isLocked) palette.inkMuted else palette.inkPrimary,
        style = KanaType.headline,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
    )
    Text(
        text = "${unit.focusLabel} · ${unit.estimatedMinutes} min",
        color = palette.inkSecondary,
        style = KanaType.footnote.tabular(),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
    )
}
