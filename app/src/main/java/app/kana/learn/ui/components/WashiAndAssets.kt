package app.kana.learn.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import app.kana.learn.model.KanaAssets
import app.kana.learn.ui.art.MarkerArtRouter
import app.kana.learn.ui.icons.CandyEmblem
import app.kana.learn.ui.icons.CandyEmblemKind
import app.kana.learn.ui.lottie.CastMember
import app.kana.learn.ui.lottie.CastStageView
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaThemeTokens

enum class WashiPattern {
    SEIGAIHA,
    ASANOHA,
}

/**
 * Pure Apple-minimalist 120Hz base canvas:
 * - Dark mode: true #000000 OLED black
 * - Light mode: calm #FAF9F6 warm paper
 */
@Composable
fun WashiBackground(
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") pattern: WashiPattern = WashiPattern.SEIGAIHA,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = KanaThemeTokens.palette

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas),
        content = content,
    )
}

/**
 * Routes canonical Kana asset keys to:
 * - 5 Duolingo-grade Lottie cast rigs ([CastStageView]) for character/avatar keys
 * - Tier 2 lineless 2.5D [CandyEmblem] vectors for feature & reward badge keys
 * - Remaining scene illustrations until migrated in Tasks 4 and 5
 */
@Composable
fun KanaAssetImage(
    drawableName: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") contentScale: ContentScale = ContentScale.Crop,
    cornerRadius: Dp = KanaRadii.keycap,
    lockedSilhouette: Boolean = false,
    @Suppress("UNUSED_PARAMETER") fallbackLabel: String = "",
    alignment: Alignment = Alignment.Center,
) {
    val canonicalName = KanaAssets.canonicalArtKey(drawableName)
    val shape = RoundedCornerShape(cornerRadius)
    val semanticsMod = if (!contentDescription.isNullOrBlank()) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(shape)
            .then(semanticsMod),
        contentAlignment = alignment,
    ) {
        val castMember = mapAssetKeyToCastMember(canonicalName)
        val candyKind = mapAssetKeyToCandyEmblem(canonicalName)
        when {
            castMember != null -> CastStageView(
                member = castMember,
                decorative = true,
                modifier = Modifier.fillMaxSize(),
            )
            candyKind != null -> CandyEmblem(
                kind = candyKind,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
            )
            else -> MarkerArtRouter(
                drawableName = canonicalName,
                lockedSilhouette = lockedSilhouette,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private fun mapAssetKeyToCastMember(key: String): CastMember? = when (key) {
    KanaAssets.ANIMAL_SHIBA, KanaAssets.ANIMAL_KURAMA, "hachi", "avatar_hachi" -> CastMember.HACHI
    KanaAssets.ANIMAL_MANEKI, "rei", "avatar_rei" -> CastMember.REI
    KanaAssets.ANIMAL_TSURU, "mina", "avatar_mina" -> CastMember.MINA
    "kenji", "avatar_kenji" -> CastMember.KENJI
    KanaAssets.ANIMAL_TANUKI, "poko", "avatar_poko" -> CastMember.POKO
    else -> null
}

private fun mapAssetKeyToCandyEmblem(key: String): CandyEmblemKind? = when {
    key == KanaAssets.FEAT_KANJI_BLOCK -> CandyEmblemKind.KANJI_BLOCK
    key == KanaAssets.FEAT_GRAMMAR_BRIDGE -> CandyEmblemKind.GRAMMAR_BRIDGE
    key == KanaAssets.FEAT_SPEED_BELL -> CandyEmblemKind.SPEED_BELL
    key == KanaAssets.FEAT_DECK_BOX -> CandyEmblemKind.DECK_BOX
    key == KanaAssets.FEAT_LOOKALIKE_MIRROR -> CandyEmblemKind.LOOKALIKE_MIRROR
    key == KanaAssets.FEAT_AUDIO_BELL -> CandyEmblemKind.GEM
    key == "badge3d_streak_3" || key == "badge3d_streak_7" -> CandyEmblemKind.FLAME
    key == "badge3d_hiragana_gate" -> CandyEmblemKind.TORII_GATE
    key == "badge3d_lookalike_sniper" -> CandyEmblemKind.LOOKALIKE_MIRROR
    key == "badge3d_sub_2s" -> CandyEmblemKind.SPEED_BELL
    key == "badge3d_first_hanko" || key == "badge3d_mature_100" -> CandyEmblemKind.CHEST
    key.startsWith("badge3d_") -> CandyEmblemKind.CROWN
    key.startsWith("rank3d_") -> CandyEmblemKind.GEM
    else -> null
}
