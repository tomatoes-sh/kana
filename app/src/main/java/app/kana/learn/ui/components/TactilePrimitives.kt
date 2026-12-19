package app.kana.learn.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.ZenMaruFamily
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Cat 23: Solid porcelain (#FFFFFF) / Kyoto slate (#1A2030) high-contrast (>= 10:1) study surface.
 * Kana, kanji, and reading prose sit here, never on translucent glass.
 */
@Composable
fun StudyPlate(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    borderColor: Color? = null,
    cornerRadius: Dp = 22.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val shape = RoundedCornerShape(cornerRadius)
    val fill = if (elevated) palette.studyPlateElevated else palette.studyPlate
    val stroke = borderColor ?: palette.studyPlateBorder
    val shadowColor = if (palette.isDark) Color(0x6602050D) else Color(0x18171A21)

    Box(
        modifier = modifier
            .shadow(
                elevation = if (elevated) 6.dp else 2.dp,
                shape = shape,
                ambientColor = shadowColor,
                spotColor = shadowColor,
                clip = false,
            )
            .clip(shape)
            .background(fill)
            .border(width = 1.dp, color = stroke, shape = shape)
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Cat 23: Bencho tactile spring keycap with 0.96f press compression, >= 48dp touch target,
 * and crisp Spring(stiffness = 480f, dampingRatio = 0.72f) response.
 */
@Composable
fun SpringKeycap(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = KanaThemeTokens.palette.studyPlate,
    contentColor: Color = KanaThemeTokens.palette.inkPrimary,
    borderColor: Color = KanaThemeTokens.palette.studyPlateBorder,
    cornerRadius: Dp = 18.dp,
    pressedScale: Float = 0.96f,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reduceMotion) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "keycapScale",
    )
    val lipHeight by animateDpAsState(
        targetValue = if (pressed && enabled) 0.5.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "keycapLip",
    )

    val shape = RoundedCornerShape(cornerRadius)
    val effectiveFill = if (enabled) containerColor else containerColor.copy(alpha = 0.50f)
    val effectiveBorder = if (enabled) borderColor else borderColor.copy(alpha = 0.40f)
    val extrusionColor = lerp(
        effectiveFill,
        if (palette.isDark) Color(0xFF06080F) else Color(0xFF171A21),
        if (palette.isDark) 0.42f else 0.24f,
    )
    val topSpecular = Color.White.copy(alpha = if (palette.isDark) 0.16f else 0.34f)

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .drawBehind {
                val radiusPx = cornerRadius.toPx().coerceAtMost(size.minDimension * 0.5f)
                val cr = CornerRadius(radiusPx, radiusPx)
                val lipPx = lipHeight.toPx()
                val faceH = (size.height - lipPx).coerceAtLeast(1f)
                val strokePx = 1.dp.toPx()
                val half = strokePx * 0.5f

                // Physical bottom extrusion lip
                drawRoundRect(
                    color = extrusionColor,
                    cornerRadius = cr,
                )
                // Raised tactile keycap face
                drawRoundRect(
                    color = effectiveFill,
                    size = Size(size.width, faceH),
                    cornerRadius = cr,
                )
                // Subtle 1dp top specular rim
                val rimInset = radiusPx.coerceAtMost(size.width * 0.25f)
                drawLine(
                    color = topSpecular,
                    start = Offset(rimInset, strokePx),
                    end = Offset((size.width - rimInset).coerceAtLeast(rimInset), strokePx),
                    strokeWidth = strokePx,
                )
                // Crisp outer face border
                drawRoundRect(
                    color = effectiveBorder,
                    topLeft = Offset(half, half),
                    size = Size((size.width - strokePx).coerceAtLeast(1f), (faceH - strokePx).coerceAtLeast(1f)),
                    cornerRadius = cr,
                    style = Stroke(width = strokePx),
                )
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .padding(bottom = lipHeight)
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            content = content,
        )
    }
}

/**
 * Cat 23: Liquid crystal tactile toggle switch with spring sliding thumb and >= 48dp touch height.
 */
@Composable
fun LiquidToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current

    val trackColor by animateColorAsState(
        targetValue = if (checked) palette.vermilion else palette.wakeUnlit,
        label = "toggleTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 3.dp,
        animationSpec = if (reduceMotion) {
            spring(stiffness = Spring.StiffnessHigh)
        } else {
            spring(dampingRatio = 0.68f, stiffness = 500f)
        },
        label = "toggleThumb",
    )

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 52.dp, height = 30.dp)
                .clip(CircleShape)
                .background(trackColor.copy(alpha = if (enabled) 1f else 0.45f))
                .border(1.dp, palette.inkPrimary.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(24.dp)
                    .shadow(3.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color(0xFFFFFDF9))
                    .border(1.dp, Color.White, CircleShape),
            )
        }
    }
}

/**
 * Cat 23: Bencho slide-to-confirm rail with spring thumb physics and firm confirmation lock.
 */
@Composable
fun SlideToConfirm(
    label: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    confirmedLabel: String = "Confirmed",
    accentColor: Color? = null,
) {
    val palette = KanaThemeTokens.palette
    val accent = accentColor ?: palette.vermilion
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val thumbSizeDp = 46.dp
    val thumbSizePx = with(density) { thumbSizeDp.toPx() }
    val padPx = with(density) { 4.dp.toPx() }

    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    var confirmed by remember { mutableStateOf(false) }
    val dragX = remember { Animatable(0f) }

    val maxDragPx = (trackWidthPx - thumbSizePx - padPx * 2f).coerceAtLeast(1f)
    val ratio = (dragX.value / maxDragPx).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (confirmed) accent else palette.canvasAlt)
            .border(1.25.dp, if (confirmed) accent else accent.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
            .onSizeChanged { trackWidthPx = it.width.toFloat() },
        contentAlignment = Alignment.CenterStart,
    ) {
        if (!confirmed && ratio > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction = (0.14f + ratio * 0.86f).coerceIn(0f, 1f))
                    .clip(RoundedCornerShape(999.dp))
                    .background(accent.copy(alpha = 0.16f + ratio * 0.24f)),
            )
        }

        Text(
            text = if (confirmed) confirmedLabel else label,
            color = if (confirmed) Color.White else accent,
            fontFamily = ZenMaruFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(start = if (confirmed) 0.dp else 28.dp),
        )

        Box(
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .offset { IntOffset(dragX.value.roundToInt(), 0) }
                .size(thumbSizeDp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(if (confirmed) Color.White else accent)
                .pointerInput(confirmed, maxDragPx) {
                    if (confirmed) return@pointerInput
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, delta ->
                            val next = (dragX.value + delta).coerceIn(0f, maxDragPx)
                            scope.launch { dragX.snapTo(next) }
                        },
                        onDragEnd = {
                            if (dragX.value >= maxDragPx * 0.84f) {
                                confirmed = true
                                scope.launch {
                                    dragX.animateTo(maxDragPx, spring(dampingRatio = 0.72f, stiffness = 480f))
                                    onConfirm()
                                }
                            } else {
                                scope.launch {
                                    dragX.animateTo(0f, spring(dampingRatio = 0.68f, stiffness = 440f))
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                dragX.animateTo(0f, spring(dampingRatio = 0.68f, stiffness = 440f))
                            }
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (confirmed) KanaIcons.Check else KanaIcons.ChevronRight,
                contentDescription = label,
                tint = if (confirmed) accent else Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
