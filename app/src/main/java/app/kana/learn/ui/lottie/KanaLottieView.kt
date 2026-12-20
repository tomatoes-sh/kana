package app.kana.learn.ui.lottie

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.kana.learn.ui.theme.LocalReduceMotion
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieClipSpec
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition

/**
 * Canonical asset names and Bodymovin state-machine marker IDs for Kana's
 * Lottie motion library located under assets/lottie/.
 */
object KanaLottieAssets {
    // Stage-1 showcase assets (preserved for backward compatibility)
    const val SHIBA_DUO_RIG = "shiba_duo_rig.json"
    const val KURAMA_STREAK_PHOENIX = "kurama_streak_phoenix.json"
    const val SKILL_LOOP_TRAP = "skill_loop_trap.json"
    const val LESSON_COMPLETE_HANKO = "lesson_complete_hanko.json"
    const val STORY_KONBINI_ONIGIRI = "story_konbini_onigiri.json"

    // Kana v4.0.0 Production Motion Library (M11 byte-budgeted: <=5KB micro, <=30KB spot)
    const val CORRECT_SPARKLE_BURST = "correct_sparkle_burst.json"
    const val STREAK_HALO_BURST = "streak_halo_burst.json"
    const val CAST_HACHI_KITSUNE = "cast_hachi_kitsune.json"
    const val CAST_REI_CLERK = "cast_rei_clerk.json"
    const val CAST_MINA_COMMUTER = "cast_mina_commuter.json"
    const val CAST_KENJI_CHEF = "cast_kenji_chef.json"
    const val CAST_POKO_TANUKI = "cast_poko_tanuki.json"
    const val REWARD_TREASURE_CHEST = "reward_treasure_chest.json"

    const val MARKER_IDLE = "idle"
    const val MARKER_TURN = "turn"
    const val MARKER_SPEAK = "speak"
    const val MARKER_CELEBRATE = "celebrate"
    const val MARKER_MISS = "miss"

    /** M14 Reduce Motion progress inside reward_treasure_chest's `celebrate` marker (f62/93: open lid + crest + gems). */
    const val REWARD_CHEST_OPEN_PROGRESS: Float = 62f / 93f

    val stageOneShowcase: List<String> = listOf(
        SHIBA_DUO_RIG,
        KURAMA_STREAK_PHOENIX,
        SKILL_LOOP_TRAP,
        LESSON_COMPLETE_HANKO,
        STORY_KONBINI_ONIGIRI,
    )

    val v4MicroBursts: List<String> = listOf(
        CORRECT_SPARKLE_BURST,
        STREAK_HALO_BURST,
    )

    val v4CastRigs: List<String> = listOf(
        CAST_HACHI_KITSUNE,
        CAST_REI_CLERK,
        CAST_MINA_COMMUTER,
        CAST_KENJI_CHEF,
        CAST_POKO_TANUKI,
    )

    val v4ProductionAssets: List<String> = v4MicroBursts + v4CastRigs + listOf(REWARD_TREASURE_CHEST)
}

/** Checks Android OS global animator duration scale for M14 Reduce Motion compliance. */
internal fun isSystemAnimatorDisabled(context: Context): Boolean = runCatching {
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    ) == 0f
}.getOrDefault(false)

/**
 * Returns true when either Kana's in-app Reduce Motion setting OR the OS animator scale
 * disables animations (`M14`).
 */
@Composable
fun rememberEffectiveReduceMotion(): Boolean {
    val inAppReduceMotion = LocalReduceMotion.current
    val context = LocalContext.current
    val osDisabled = remember(context) { isSystemAnimatorDisabled(context) }
    return inAppReduceMotion || osDisabled
}

/**
 * Production Compose renderer for assets/lottie/<assetName> with:
 * - Dual Reduce Motion check (in-app + OS `ANIMATOR_DURATION_SCALE == 0f`, `M14`)
 * - Lifecycle pause/resume on `ON_STOP` / `ON_START` (`M17`)
 * - Explicit decorative semantics clearing (`M15`)
 * - Named Bodymovin marker clip playback (`idle`, `speak`, `celebrate`, `miss`)
 */
@Composable
fun KanaLottieView(
    assetName: String,
    modifier: Modifier = Modifier,
    marker: String? = null,
    isPlaying: Boolean = true,
    iterations: Int = LottieConstants.IterateForever,
    speed: Float = 1f,
    reduceMotionProgress: Float = 0f,
    progressOverride: Float? = null,
    restartOnPlay: Boolean = false,
    contentScale: ContentScale = ContentScale.Fit,
    decorative: Boolean = false,
    accessibilityLabel: String? = null,
) {
    val reduceMotion = rememberEffectiveReduceMotion()
    val lifecycleOwner = LocalLifecycleOwner.current
    var lifecycleStarted by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> lifecycleStarted = true
                Lifecycle.Event.ON_STOP -> lifecycleStarted = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val composition by rememberLottieComposition(
        spec = LottieCompositionSpec.Asset("lottie/$assetName"),
    )
    val shouldPlay = isPlaying && lifecycleStarted && !reduceMotion && progressOverride == null
    val animatedProgress by animateLottieCompositionAsState(
        composition = composition,
        isPlaying = shouldPlay,
        clipSpec = marker?.let { LottieClipSpec.Marker(it) },
        iterations = iterations,
        speed = speed,
        restartOnPlay = restartOnPlay,
    )

    val effectiveProgress: () -> Float = {
        when {
            progressOverride != null -> progressOverride.coerceIn(0f, 1f)
            reduceMotion -> reduceMotionProgress.coerceIn(0f, 1f)
            else -> animatedProgress
        }
    }

    KanaLottieCompositionView(
        composition = composition,
        progress = effectiveProgress,
        modifier = modifier,
        contentScale = contentScale,
        decorative = decorative,
        accessibilityLabel = accessibilityLabel,
    )
}

/**
 * Deterministic composition view used by [KanaLottieView] and Roborazzi visual QC proofs.
 */
@Composable
fun KanaLottieCompositionView(
    composition: LottieComposition?,
    progress: () -> Float,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    decorative: Boolean = false,
    accessibilityLabel: String? = null,
) {
    val semanticsMod = when {
        decorative -> Modifier.clearAndSetSemantics {}
        accessibilityLabel != null -> Modifier.semantics {
            contentDescription = accessibilityLabel
            role = Role.Image
        }
        else -> Modifier
    }

    Box(
        modifier = modifier.then(semanticsMod),
        contentAlignment = Alignment.Center,
    ) {
        if (composition != null) {
            LottieAnimation(
                composition = composition,
                progress = progress,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale,
            )
        }
    }
}
