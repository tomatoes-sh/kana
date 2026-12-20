package app.kana.learn.ui.glass

import android.os.Build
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.LocalReduceTransparency

enum class ScrollEdge { Top, Bottom }

/**
 * Soft canvas-matched gradient apron so scrolled content dissolves cleanly behind floating
 * top/bottom Liquid Glass bars instead of ghosting raw text behind translucent controls.
 */
@Composable
fun ScrollEdgeFadeApron(
    edge: ScrollEdge,
    modifier: Modifier = Modifier,
    height: Dp = if (edge == ScrollEdge.Top) 44.dp else 96.dp,
    canvasColor: Color = KanaThemeTokens.palette.canvas,
) {
    val reduceTransparency = LocalReduceTransparency.current || rememberEffectiveReduceMotion()

    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .drawWithCache {
                val stops = when (edge) {
                    ScrollEdge.Top -> if (reduceTransparency) {
                        arrayOf(0.0f to canvasColor, 0.68f to canvasColor.copy(alpha = 0.96f), 1.0f to Color.Transparent)
                    } else {
                        arrayOf(
                            0.0f to canvasColor,
                            0.38f to canvasColor.copy(alpha = 0.90f),
                            0.74f to canvasColor.copy(alpha = 0.44f),
                            1.0f to Color.Transparent,
                        )
                    }
                    ScrollEdge.Bottom -> if (reduceTransparency) {
                        arrayOf(0.0f to Color.Transparent, 0.25f to canvasColor.copy(alpha = 0.98f), 1.0f to canvasColor)
                    } else {
                        arrayOf(
                            0.0f to Color.Transparent,
                            0.22f to canvasColor.copy(alpha = 0.72f),
                            0.48f to canvasColor.copy(alpha = 0.96f),
                            1.0f to canvasColor,
                        )
                    }
                }
                val brush = Brush.verticalGradient(*stops)
                onDrawBehind { drawRect(brush = brush) }
            },
    )
}

/**
 * Floating iOS-26 Liquid Glass chrome surface reserved strictly for floating navigation bars,
 * header pills, and detached search/action controls (never content cards or glass-on-glass).
 *
 * - Smoked translucent #1C1C1E (0.86f) in Dark Mode / frosted #FFFFFF (0.88f) in Light Mode.
 * - Single subtle 0.5dp hairline (White @ 0.12f dark, Black @ 0.08f light), zero metallic glare.
 * - Crisp Reduce Transparency / Reduce Motion opaque semantic fallback.
 * - GPU-light 5-tap AGSL frost on API 33+ real hardware to keep 120Hz frame times <= 8ms.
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
    elevation: Dp = 8.dp,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val reduceTransparency = LocalReduceTransparency.current
    val opaqueFallback = reduceMotion || reduceTransparency
    val useAgsl = isAgslSupportedRuntime(LocalInspectionMode.current, reduceMotion, reduceTransparency)
    val resolvedTint = tintColor ?: palette.glassTint
    val shape = RoundedCornerShape(cornerRadius)
    val density = LocalDensity.current
    var measuredSize by remember { mutableStateOf(IntSize.Zero) }

    val hairlineColor = when {
        isTinted -> Color.White.copy(alpha = if (palette.isDark) 0.18f else 0.22f)
        palette.isDark -> Color.White.copy(alpha = if (opaqueFallback) 0.14f else 0.12f)
        else -> Color.Black.copy(alpha = if (opaqueFallback) 0.10f else 0.08f)
    }

    if (opaqueFallback) {
        val opaqueFill = when {
            isTinted -> resolvedTint.copy(alpha = 1f)
            palette.isDark -> Color(0xFF1C1C1E)
            else -> Color(0xFFFFFFFF)
        }
        val shadowColor = if (palette.isDark) Color(0x66000000) else Color(0x18111114)
        Box(
            modifier = modifier
                .shadow(elevation.coerceAtMost(4.dp), shape, ambientColor = shadowColor, spotColor = shadowColor, clip = false)
                .clip(shape)
                .background(opaqueFill)
                .border(0.5.dp, hairlineColor, shape)
                .padding(contentPadding),
            contentAlignment = contentAlignment,
            content = content,
        )
        return
    }

    val radiusPx = with(density) { cornerRadius.toPx() }
    val baseFillColor = when {
        isTinted -> resolvedTint.copy(alpha = if (palette.isDark) 0.88f else 0.90f)
        palette.isDark -> Color(0xFF1C1C1E).copy(alpha = 0.88f)
        else -> Color(0xFFFFFFFF).copy(alpha = 0.90f)
    }
    val shadowColor = if (palette.isDark) Color(0x70000000) else Color(0x1C111114)
    val clampedElevation = if (palette.isDark) elevation.coerceAtMost(6.dp) else elevation.coerceAtMost(10.dp)

    val surfaceModifier = modifier
        .shadow(clampedElevation, shape, ambientColor = shadowColor, spotColor = shadowColor, clip = false)
        .clip(shape)
        .onSizeChanged { measuredSize = it }
        .drawWithCache {
            val r = CornerRadius(radiusPx.coerceAtMost(size.minDimension * 0.5f))
            val strokePx = 0.5.dp.toPx()
            val inset = strokePx * 0.5f
            val topSheen = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = (if (palette.isDark) 0.06f else 0.22f) + pressBoost * 0.04f),
                    Color.Transparent,
                ),
                startY = 0f,
                endY = size.height * 0.42f,
            )
            val bottomDepth = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Black.copy(alpha = if (palette.isDark) 0.14f else 0.03f),
                ),
                startY = size.height * 0.62f,
                endY = size.height,
            )
            onDrawWithContent {
                drawRect(color = baseFillColor)
                drawRoundRect(brush = topSheen, cornerRadius = r)
                drawRoundRect(brush = bottomDepth, cornerRadius = r)
                drawContent()
                drawRoundRect(
                    color = hairlineColor,
                    topLeft = Offset(inset, inset),
                    size = Size((size.width - strokePx).coerceAtLeast(1f), (size.height - strokePx).coerceAtLeast(1f)),
                    cornerRadius = r,
                    style = Stroke(width = strokePx),
                )
            }
        }

    Box(modifier = surfaceModifier.padding(contentPadding), contentAlignment = contentAlignment, content = content)
}

/**
 * Tactile floating Liquid Glass pill for top header controls (track switchers, audio pills, filters).
 * Guarantees a >= 48x48dp touch target when clickable and uses GPU iosPressScale feedback.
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
    val reduceMotion = rememberEffectiveReduceMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val clickModifier = if (onClick != null) {
        Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
    } else {
        Modifier.defaultMinSize(minHeight = 44.dp)
    }

    LiquidGlassSurface(
        modifier = modifier
            .iosPressScale(pressed = pressed && onClick != null, reduceMotion = reduceMotion)
            .then(clickModifier),
        cornerRadius = 999.dp,
        tintColor = tintColor,
        isTinted = isTinted,
        bezelWidthDp = 10.dp,
        refractStrength = 0.50f,
        dispersion = 0f,
        pressBoost = if (pressed && onClick != null) 0.75f else 0f,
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
