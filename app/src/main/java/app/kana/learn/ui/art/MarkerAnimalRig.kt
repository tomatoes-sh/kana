package app.kana.learn.ui.art

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.kana.learn.ui.theme.LocalReduceMotion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Hand-drawn naive 2D thick-black-marker Japanese animal cast for kana v3.0.0.
 */
enum class MarkerAnimal {
    SHIBA,
    KURAMA,
    TANUKI,
    MANEKI,
    TSURU,
}

/**
 * Expressive animated moods supported across all five marker animals.
 */
enum class AnimalMood {
    IDLE,
    CHEERING,
    THINKING,
    SLEEPING,
    PROUD,
}

/**
 * Living 120fps hand-drawn thick-marker Japanese animal rig with zero-recomposition
 * Canvas animation and clean LocalReduceMotion freeze.
 */
@Composable
fun MarkerAnimalRig(
    animal: MarkerAnimal,
    modifier: Modifier = Modifier,
    mood: AnimalMood = AnimalMood.IDLE,
    size: Dp = 96.dp,
    animate: Boolean = true,
    showStickerBorder: Boolean = true,
    lockedSilhouette: Boolean = false,
    contentDescription: String? = null,
) {
    MarkerAnimalCanvas(
        animal = animal,
        mood = mood,
        animate = animate,
        showStickerBorder = showStickerBorder,
        lockedSilhouette = lockedSilhouette,
        contentDescription = contentDescription,
        modifier = modifier.size(size),
    )
}

/**
 * Fill-sized 120fps marker animal Canvas for flexible containers such as CelebrationStage
 * and MarkerArtRouter scenes. Reads animation state exclusively inside draw scope.
 */
@Composable
fun MarkerAnimalCanvas(
    animal: MarkerAnimal,
    modifier: Modifier = Modifier,
    mood: AnimalMood = AnimalMood.IDLE,
    animate: Boolean = true,
    showStickerBorder: Boolean = true,
    lockedSilhouette: Boolean = false,
    contentDescription: String? = null,
) {
    val reduceMotion = LocalReduceMotion.current
    val motionEnabled = animate && !reduceMotion

    val breathState: State<Float>
    val tailState: State<Float>
    val blinkState: State<Float>
    val earState: State<Float>
    val hopState: State<Float>
    val tiltState: State<Float>

    if (motionEnabled) {
        val transition = rememberInfiniteTransition(label = "markerAnimal_${animal.name}_${mood.name}")
        breathState = transition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (mood == AnimalMood.SLEEPING) 3200 else 2200,
                    easing = FastOutSlowInEasing,
                ),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "breath",
        )
        tailState = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (mood == AnimalMood.CHEERING) 680 else 1550,
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "tailWag",
        )
        blinkState = transition.animateFloat(
            initialValue = 0f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 3900
                    0f at 0
                    0f at 3520
                    1f at 3620
                    1f at 3740
                    0f at 3860
                },
                repeatMode = RepeatMode.Restart,
            ),
            label = "blink",
        )
        earState = transition.animateFloat(
            initialValue = 0f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 3200
                    0f at 0
                    0f at 2450
                    1f at 2620
                    0f at 2820
                    0f at 3200
                },
                repeatMode = RepeatMode.Restart,
            ),
            label = "earPerk",
        )
        hopState = if (mood == AnimalMood.CHEERING) {
            transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 680, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "hop",
            )
        } else {
            remember { mutableFloatStateOf(0f) }
        }
        tiltState = if (mood == AnimalMood.THINKING) {
            transition.animateFloat(
                initialValue = -6.5f,
                targetValue = 5.5f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "headTilt",
            )
        } else {
            remember { mutableFloatStateOf(0f) }
        }
    } else {
        breathState = remember { mutableFloatStateOf(0f) }
        tailState = remember { mutableFloatStateOf(0.18f) }
        blinkState = remember { mutableFloatStateOf(0f) }
        earState = remember { mutableFloatStateOf(0f) }
        hopState = remember(mood) { mutableFloatStateOf(if (mood == AnimalMood.CHEERING) 0.35f else 0f) }
        tiltState = remember(mood) { mutableFloatStateOf(if (mood == AnimalMood.THINKING) -6f else 0f) }
    }

    val semanticsMod = if (!contentDescription.isNullOrBlank()) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else {
        modifier
    }

    Canvas(modifier = semanticsMod) {
        val hopBounce = if (mood == AnimalMood.CHEERING) {
            abs(sin(hopState.value * PI)).toFloat()
        } else {
            0f
        }
        val state = AnimalMotionState(
            mood = mood,
            breathPhase = breathState.value,
            blinkAmount = blinkState.value,
            tailWagPhase = tailState.value,
            earPerkPhase = earState.value,
            hopProgress = hopBounce,
            headTiltDeg = tiltState.value,
            showStickerBorder = showStickerBorder,
            locked = lockedSilhouette,
        )
        drawMarkerAnimal(animal = animal, state = state)
    }
}

/**
 * Direct DrawScope entry point for embedding any marker animal inside custom Canvas vignettes.
 */
internal fun DrawScope.drawMarkerAnimal(
    animal: MarkerAnimal,
    state: AnimalMotionState,
) {
    when (animal) {
        MarkerAnimal.SHIBA -> drawShibaVector(state)
        MarkerAnimal.KURAMA -> drawKuramaVector(state)
        MarkerAnimal.TANUKI -> drawTanukiVector(state)
        MarkerAnimal.MANEKI -> drawManekiVector(state)
        MarkerAnimal.TSURU -> drawTsuruVector(state)
    }
}
