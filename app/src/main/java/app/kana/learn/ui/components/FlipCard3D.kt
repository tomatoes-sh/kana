package app.kana.learn.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.theme.KanaThemeTokens
import kotlin.math.PI
import kotlin.math.sin

/**
 * Real 3D perspective card flip (rotationY 0f -> 180f, cameraDistance = 14f * density,
 * spring(dampingRatio = 0.78f, stiffness = 340f)), cleanly swapping front -> upright back
 * at 90 degrees (scaleX = -1f) with a subtle moving specular sheen across the card face.
 * Cross-fades cleanly in 180ms with zero 3D rotation when LocalReduceMotion == true.
 */
@Composable
fun FlipCard3D(
    flipped: Boolean,
    front: @Composable () -> Unit,
    back: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val density = LocalDensity.current.density

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Button,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    if (reduceMotion) {
        Box(modifier = modifier.then(clickMod)) {
            Crossfade(
                targetState = flipped,
                animationSpec = tween(durationMillis = 180),
                label = "flipCard3dCrossfade",
            ) { isBack ->
                if (isBack) back() else front()
            }
        }
        return
    }

    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 340f),
        label = "flipCard3dRotationY",
    )
    val normalized = (rotation / 180f).coerceIn(0f, 1f)
    val midFlipLift = sin(normalized * PI).toFloat().coerceIn(0f, 1f)
    val liftScale = 1f + 0.025f * midFlipLift
    val showingBack = rotation >= 90f
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
                scaleX = liftScale
                scaleY = liftScale
            }
            .clip(shape)
            .drawWithContent {
                drawContent()
                if (midFlipLift > 0.02f) {
                    val sweepCenter = size.width * (0.15f + 0.70f * normalized)
                    val bandHalf = size.width * 0.34f
                    val peakAlpha = (if (palette.isDark) 0.14f else 0.22f) * midFlipLift
                    val sheen = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = peakAlpha),
                            Color.Transparent,
                        ),
                        start = Offset(sweepCenter - bandHalf, 0f),
                        end = Offset(sweepCenter + bandHalf, size.height * 0.65f),
                    )
                    drawRect(brush = sheen)
                }
            }
            .then(clickMod),
    ) {
        if (!showingBack) {
            front()
        } else {
            Box(
                modifier = Modifier.graphicsLayer {
                    scaleX = -1f
                },
            ) {
                back()
            }
        }
    }
}
