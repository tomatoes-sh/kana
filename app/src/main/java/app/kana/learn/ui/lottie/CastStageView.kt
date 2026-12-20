package app.kana.learn.ui.lottie

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import com.airbnb.lottie.compose.LottieConstants
import kotlinx.coroutines.delay

/**
 * Kana's 5-character mixed human + animal Duolingo-formula cast.
 * Zero human-animal hybrids: Hachi & Poko are full animals; Rei, Mina & Kenji are stylized humans.
 */
enum class CastMember(
    val id: String,
    val displayName: String,
    val roleLabel: String,
    val lottieAsset: String,
) {
    HACHI("hachi", "Hachi", "Shiba guide", KanaLottieAssets.CAST_HACHI_KITSUNE),
    REI("rei", "Rei", "Night clerk", KanaLottieAssets.CAST_REI_CLERK),
    MINA("mina", "Mina", "Tokyo commuter", KanaLottieAssets.CAST_MINA_COMMUTER),
    KENJI("kenji", "Kenji", "Ramen chef", KanaLottieAssets.CAST_KENJI_CHEF),
    POKO("poko", "Poko", "Tea tanuki", KanaLottieAssets.CAST_POKO_TANUKI);

    companion object {
        fun fromId(raw: String?): CastMember = when (raw?.trim()?.lowercase()) {
            "hachi", "koko", "shiba", "kurama", "fox", "kitsune", "animal_shiba", "animal_kurama" -> HACHI
            "rei", "mikan", "cat", "maneki", "animal_maneki" -> REI
            "mina", "tsuru", "crane", "animal_tsuru" -> MINA
            "kenji", "chef" -> KENJI
            "poko", "tanuki", "animal_tanuki" -> POKO
            else -> HACHI
        }
    }
}

enum class CastReaction(
    val marker: String,
    val durationMs: Long,
    val loopForever: Boolean,
) {
    IDLE(KanaLottieAssets.MARKER_IDLE, 2400L, loopForever = true),
    SPEAK(KanaLottieAssets.MARKER_SPEAK, 800L, loopForever = false),
    CELEBRATE(KanaLottieAssets.MARKER_CELEBRATE, 900L, loopForever = false),
    MISS(KanaLottieAssets.MARKER_MISS, 400L, loopForever = false),
}

/**
 * State-machine host for Kana's 5 Lottie cast rigs (`idle`, `speak`, `celebrate`, `miss`).
 * One-shot reactions play cleanly once and automatically return to the calm `idle` loop.
 * Under Reduce Motion (`M14`), renders static resting frame `0f` with zero animation.
 */
@Composable
fun CastStageView(
    member: CastMember,
    modifier: Modifier = Modifier,
    reaction: CastReaction = CastReaction.IDLE,
    reactionKey: Int = 0,
    progressOverride: Float? = null,
    decorative: Boolean = false,
    contentDescription: String? = if (decorative) null else member.displayName,
) {
    val reduceMotion = rememberEffectiveReduceMotion()
    var activeReaction by remember(member) { mutableStateOf(reaction) }

    LaunchedEffect(member, reaction, reactionKey, reduceMotion) {
        if (reduceMotion || progressOverride != null) {
            activeReaction = CastReaction.IDLE
            return@LaunchedEffect
        }
        activeReaction = reaction
        if (!reaction.loopForever) {
            delay(reaction.durationMs)
            activeReaction = CastReaction.IDLE
        }
    }

    val iterations = if (activeReaction.loopForever) LottieConstants.IterateForever else 1
    key(member.id, activeReaction.marker, if (activeReaction.loopForever) 0 else reactionKey) {
        KanaLottieView(
            assetName = member.lottieAsset,
            modifier = modifier,
            marker = if (progressOverride == null) activeReaction.marker else null,
            iterations = iterations,
            restartOnPlay = !activeReaction.loopForever,
            reduceMotionProgress = 0f,
            progressOverride = progressOverride,
            contentScale = ContentScale.Fit,
            decorative = decorative,
            accessibilityLabel = contentDescription,
        )
    }
}

/**
 * Decorative one-shot micro-burst overlay (`correct_sparkle_burst` R4.1 or `streak_halo_burst` R6.1).
 * Automatically suppressed under Reduce Motion (`M14`), cleared from TalkBack (`M15`), and
 * removed after its single shot completes so zero background layers persist (`M17`).
 */
@Composable
fun MicroBurstLottieOverlay(
    assetName: String,
    triggerKey: Int,
    durationMs: Long,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = rememberEffectiveReduceMotion()
    if (reduceMotion || triggerKey <= 0) return

    var visible by remember(triggerKey) { mutableStateOf(true) }
    LaunchedEffect(triggerKey, assetName) {
        visible = true
        delay(durationMs)
        visible = false
    }

    if (visible) {
        key(assetName, triggerKey) {
            KanaLottieView(
                assetName = assetName,
                modifier = modifier,
                iterations = 1,
                restartOnPlay = true,
                decorative = true,
            )
        }
    }
}
