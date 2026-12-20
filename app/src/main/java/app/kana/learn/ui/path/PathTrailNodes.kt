package app.kana.learn.ui.path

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import app.kana.learn.ui.components.HankoStamp
import app.kana.learn.ui.components.TactilePuckButton
import app.kana.learn.ui.components.staggeredSpringReveal
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaMotion
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.tabular
import app.kana.learn.ui.theme.tactileColors
import kotlin.math.roundToInt

private val TRAIL_X_FRACTIONS = floatArrayOf(0.22f, 0.42f, 0.78f, 0.42f)

private fun trailFractionFor(index: Int): Float =
    TRAIL_X_FRACTIONS[index.mod(TRAIL_X_FRACTIONS.size)]

/**
 * Winding Duolingo-grade spatial trail row with C1-continuous Bezier spine,
 * 3D Cylinder-Beveled TactilePuckButton (74dp + 6dp lip), and R8.2 sinusoidal
 * floating "Start" tooltip (-3dp <-> +4dp, 1400ms; static 0dp under Reduce Motion).
 */
@Composable
internal fun WindingTrailUnitRow(
    unit: PathUnitNodeUi,
    rowIndex: Int,
    isFirstInChapter: Boolean,
    isLastInChapter: Boolean,
    onUnitClick: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    val currFrac = trailFractionFor(rowIndex)
    val prevFrac = if (isFirstInChapter) currFrac else trailFractionFor(rowIndex - 1)
    val nextFrac = if (isLastInChapter) currFrac else trailFractionFor(rowIndex + 1)
    val rowHeight = when {
        unit.isActive && isAx -> KanaSpacing.pathActiveRowHeightAx
        unit.isActive -> KanaSpacing.pathActiveRowHeight
        isAx -> KanaSpacing.pathRowHeightAx
        else -> KanaSpacing.pathRowHeight
    }
    val medallionCenterYDp = if (unit.isActive) KanaSpacing.pathActiveMedallionCenterY else KanaSpacing.pathMedallionCenterY
    val copyTopDp = if (unit.isActive) KanaSpacing.pathActiveCopyTopOffset else KanaSpacing.pathCopyTopOffset

    val spineCompletedColor = palette.gameGoodLip.copy(alpha = KanaAlphas.spineCompleted)
    val spineMutedColor = palette.divider

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(rowHeight)
            .staggeredSpringReveal(index = rowIndex, key = unit.id),
    ) {
        val totalWidthDp = maxWidth

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val centerY = medallionCenterYDp.toPx()
            val currX = w * currFrac
            val prevX = w * prevFrac
            val nextX = w * nextFrac
            val midPrevX = (prevX + currX) * 0.5f
            val midNextX = (currX + nextX) * 0.5f
            val strokeW = KanaSpacing.pathSpineStroke.toPx()
            val dash = PathEffect.dashPathEffect(floatArrayOf(strokeW * 4f, strokeW * 3f), 0f)

            if (!isFirstInChapter) {
                val topPath = Path().apply {
                    moveTo(midPrevX, 0f)
                    cubicTo(0.25f * prevX + 0.75f * currX, centerY * 0.25f, currX, centerY * 0.50f, currX, centerY)
                }
                drawPath(
                    path = topPath,
                    color = if (unit.completed || unit.isActive) spineCompletedColor else spineMutedColor,
                    style = Stroke(
                        width = strokeW,
                        cap = StrokeCap.Round,
                        pathEffect = if (unit.completed || unit.isActive) null else dash,
                    ),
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
                    style = Stroke(
                        width = strokeW,
                        cap = StrokeCap.Round,
                        pathEffect = if (unit.completed) null else dash,
                    ),
                )
            }
        }

        val copyOnRight = currFrac < 0.60f
        val medallionCenterXDp = totalWidthDp * currFrac

        if (unit.isActive) {
            StartTooltipBadge(
                modifier = Modifier.offset(
                    x = (medallionCenterXDp - KanaSpacing.emblemInlineSize).coerceAtLeast(KanaSpacing.xxs),
                    y = KanaSpacing.pathTooltipTopPad,
                ),
            )
        }

        Box(
            modifier = Modifier.offset(
                x = medallionCenterXDp - KanaSpacing.puckHalfDiameter,
                y = medallionCenterYDp - KanaSpacing.puckHalfTotalHeight,
            ),
        ) {
            UnitPuckNode(
                unit = unit,
                stampOnStart = copyOnRight,
                onClick = onUnitClick,
            )
        }

        if (copyOnRight) {
            val copyStartDp = medallionCenterXDp + KanaSpacing.pathCopyOffsetFromCenter
            val copyWidthDp = (totalWidthDp - copyStartDp - KanaSpacing.xxs).coerceAtLeast(KanaSpacing.pathCopyMinWidth)
            Column(
                modifier = Modifier
                    .offset(x = copyStartDp, y = copyTopDp)
                    .width(copyWidthDp),
                verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs),
            ) {
                UnitNodeCopy(unit = unit, alignEnd = false)
            }
        } else {
            val copyWidthDp = (medallionCenterXDp - KanaSpacing.pathCopyOffsetFromCenter).coerceAtLeast(KanaSpacing.pathCopyMinWidth)
            Column(
                modifier = Modifier
                    .offset(x = KanaSpacing.xxs, y = copyTopDp)
                    .width(copyWidthDp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs),
            ) {
                UnitNodeCopy(unit = unit, alignEnd = true)
            }
        }
    }
}

