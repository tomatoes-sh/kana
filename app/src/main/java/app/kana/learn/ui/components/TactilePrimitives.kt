package app.kana.learn.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
 * Computes Apple HIG concentric corner radius (r_inner = outer - inset, floored at 8.dp)
 * so nested cards, media tiles, and pills share arc centers with their parent container.
 */
fun concentricRadius(outer: Dp, inset: Dp): Dp = (outer - inset).coerceAtLeast(8.dp)

/**
 * Borderless tonal study surface (#FFFFFF on #F4F1EA in Light; #1C1C1E / #2C2C2E on #000000 in Dark).
 * Separates hierarchy through true iOS tonal elevation rather than card-in-card borders or heavy shadows.
 * Kana, kanji, and reading prose sit here, never on translucent Liquid Glass.
 */
@Composable
fun StudyPlate(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    borderColor: Color? = Color.Transparent,
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val shape = RoundedCornerShape(cornerRadius)
    val fill = if (elevated) palette.studyPlateElevated else palette.studyPlate
    val stroke = borderColor ?: Color.Transparent
    val borderMod = if (stroke != Color.Transparent && stroke.alpha > 0f) {
        Modifier.border(width = 1.dp, color = stroke, shape = shape)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(fill)
            .then(borderMod)
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Tactile spring keycap with 0.96f press compression, >= 48dp touch target,
 * and interruptible KanaSprings.snappy physics (opacity-only feedback under Reduce Motion).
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
        animationSpec = KanaSprings.snappy,
        label = "keycapScale",
    )
    val pressAlpha by animateFloatAsState(
        targetValue = if (pressed && enabled && reduceMotion) 0.84f else 1f,
        animationSpec = tween(durationMillis = 140),
        label = "keycapAlpha",
    )
    val lipHeight by animateDpAsState(
        targetValue = if (pressed && enabled) 0.5.dp else 3.dp,
        animationSpec = KanaSprings.snappyOrFade(reduceMotion),
        label = "keycapLip",
    )

    val shape = RoundedCornerShape(cornerRadius)
    val effectiveFill = if (enabled) containerColor else containerColor.copy(alpha = 0.50f)
    val effectiveBorder = if (enabled) borderColor else borderColor.copy(alpha = 0.40f)
    val drawBorder = effectiveBorder != Color.Transparent && effectiveBorder.alpha > 0f
    val extrusionColor = lerp(
        effectiveFill,
        if (palette.isDark) Color(0xFF000000) else Color(0xFF14161C),
        if (palette.isDark) 0.46f else 0.20f,
    )
    val topSpecular = Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.34f)

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = pressAlpha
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
                if (drawBorder) {
                    drawRoundRect(
                        color = effectiveBorder,
                        topLeft = Offset(half, half),
                        size = Size((size.width - strokePx).coerceAtLeast(1f), (faceH - strokePx).coerceAtLeast(1f)),
                        cornerRadius = cr,
                        style = Stroke(width = strokePx),
                    )
                }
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
 * Tactile iOS-proportioned toggle switch with spring sliding thumb and >= 48dp touch target.
 */
@Composable
fun LiquidToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    activeColor: Color? = null,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val resolvedActive = activeColor ?: palette.vermilion

    val trackColor by animateColorAsState(
        targetValue = if (checked) resolvedActive else palette.wakeUnlit,
        animationSpec = tween(durationMillis = 180),
        label = "toggleTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 23.dp else 2.5.dp,
        animationSpec = KanaSprings.snappyOrFade(reduceMotion),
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
                .size(width = 51.dp, height = 31.dp)
                .clip(CircleShape)
                .background(trackColor.copy(alpha = if (enabled) 1f else 0.45f)),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(26.dp)
                    .shadow(if (palette.isDark) 1.dp else 2.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White),
            )
        }
    }
}

/**
 * Slide-to-confirm rail with interactive spring thumb physics, firm confirmation lock,
 * and tap-accessible fallback under Reduce Motion.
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
    val reduceMotion = LocalReduceMotion.current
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
            .border(1.dp, if (confirmed) accent else accent.copy(alpha = 0.32f), RoundedCornerShape(999.dp))
            .onSizeChanged { trackWidthPx = it.width.toFloat() }
            .then(
                if (reduceMotion && !confirmed) {
                    Modifier.clickable(role = Role.Button) {
                        confirmed = true
                        scope.launch {
                            dragX.snapTo(maxDragPx)
                            onConfirm()
                        }
                    }
                } else {
                    Modifier
                },
            ),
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
            fontSize = 15.sp,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(start = if (confirmed) 0.dp else 28.dp),
        )

        Box(
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .offset { IntOffset(dragX.value.roundToInt(), 0) }
                .size(thumbSizeDp)
                .shadow(if (palette.isDark) 2.dp else 4.dp, CircleShape)
                .clip(CircleShape)
                .background(if (confirmed) Color.White else accent)
                .pointerInput(confirmed, maxDragPx, reduceMotion) {
                    if (confirmed || reduceMotion) return@pointerInput
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { _, delta ->
                            val next = (dragX.value + delta).coerceIn(0f, maxDragPx)
                            scope.launch { dragX.snapTo(next) }
                        },
                        onDragEnd = {
                            if (dragX.value >= maxDragPx * 0.84f) {
                                confirmed = true
                                scope.launch {
                                    dragX.animateTo(maxDragPx, KanaSprings.snappy)
                                    onConfirm()
                                }
                            } else {
                                scope.launch {
                                    dragX.animateTo(0f, KanaSprings.smooth)
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                dragX.animateTo(0f, KanaSprings.smooth)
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
