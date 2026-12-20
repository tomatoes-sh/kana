package app.kana.learn.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaMotion
import app.kana.learn.ui.theme.KanaPalette
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.TactileButtonColors
import app.kana.learn.ui.theme.tactileColors

private fun computeReduceMotionPressedFill(
    baseFill: Color,
    colors: TactileButtonColors,
    palette: KanaPalette,
): Color {
    val shiftTarget = if (colors.lightenOnReduceMotionPress) {
        palette.reduceMotionLightenTarget
    } else {
        palette.reduceMotionDarkenTarget
    }
    return lerp(baseFill, shiftTarget, KanaAlphas.reduceMotionPressShift)
}

/**
 * R3.1 Tactile 3D Bevel Collapse Button (`gate1_to_3_motion_specs.md` N1).
 * - Press down: face translates +4dp over 90ms cubic-bezier(0.2, 0, 0, 1), collapsing the 4dp lip.
 * - Release up: face rebounds to 0dp via spring(dampingRatio = 0.72f, stiffness = 1218f, ~110ms).
 * - Reduce Motion: static lip geometry stays intact (zero layout jump), offsetY stays 0dp,
 *   and face fill shifts by KanaAlphas.reduceMotionPressShift over 80ms.
 * - Hit target: >= 48dp Android touch target guaranteed.
 */
@Composable
fun TactileBevelButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: KanaButtonTone = KanaButtonTone.BRAND_YUZU,
    colors: TactileButtonColors? = null,
    enabled: Boolean = true,
    cornerRadius: Dp = KanaRadii.control,
    lipDepth: Dp = KanaSpacing.bevelLipButton,
    minHeight: Dp = KanaSpacing.minTouchTarget,
    forcePressedPreview: Boolean = false,
    onPressDownFeedback: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = KanaSpacing.xl, vertical = KanaSpacing.md),
    content: @Composable RowScope.(contentColor: Color) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val resolved = colors ?: palette.tactileColors(tone)
    val interactionSource = remember { MutableInteractionSource() }
    val rawPressed by interactionSource.collectIsPressedAsState()
    val pressed = (rawPressed || forcePressedPreview) && enabled

    LaunchedEffect(rawPressed, enabled) {
        if (rawPressed && enabled) {
            onPressDownFeedback?.invoke()
        }
    }

    val targetOffsetY = if (!reduceMotion && pressed) lipDepth else KanaSpacing.none
    val faceOffsetY by animateDpAsState(
        targetValue = targetOffsetY,
        animationSpec = if (pressed) KanaMotion.pressDownSpec() else KanaMotion.pressReleaseSpring(),
        label = "r31FaceOffsetY",
    )

    val baseFill = if (enabled) resolved.fill else lerp(palette.canvas, resolved.fill, KanaAlphas.disabledFill)
    val reducePressedFill = computeReduceMotionPressedFill(baseFill, resolved, palette)
    val animatedFill by animateColorAsState(
        targetValue = if (reduceMotion && pressed) reducePressedFill else baseFill,
        animationSpec = KanaMotion.reduceMotionTintSpec(),
        label = "r31ReduceMotionFill",
    )
    val lipColor = if (enabled) resolved.lip else lerp(palette.canvas, resolved.lip, KanaAlphas.disabledFill)
    val contentColor = if (enabled) resolved.onFill else resolved.onFill.copy(alpha = KanaAlphas.disabledText)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = KanaSpacing.minTouchTarget, minHeight = minHeight + lipDepth)
            .padding(bottom = lipDepth)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        if (lipDepth > KanaSpacing.none) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(y = lipDepth)
                    .clip(shape)
                    .background(lipColor),
            )
        }

        val borderMod = if (resolved.border != Color.Transparent && resolved.border.alpha > 0f) {
            Modifier.border(KanaSpacing.strokeStandard, resolved.border, shape)
        } else {
            Modifier
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = minHeight)
                .offset(y = faceOffsetY)
                .clip(shape)
                .background(animatedFill)
                .then(borderMod)
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm, Alignment.CenterHorizontally),
        ) {
            content(contentColor)
        }
    }
}