@Composable
private fun StartTooltipBadge(
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val density = LocalDensity.current
    val bobOffsetPx = if (reduceMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "r82StartTooltipBob")
        val upPx = with(density) { KanaSpacing.pathTooltipBobUp.toPx() }
        val downPx = with(density) { KanaSpacing.pathTooltipBobDown.toPx() }
        val animated by transition.animateFloat(
            initialValue = upPx,
            targetValue = downPx,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = KanaMotion.TOOLTIP_BOB_MS,
                    easing = KanaMotion.sinusoidalEasing,
                ),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "startTooltipY",
        )
        animated
    }

    val shape = RoundedCornerShape(KanaRadii.pill)
    Box(
        modifier = modifier
            .offset { IntOffset(0, bobOffsetPx.roundToInt()) }
            .clip(shape)
            .background(palette.studyPlate)
            .border(KanaSpacing.strokeActive, palette.brandFill, shape)
            .clearAndSetSemantics {}
            .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Start",
            color = palette.brandInk,
            style = KanaType.footnote.copy(fontWeight = FontWeight.Bold),
        )
    }
}

@Composable
private fun UnitPuckNode(
    unit: PathUnitNodeUi,
    stampOnStart: Boolean,
    onClick: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val tone = when {
        unit.isActive -> KanaButtonTone.BRAND_YUZU
        unit.completed -> KanaButtonTone.GOOD_GREEN
        else -> KanaButtonTone.SURFACE_ELEVATED
    }

    Box(contentAlignment = Alignment.Center) {
        TactilePuckButton(
            onClick = onClick,
            colors = palette.tactileColors(tone),
            diameter = KanaSpacing.puckDiameter,
            lipDepth = KanaSpacing.bevelLipPuck,
        ) { fg ->
            when {
                unit.isLocked -> Icon(
                    imageVector = KanaIcons.Lock,
                    contentDescription = "Locked unit ${unit.number}",
                    tint = palette.inkMuted,
                    modifier = Modifier.size(KanaSpacing.iconNav),
                )
                unit.completed -> Icon(
                    imageVector = KanaIcons.Check,
                    contentDescription = "Completed unit ${unit.number}",
                    tint = fg,
                    modifier = Modifier.size(KanaSpacing.section),
                )
                else -> Text(
                    text = unit.number.toString(),
                    color = fg,
                    style = KanaType.title2.copy(fontWeight = FontWeight.Black).tabular(),
                )
            }
        }

        if (unit.completed) {
            HankoStamp(
                text = "済",
                size = KanaSpacing.pathHankoBadge,
                animateIn = true,
                rotationDeg = if (stampOnStart) -10f else 10f,
                modifier = Modifier
                    .align(if (stampOnStart) Alignment.TopStart else Alignment.TopEnd)
                    .offset(x = if (stampOnStart) -KanaSpacing.xxs else KanaSpacing.xxs, y = KanaSpacing.xxs),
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
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    Text(
        text = unit.title,
        color = if (unit.isLocked) palette.inkMuted else palette.inkPrimary,
        style = KanaType.headline,
        maxLines = if (isAx) Int.MAX_VALUE else 2,
        overflow = TextOverflow.Ellipsis,
        textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
    )
    Text(
        text = "${unit.focusLabel} · ${unit.estimatedMinutes} min",
        color = palette.inkSecondary,
        style = KanaType.footnote.tabular(),
        maxLines = if (isAx) Int.MAX_VALUE else 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
    )
}
