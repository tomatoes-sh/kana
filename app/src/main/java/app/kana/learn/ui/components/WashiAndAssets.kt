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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.kana.learn.model.KanaAssets
import app.kana.learn.ui.art.MarkerArtRouter
import app.kana.learn.ui.theme.KanaThemeTokens

enum class WashiPattern {
    SEIGAIHA,
    ASANOHA,
}

/**
 * Pure Apple-minimalist 120Hz base canvas:
 * - Dark mode: true #000000 OLED black
 * - Light mode: calm #FAF9F6 warm paper
 * Zero per-frame full-screen Canvas pattern loops so 120Hz frame times stay well under 8.3ms.
 */
@Composable
fun WashiBackground(
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") pattern: WashiPattern = WashiPattern.SEIGAIHA,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val backgroundColor = if (palette.isDark) Color(0xFF000000) else Color(0xFFFAF9F6)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor),
        content = content,
    )
}

/**
 * Routes every KanaAssets drawableName directly to hand-crafted 2D thick-marker Compose Canvas art
 * via MarkerArtRouter (zero bundled AI raster PNGs required).
 */
@Composable
fun KanaAssetImage(
    drawableName: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") contentScale: ContentScale = ContentScale.Crop,
    cornerRadius: Dp = 16.dp,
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
        MarkerArtRouter(
            drawableName = canonicalName,
            lockedSilhouette = lockedSilhouette,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
