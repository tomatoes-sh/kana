package app.kana.learn.ui.path

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.ui.components.HankoStamp
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily

// Alternating spatial trail X fractions: left, center, right, center
private val TRAIL_X_FRACTIONS = floatArrayOf(0.22f, 0.50f, 0.78f, 0.50f)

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
    val currFrac = trailFractionFor(rowIndex)
    val prevFrac = if (isFirstInChapter) currFrac else trailFractionFor(rowIndex - 1)
    val nextFrac = if (isLastInChapter) currFrac else trailFractionFor(rowIndex + 1)
    val rowHeight = if (unit.isActive) 138.dp else 100.dp
    val medallionCenterYDp = 46.dp
    val medallionBoxDp = 66.dp

    val spineCompletedColor = palette.matcha.copy(alpha = 0.78f)
    val spineMutedColor = palette.studyPlateBorder

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(rowHeight),
    ) {
        val totalWidthDp = maxWidth

        // C1-continuous seamless Bezier spine meeting at midpoint X with vertical tangents on every row seam
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val centerY = medallionCenterYDp.toPx()
            val currX = w * currFrac
            val prevX = w * prevFrac
            val nextX = w * nextFrac
            val midPrevX = (prevX + currX) * 0.5f
            val midNextX = (currX + nextX) * 0.5f
            val strokeW = 3.5.dp.toPx()
            val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), 0f)

            if (!isFirstInChapter) {
                // Exact de Casteljau t=0.5 right half of C2-smooth S-curve from (prevX, -centerY) to (currX, centerY)
                val topPath = Path().apply {
                    moveTo(midPrevX, 0f)
                    cubicTo(
                        0.25f * prevX + 0.75f * currX,
                        centerY * 0.25f,
                        currX,
                        centerY * 0.50f,
                        currX,
                        centerY,
                    )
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
                // Exact de Casteljau t=0.5 left half matching the next row's tangent & curvature at midNextX
                val bottomPath = Path().apply {
                    moveTo(currX, centerY)
                    cubicTo(
                        currX,
                        centerY + bottomSpan * 0.50f,
                        0.75f * currX + 0.25f * nextX,
                        centerY + bottomSpan * 0.75f,
                        midNextX,
                        h,
                    )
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

        // Medallion centered strictly on (totalWidthDp * currFrac, medallionCenterYDp)
        val medallionCenterXDp = totalWidthDp * currFrac
        Box(
            modifier = Modifier.offset(
                x = medallionCenterXDp - medallionBoxDp / 2,
                y = medallionCenterYDp - medallionBoxDp / 2,
            ),
        ) {
            UnitMedallionNode(unit = unit, onClick = onUnitClick)
        }

        // Copy placed cleanly on the wider open side of the trail with 2-line title budget
        val copyOnRight = currFrac < 0.60f
        if (copyOnRight) {
            val copyStartDp = medallionCenterXDp + 40.dp
            val copyWidthDp = (totalWidthDp - copyStartDp - 2.dp).coerceAtLeast(108.dp)
            Column(
                modifier = Modifier
                    .offset(x = copyStartDp, y = 18.dp)
                    .width(copyWidthDp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                UnitNodeCopy(unit = unit, alignEnd = false)
            }
        } else {
            val copyWidthDp = (medallionCenterXDp - 42.dp).coerceAtLeast(120.dp)
            Column(
                modifier = Modifier
                    .offset(x = 2.dp, y = 18.dp)
                    .width(copyWidthDp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                UnitNodeCopy(unit = unit, alignEnd = true)
            }
        }

        // Single active node CTA anchored cleanly below medallion
        if (unit.isActive) {
            SpringKeycap(
                onClick = onUnitClick,
                containerColor = palette.vermilion,
                contentColor = Color.White,
                borderColor = palette.vermilion,
                cornerRadius = 999.dp,
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp),
            ) {
                Text(
                    text = "Start Unit ${unit.number}",
                    color = Color.White,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                )
            }
        }
    }
}

@Composable
private fun UnitMedallionNode(
    unit: PathUnitNodeUi,
    onClick: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val ringColor = when {
        unit.isActive -> palette.vermilion
        unit.completed -> palette.matcha
        else -> palette.studyPlateBorder
    }
    val fillColor = when {
        unit.isActive -> palette.vermilion
        unit.completed -> palette.studyPlateElevated
        unit.isLocked -> palette.canvasAlt
        else -> palette.studyPlate
    }
    val lipColor = when {
        unit.isActive -> palette.vermilion.copy(alpha = 0.65f)
        unit.completed -> palette.matcha.copy(alpha = 0.45f)
        else -> palette.divider
    }

    Box(modifier = Modifier.size(66.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .offset(y = 4.dp)
                .clip(CircleShape)
                .background(lipColor),
        )
        Box(
            modifier = Modifier
                .size(60.dp)
                .shadow(if (unit.isActive) 8.dp else 2.dp, CircleShape)
                .clip(CircleShape)
                .background(fillColor)
                .border(width = if (unit.isActive) 2.5.dp else 1.5.dp, color = ringColor, shape = CircleShape)
                .clickable(role = Role.Button, onClick = onClick),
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
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
        }
        if (unit.completed) {
            HankoStamp(
                text = "済",
                size = 26.dp,
                animateIn = false,
                rotationDeg = -10f,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-3).dp),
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
        fontFamily = ZenMaruFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.5.sp,
        lineHeight = 17.sp,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
    )
    Text(
        text = "${unit.focusLabel} · ${unit.estimatedMinutes} min",
        color = palette.inkSecondary,
        fontFamily = ZenKakuFamily,
        fontSize = 11.5.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
        style = TextStyle(fontFeatureSettings = "tnum"),
    )
}