/**
 * Convenience text-only overload for single-label 1-3 word verb-outcome CTAs.
 * Releases single-line clamp under accessibility font scales (>= 1.3x) per A14.
 */
@Composable
fun TactileBevelTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: KanaButtonTone = KanaButtonTone.BRAND_YUZU,
    enabled: Boolean = true,
    cornerRadius: Dp = KanaRadii.control,
    lipDepth: Dp = KanaSpacing.bevelLipButton,
    minHeight: Dp = KanaSpacing.minTouchTarget,
    forcePressedPreview: Boolean = false,
    onPressDownFeedback: (() -> Unit)? = null,
) {
    val isAccessibilityScale = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold

    TactileBevelButton(
        onClick = onClick,
        modifier = modifier,
        tone = tone,
        enabled = enabled,
        cornerRadius = cornerRadius,
        lipDepth = lipDepth,
        minHeight = minHeight,
        forcePressedPreview = forcePressedPreview,
        onPressDownFeedback = onPressDownFeedback,
    ) { fg ->
        Text(
            text = text,
            color = fg,
            style = KanaType.headline.copy(fontWeight = FontWeight.Bold),
            maxLines = if (isAccessibilityScale) Int.MAX_VALUE else 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Tactile 3D Option Keycap (`R3.1`) for 2x2 quiz answers, contrast pairs, and 4-button Anki grading.
 */
@Composable
fun TactileOptionKeycap(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: TactileButtonColors = KanaThemeTokens.palette.tactileColors(KanaButtonTone.SURFACE_NEUTRAL),
    enabled: Boolean = true,
    cornerRadius: Dp = KanaRadii.keycap,
    lipDepth: Dp = KanaSpacing.bevelLipKeycap,
    minHeight: Dp = KanaSpacing.minTouchTarget,
    borderWidth: Dp = KanaSpacing.strokeStandard,
    forcePressedPreview: Boolean = false,
    onPressDownFeedback: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = KanaSpacing.md, vertical = KanaSpacing.md),
    content: @Composable BoxScope.(contentColor: Color) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val rawPressed by interactionSource.collectIsPressedAsState()
    val pressed = (rawPressed || forcePressedPreview) && enabled

    LaunchedEffect(rawPressed, enabled) {
        if (rawPressed && enabled) {
            onPressDownFeedback?.invoke()
        }
    }

    val faceOffsetY by animateDpAsState(
        targetValue = if (!reduceMotion && pressed) lipDepth else KanaSpacing.none,
        animationSpec = if (pressed) KanaMotion.pressDownSpec() else KanaMotion.pressReleaseSpring(),
        label = "r31KeycapOffsetY",
    )

    val baseFill = if (enabled) colors.fill else lerp(palette.canvas, colors.fill, KanaAlphas.disabledFill)
    val reducePressedFill = computeReduceMotionPressedFill(baseFill, colors, palette)
    val animatedFill by animateColorAsState(
        targetValue = if (reduceMotion && pressed) reducePressedFill else baseFill,
        animationSpec = KanaMotion.reduceMotionTintSpec(),
        label = "r31KeycapFill",
    )
    val lipColor = if (enabled) colors.lip else lerp(palette.canvas, colors.lip, KanaAlphas.disabledFill)
    val fgColor = if (enabled) colors.onFill else colors.onFill.copy(alpha = KanaAlphas.disabledText)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = KanaSpacing.minTouchTarget, minHeight = minHeight + lipDepth)
            .padding(bottom = lipDepth)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        if (lipDepth > KanaSpacing.none) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(y = lipDepth)
                    .clip(shape)
                    .background(lipColor),
            )
        }

        val borderMod = if (colors.border != Color.Transparent && colors.border.alpha > 0f) {
            Modifier.border(borderWidth, colors.border, shape)
        } else {
            Modifier
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = minHeight)
                .offset(y = faceOffsetY)
                .clip(shape)
                .background(animatedFill)
                .then(borderMod)
                .padding(contentPadding),
            contentAlignment = Alignment.Center,
        ) {
            content(fgColor)
        }
    }
}

/**
 * 3D Cylinder-Beveled Path Puck (`R3.1`, 6dp extruded cylinder lip) for winding Path trail nodes.
 */
