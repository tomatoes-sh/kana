package app.kana.learn.ui.glass

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.kana.learn.ui.components.KanaSprings
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.LocalReduceMotion

/**
 * Floating iOS 26 Liquid Glass chrome surface reserved strictly for floating navigation bars,
 * header pills, and detached search/action controls (never content cards or glass-on-glass).
 *
 * - Under LocalReduceMotion == true: renders a crisp opaque semantic fallback surface
 *   (palette.studyPlate / tinted opaque surface + 0.5dp palette.divider hairline) with zero
 *   translucency, zero blur, and zero matchParentSize() wrappers.
 * - On Android 13+ (API 33+) real devices with motion enabled: drives live AGSL RuntimeShader
 *   bezel refraction and Fresnel specular rim lighting over true OLED charcoal / sunlit alabaster.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    tintColor: Color? = null,
    isTinted: Boolean = false,
    bezelWidthDp: Dp = 14.dp,
    refractStrength: Float = 0.72f,
    dispersion: Float = 0.52f,
    pressBoost: Float = 0f,
    elevation: Dp = 10.dp,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val isInspection = LocalInspectionMode.current
    val useAgsl = isAgslSupportedRuntime(isInspection, reduceMotion)
    val resolvedTint = tintColor ?: palette.glassTint
    val shape = RoundedCornerShape(cornerRadius)
    val density = LocalDensity.current
    var measuredSize by remember { mutableStateOf(IntSize.Zero) }

    // Strict Reduce Motion / Reduce Transparency opaque semantic fallback
    if (reduceMotion) {
        val opaqueFill = when {
            isTinted -> resolvedTint.copy(alpha = 1f)
            palette.isDark -> palette.studyPlate
            else -> palette.studyPlate
        }
        val opaqueRim = if (isTinted) {
            Color.White.copy(alpha = if (palette.isDark) 0.18f else 0.25f)
        } else {
            palette.divider
        }
        val shadowColor = if (palette.isDark) Color(0x88000000) else Color(0x1E14161C)

        Box(
            modifier = modifier
                .shadow(
                    elevation = elevation.coerceAtMost(6.dp),
                    shape = shape,
                    ambientColor = shadowColor,
                    spotColor = shadowColor,
                    clip = false,
                )
                .clip(shape)
                .background(opaqueFill)
                .border(width = 0.75.dp, color = opaqueRim, shape = shape)
                .padding(contentPadding),
            contentAlignment = contentAlignment,
            content = content,
        )
        return
    }

    val radiusPx = with(density) { cornerRadius.toPx() }
    val bezelPx = with(density) { bezelWidthDp.toPx() }
    val blurPx = with(density) { 8.dp.toPx() }

    val backdropEffect = remember(
        useAgsl, measuredSize, radiusPx, bezelPx, refractStrength,
        dispersion, isTinted, palette.isDark, resolvedTint, pressBoost,
    ) {
        if (useAgsl && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            measuredSize.width > 4 && measuredSize.height > 4
        ) {
            createBackdropLiquidGlassEffect(
                widthPx = measuredSize.width.toFloat(),
                heightPx = measuredSize.height.toFloat(),
                radiusPx = radiusPx,
                bezelWidthPx = bezelPx,
                refractStrength = refractStrength,
                dispersion = dispersion,
                blurPx = blurPx,
                isTinted = isTinted,
                isDark = palette.isDark,
                tintColor = resolvedTint,
                pressBoost = pressBoost,
            )
        } else {
            null
        }
    }

    val shadowColor = if (palette.isDark) Color(0x99000000) else Color(0x2214161C)

    // Draw frosted background and specular rim directly via drawWithCache/drawWithContent,
    // and measure API 33+ AGSL backdrop strictly from content bounds (zero matchParentSize() bugs).
    val surfaceModifier = modifier
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = shadowColor,
            spotColor = shadowColor,
            clip = false,
        )
        .clip(shape)
        .onSizeChanged { measuredSize = it }
        .drawWithCache {
            val baseTop = when {
                isTinted -> resolvedTint.copy(alpha = if (palette.isDark) 0.76f else 0.84f)
                palette.isDark -> Color(0xEB1C1C1E)
                else -> Color(0xF5FFFFFF)
            }
            val baseBottom = when {
                isTinted -> resolvedTint.copy(alpha = if (palette.isDark) 0.88f else 0.94f)
                palette.isDark -> Color(0xF4141416)
                else -> Color(0xFAF4F1EA)
            }
            val fillBrush = Brush.verticalGradient(listOf(baseTop, baseBottom))
            val meniscusBrush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.42f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.22f, size.height * 0.08f),
                radius = size.maxDimension.coerceAtLeast(1f) * 0.72f,
            )
            val agslRim = if (useAgsl && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                createSpecularRimBrush(
                    widthPx = size.width,
                    heightPx = size.height,
                    radiusPx = radiusPx,
                    bezelWidthPx = bezelPx,
                    dispersion = dispersion,
                    isDark = palette.isDark,
                    tintColor = resolvedTint,
                    pressBoost = pressBoost,
                )
            } else {
                null
            }
            val r = CornerRadius(radiusPx.coerceAtMost(size.minDimension / 2f))
            val rimGradient = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (palette.isDark) 0.34f else 0.92f),
                    Color.White.copy(alpha = if (palette.isDark) 0.08f else 0.26f),
                    Color.White.copy(alpha = if (palette.isDark) 0.16f else 0.14f),
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            )
            val outerStrokeColor = if (palette.isDark) Color.White.copy(alpha = 0.16f) else Color(0x1F14161C)
            val innerSheen = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = (if (palette.isDark) 0.08f else 0.32f) + pressBoost * 0.10f),
                    Color.Transparent,
                ),
                startY = 0f,
                endY = size.height * 0.46f,
            )

            onDrawWithContent {
                if (backdropEffect == null) {
                    drawRect(brush = fillBrush)
                    drawRect(brush = meniscusBrush)
                }
                drawContent()
                if (agslRim != null) {
                    drawRoundRect(brush = agslRim, cornerRadius = r)
                } else {
                    drawRoundRect(brush = innerSheen, cornerRadius = r)
                    drawRoundRect(
                        brush = rimGradient,
                        topLeft = Offset(1f, 1f),
                        size = Size((size.width - 2f).coerceAtLeast(1f), (size.height - 2f).coerceAtLeast(1f)),
                        cornerRadius = r,
                        style = Stroke(width = 1.4.dp.toPx()),
                    )
                }
                drawRoundRect(
                    color = outerStrokeColor,
                    topLeft = Offset(0.5f, 0.5f),
                    size = Size((size.width - 1f).coerceAtLeast(1f), (size.height - 1f).coerceAtLeast(1f)),
                    cornerRadius = r,
                    style = Stroke(width = 0.75.dp.toPx()),
                )
            }
        }

    if (backdropEffect == null) {
        Box(
            modifier = surfaceModifier.padding(contentPadding),
            contentAlignment = contentAlignment,
            content = content,
        )
    } else {
        Layout(
            modifier = surfaceModifier,
            content = {
                Box(
                    modifier = Modifier
                        .graphicsLayer { renderEffect = backdropEffect }
                        .drawWithCache {
                            val baseTop = when {
                                isTinted -> resolvedTint.copy(alpha = if (palette.isDark) 0.72f else 0.82f)
                                palette.isDark -> Color(0xEB1C1C1E)
                                else -> Color(0xF5FFFFFF)
                            }
                            val baseBottom = when {
                                isTinted -> resolvedTint.copy(alpha = if (palette.isDark) 0.86f else 0.92f)
                                palette.isDark -> Color(0xF4141416)
                                else -> Color(0xFAF4F1EA)
                            }
                            val fillBrush = Brush.verticalGradient(listOf(baseTop, baseBottom))
                            val meniscusBrush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.42f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.22f, size.height * 0.08f),
                                radius = size.maxDimension.coerceAtLeast(1f) * 0.72f,
                            )
                            onDrawBehind {
                                drawRect(brush = fillBrush)
                                drawRect(brush = meniscusBrush)
                            }
                        },
                )
                Box(
                    modifier = Modifier.padding(contentPadding),
                    contentAlignment = contentAlignment,
                    content = content,
                )
            },
        ) { measurables, constraints ->
            val contentPlaceable = measurables[1].measure(constraints)
            val width = maxOf(contentPlaceable.width, constraints.minWidth)
            val height = maxOf(contentPlaceable.height, constraints.minHeight)
            val backdropPlaceable = measurables[0].measure(Constraints.fixed(width, height))
            val contentOffset = contentAlignment.align(
                size = IntSize(contentPlaceable.width, contentPlaceable.height),
                space = IntSize(width, height),
                layoutDirection = layoutDirection,
            )
            layout(width, height) {
                backdropPlaceable.placeRelative(0, 0)
                contentPlaceable.placeRelative(contentOffset.x, contentOffset.y)
            }
        }
    }
}

/**
 * Tactile floating Liquid Glass pill for top header controls (track switchers, audio pills, filters).
 * Guarantees a minimum 48x48dp touch target when clickable and animates spring press compression
 * (opacity-only feedback and opaque semantic surface under Reduce Motion).
 */
@Composable
fun LiquidGlassHeaderPill(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    tintColor: Color? = null,
    isTinted: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null && !reduceMotion) 0.97f else 1f,
        animationSpec = KanaSprings.snappy,
        label = "glassPillScale",
    )
    val pressAlpha by animateFloatAsState(
        targetValue = if (pressed && onClick != null && reduceMotion) 0.84f else 1f,
        animationSpec = tween(durationMillis = 140),
        label = "glassPillAlpha",
    )
    val pressBoost = if (pressed && onClick != null) 0.85f else 0f

    val clickModifier = if (onClick != null) {
        Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
    } else {
        Modifier.defaultMinSize(minHeight = 44.dp)
    }

    LiquidGlassSurface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = pressAlpha
            }
            .then(clickModifier),
        cornerRadius = 999.dp,
        tintColor = tintColor,
        isTinted = isTinted,
        bezelWidthDp = 10.dp,
        refractStrength = 0.68f,
        dispersion = 0.45f,
        pressBoost = pressBoost,
        elevation = 6.dp,
        contentPadding = contentPadding,
    ) {
        Row(
            modifier = Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            content = content,
        )
    }
}