@Composable
fun TactilePuckButton(
    onClick: () -> Unit,
    colors: TactileButtonColors,
    modifier: Modifier = Modifier,
    diameter: Dp = KanaSpacing.puckDiameter,
    lipDepth: Dp = KanaSpacing.bevelLipPuck,
    shape: Shape = CircleShape,
    enabled: Boolean = true,
    forcePressedPreview: Boolean = false,
    onPressDownFeedback: (() -> Unit)? = null,
    content: @Composable BoxScope.(contentColor: Color) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val rawPressed by interactionSource.collectIsPressedAsState()
    val pressed = (rawPressed || forcePressedPreview) && enabled

    LaunchedEffect(rawPressed, enabled) {
        if (rawPressed && enabled) {
            onPressDownFeedback?.invoke()
        }
    }

    val faceOffsetY by animateDpAsState(
        targetValue = if (!reduceMotion && pressed) lipDepth else KanaSpacing.none,
        animationSpec = if (pressed) KanaMotion.pressDownSpec() else KanaMotion.pressReleaseSpring(),
        label = "r31PuckOffsetY",
    )

    val baseFill = if (enabled) colors.fill else lerp(palette.canvas, colors.fill, KanaAlphas.disabledFill)
    val reducePressedFill = computeReduceMotionPressedFill(baseFill, colors, palette)
    val animatedFill by animateColorAsState(
        targetValue = if (reduceMotion && pressed) reducePressedFill else baseFill,
        animationSpec = KanaMotion.reduceMotionTintSpec(),
        label = "r31PuckFill",
    )
    val lipColor = if (enabled) colors.lip else lerp(palette.canvas, colors.lip, KanaAlphas.disabledFill)
    val fgColor = if (enabled) colors.onFill else colors.onFill.copy(alpha = KanaAlphas.disabledText)

    Box(
        modifier = modifier
            .size(width = diameter, height = diameter + lipDepth)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (lipDepth > KanaSpacing.none) {
            Box(
                modifier = Modifier
                    .size(diameter)
                    .offset(y = lipDepth)
                    .clip(shape)
                    .background(lipColor),
            )
        }
        Box(
            modifier = Modifier
                .size(diameter)
                .offset(y = faceOffsetY)
                .clip(shape)
                .background(animatedFill)
                .then(
                    if (colors.border != Color.Transparent && colors.border.alpha > 0f) {
                        Modifier.border(KanaSpacing.strokeStandard, colors.border, shape)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            content(fgColor)
        }
    }
}

/**
 * WCAG AA & Grayscale-safe inline danger banner (`design-direction.md` Contrast Trap 1):
 * - Fill: palette.dangerSurfaceTint
 * - Border: KanaSpacing.strokeDangerBanner in palette.statusRed
 * - Leading Icon: geometric exclamation-in-circle symbol in palette.statusRed (>= 3:1 UI contrast)
 * - Body Text: palette.inkPrimary (>= 12:1 contrast, never red-on-pink text)
 */
@Composable
fun KanaDangerBanner(
    message: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = KanaRadii.control,
) {
    val palette = KanaThemeTokens.palette
    val shape = RoundedCornerShape(cornerRadius)
    val iconColor = palette.statusRed

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.dangerSurfaceTint)
            .border(KanaSpacing.strokeDangerBanner, iconColor, shape)
            .padding(KanaSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md),
    ) {
        Canvas(
            modifier = Modifier
                .size(KanaSpacing.inlineIconSize)
                .semantics { contentDescription = "Error" },
        ) {
            val strokePx = KanaSpacing.strokeActive.toPx()
            val radius = (size.minDimension - strokePx) * 0.5f
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            drawCircle(
                color = iconColor,
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(width = strokePx),
            )
            drawLine(
                color = iconColor,
                start = Offset(cx, cy - radius * 0.44f),
                end = Offset(cx, cy + radius * 0.12f),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = iconColor,
                radius = strokePx * 0.65f,
                center = Offset(cx, cy + radius * 0.48f),
            )
        }

        Text(
            text = message,
            color = palette.inkPrimary,
            style = KanaType.footnote,
            modifier = Modifier.weight(1f),
        )
    }
}
