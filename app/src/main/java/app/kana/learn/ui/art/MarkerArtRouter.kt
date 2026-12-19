package app.kana.learn.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import app.kana.learn.model.KanaAssets
import app.kana.learn.ui.theme.KanaThemeTokens

/**
 * Central vector router mapping every KanaAssets drawableName string directly to
 * hand-drawn 2D thick-marker Compose Canvas animals, zine vignettes, and die-cut stamps.
 * Eliminates all bundled AI raster PNGs while keeping every existing caller working cleanly.
 */
@Composable
fun MarkerArtRouter(
    drawableName: String,
    modifier: Modifier = Modifier,
    lockedSilhouette: Boolean = false,
    contentDescription: String? = null,
) {
    val palette = KanaThemeTokens.palette

    when {
        // 1. Direct animal & cast shortcuts -> living 120fps MarkerAnimalCanvas
        drawableName == KanaAssets.ANIMAL_SHIBA || drawableName == "avatar_hachi" || drawableName == "cast_hachi_coach" ->
            MarkerAnimalCanvas(MarkerAnimal.SHIBA, modifier, AnimalMood.IDLE, lockedSilhouette = lockedSilhouette, contentDescription = contentDescription)

        drawableName == KanaAssets.ANIMAL_KURAMA || drawableName == "avatar_fox" ->
            MarkerAnimalCanvas(MarkerAnimal.KURAMA, modifier, AnimalMood.PROUD, lockedSilhouette = lockedSilhouette, contentDescription = contentDescription)

        drawableName == KanaAssets.ANIMAL_TANUKI || drawableName == "avatar_poko" || drawableName == "cast_poko_loupe" ->
            MarkerAnimalCanvas(MarkerAnimal.TANUKI, modifier, AnimalMood.IDLE, lockedSilhouette = lockedSilhouette, contentDescription = contentDescription)

        drawableName == KanaAssets.ANIMAL_MANEKI || drawableName == "avatar_mikan" || drawableName == "cast_mikan_torii" ->
            MarkerAnimalCanvas(MarkerAnimal.MANEKI, modifier, AnimalMood.IDLE, lockedSilhouette = lockedSilhouette, contentDescription = contentDescription)

        drawableName == KanaAssets.ANIMAL_TSURU || drawableName == "avatar_crane" ->
            MarkerAnimalCanvas(MarkerAnimal.TSURU, modifier, AnimalMood.IDLE, lockedSilhouette = lockedSilhouette, contentDescription = contentDescription)

        drawableName == "avatar_koko" || drawableName == "cast_koko_wave" ->
            MarkerAnimalCanvas(MarkerAnimal.SHIBA, modifier, AnimalMood.PROUD, lockedSilhouette = lockedSilhouette, contentDescription = contentDescription)

        drawableName == "cast_koko_listen" || drawableName == "cast_koko_peek" ->
            MarkerAnimalCanvas(MarkerAnimal.TANUKI, modifier, AnimalMood.THINKING, lockedSilhouette = lockedSilhouette, contentDescription = contentDescription)

        drawableName == "cast_koko_sleep" ->
            MarkerAnimalCanvas(MarkerAnimal.SHIBA, modifier, AnimalMood.SLEEPING, lockedSilhouette = lockedSilhouette, contentDescription = contentDescription)

        // 2. Time-of-day home study desk heroes (horizontal zine scenes)
        drawableName == KanaAssets.HERO_MORNING ->
            WideZineScene(
                bgLight = Color(0xFFFAF1E1),
                bgDark = Color(0xFF1E1D1B),
                animal = MarkerAnimal.SHIBA,
                mood = AnimalMood.PROUD,
                propKey = "morning",
                modifier = modifier,
            )

        drawableName == KanaAssets.HERO_AFTERNOON ->
            WideZineScene(
                bgLight = Color(0xFFF3EFE6),
                bgDark = Color(0xFF1B1E23),
                animal = MarkerAnimal.KURAMA,
                mood = AnimalMood.IDLE,
                propKey = "afternoon",
                modifier = modifier,
            )

        drawableName == KanaAssets.HERO_EVENING ->
            WideZineScene(
                bgLight = Color(0xFFECEAE4),
                bgDark = Color(0xFF171820),
                animal = MarkerAnimal.TANUKI,
                mood = AnimalMood.IDLE,
                propKey = "evening",
                modifier = modifier,
            )

        // 3. Lookalike visual hook scenes
        drawableName == KanaAssets.SPOT_LOOKALIKE || drawableName == KanaAssets.ONBOARD_LOOKALIKE ->
            Box(
                modifier = modifier
                    .background(if (palette.isDark) Color(0xFF18191D) else MarkerPalette.WashiCard)
                    .padding(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                LookalikeHookArt(cluster = LookalikeHookCluster.NU_ME, compact = true)
            }

        // 4. Pedagogical onboarding, spot, empty & error illustrations
        drawableName == KanaAssets.ONBOARD_SHUFFLE ->
            WideZineScene(Color(0xFFF6EFE2), Color(0xFF1C1D22), MarkerAnimal.SHIBA, AnimalMood.THINKING, "shuffle", modifier)

        drawableName == KanaAssets.ONBOARD_JOURNEY ->
            WideZineScene(Color(0xFFF7EFE0), Color(0xFF1D1B1C), MarkerAnimal.KURAMA, AnimalMood.PROUD, "journey", modifier)

        drawableName == KanaAssets.SPOT_LEECH ->
            WideZineScene(Color(0xFFF5EFE4), Color(0xFF1C1D22), MarkerAnimal.TANUKI, AnimalMood.THINKING, "leech", modifier)

        drawableName == KanaAssets.SPOT_GUIDEBOOK ->
            WideZineScene(Color(0xFFF3EFE7), Color(0xFF1B1E22), MarkerAnimal.TSURU, AnimalMood.PROUD, "bookshop", modifier)

        drawableName == KanaAssets.EMPTY_REVIEWS ->
            WideZineScene(Color(0xFFF5F0E6), Color(0xFF1A1B20), MarkerAnimal.SHIBA, AnimalMood.SLEEPING, "evening", modifier)

        drawableName == KanaAssets.EMPTY_SEARCH ->
            WideZineScene(Color(0xFFF4EFE6), Color(0xFF1B1C20), MarkerAnimal.TANUKI, AnimalMood.THINKING, "search", modifier)

        drawableName == KanaAssets.EMPTY_HEATMAP ->
            WideZineScene(Color(0xFFF5EFE4), Color(0xFF1C1D21), MarkerAnimal.MANEKI, AnimalMood.IDLE, "heatmap", modifier)

        drawableName == KanaAssets.ERR_APKG || drawableName == KanaAssets.ERR_STORAGE || drawableName == KanaAssets.ERR_EMPTY_DECK ->
            WideZineScene(Color(0xFFF8ECE8), Color(0xFF211A1B), MarkerAnimal.SHIBA, AnimalMood.THINKING, "error", modifier)

        // 5. Milestone unlocks & celebration posters
        drawableName == KanaAssets.UNLOCK_KATAKANA ->
            WideZineScene(Color(0xFFF9EFE4), Color(0xFF1E1B1B), MarkerAnimal.TSURU, AnimalMood.CHEERING, "shrine", modifier)

        drawableName == KanaAssets.UNLOCK_CROSS ->
            DualAnimalZineScene(MarkerAnimal.SHIBA, MarkerAnimal.KURAMA, AnimalMood.CHEERING, modifier)

        drawableName == KanaAssets.UNLOCK_N4 ->
            WideZineScene(Color(0xFFF7EFE2), Color(0xFF1D1C1A), MarkerAnimal.TANUKI, AnimalMood.PROUD, "mountain", modifier)

        drawableName == KanaAssets.UNLOCK_N3 ->
            WideZineScene(Color(0xFFF8EFE4), Color(0xFF1D1B1C), MarkerAnimal.MANEKI, AnimalMood.CHEERING, "festival", modifier)

        drawableName == KanaAssets.UNLOCK_N2 ->
            WideZineScene(Color(0xFFF5EFE6), Color(0xFF1A1C22), MarkerAnimal.KURAMA, AnimalMood.CHEERING, "mountain", modifier)

        drawableName == KanaAssets.CELEBRATE_POSTER_KOKO || drawableName == KanaAssets.CELEBRATE_POSTER_CAST ->
            DualAnimalZineScene(MarkerAnimal.SHIBA, MarkerAnimal.KURAMA, AnimalMood.CHEERING, modifier)

        // 6. Chapter banners (8 places) & thumbnails (4 places)
        drawableName.startsWith("banner_ch_") || drawableName.startsWith("thumb_") ->
            ChapterPlaceBannerArt(drawableName, modifier)

        // 7. 16 Collectible die-cut chapter stickers (sticker_ch01..sticker_ch16)
        drawableName.startsWith("sticker_ch") -> {
            val idx = drawableName.removePrefix("sticker_ch").toIntOrNull() ?: 1
            Canvas(modifier = modifier) {
                drawChapterStamp(chapterIndex = idx, locked = lockedSilhouette)
            }
        }

        // 8. 12 Keepsake badges, 6 mastery tokens, 4 track emblems, 6 feature emblems, Daruma
        else -> {
            Canvas(modifier = modifier) {
                drawKeepsakeOrEmblemStamp(key = drawableName, locked = lockedSilhouette)
            }
        }
    }
}

@Composable
private fun ChapterPlaceBannerArt(drawableName: String, modifier: Modifier) {
    when (drawableName) {
        "banner_ch_conbini", "thumb_conbini" ->
            WideZineScene(Color(0xFFF6F1E6), Color(0xFF1B1E20), MarkerAnimal.SHIBA, AnimalMood.IDLE, "conbini", modifier)
        "banner_ch_train", "thumb_station" ->
            WideZineScene(Color(0xFFF1F0EA), Color(0xFF191D24), MarkerAnimal.TSURU, AnimalMood.IDLE, "train", modifier)
        "banner_ch_shrine" ->
            WideZineScene(Color(0xFFF9EFE4), Color(0xFF201A1A), MarkerAnimal.KURAMA, AnimalMood.PROUD, "shrine", modifier)
        "banner_ch_festival" ->
            WideZineScene(Color(0xFFF9EEE2), Color(0xFF201B18), MarkerAnimal.MANEKI, AnimalMood.CHEERING, "festival", modifier)
        "banner_ch_kissaten" ->
            WideZineScene(Color(0xFFF4EDE0), Color(0xFF1D1B18), MarkerAnimal.TANUKI, AnimalMood.IDLE, "morning", modifier)
        "banner_ch_mountain" ->
            WideZineScene(Color(0xFFF0F1EC), Color(0xFF181D22), MarkerAnimal.TSURU, AnimalMood.PROUD, "mountain", modifier)
        "banner_ch_izakaya" ->
            WideZineScene(Color(0xFFF8EDE2), Color(0xFF201A18), MarkerAnimal.MANEKI, AnimalMood.IDLE, "festival", modifier)
        "banner_ch_bookshop", "thumb_bookshop" ->
            WideZineScene(Color(0xFFF3EEE3), Color(0xFF1B1C20), MarkerAnimal.TANUKI, AnimalMood.THINKING, "bookshop", modifier)
        else ->
            WideZineScene(Color(0xFFF4F0E8), Color(0xFF1B1E22), MarkerAnimal.MANEKI, AnimalMood.IDLE, "clinic", modifier)
    }
}

@Composable
private fun DualAnimalZineScene(
    left: MarkerAnimal,
    right: MarkerAnimal,
    mood: AnimalMood,
    modifier: Modifier,
) {
    val isDark = KanaThemeTokens.palette.isDark
    val bg = if (isDark) Color(0xFF1C1C1E) else MarkerPalette.WashiCard
    Box(modifier = modifier.background(bg)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawSceneGround(isDark)
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MarkerAnimalCanvas(animal = left, mood = mood, modifier = Modifier.weight(1f).fillMaxHeight())
            MarkerAnimalCanvas(animal = right, mood = mood, modifier = Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun WideZineScene(
    bgLight: Color,
    bgDark: Color,
    animal: MarkerAnimal,
    mood: AnimalMood,
    propKey: String,
    modifier: Modifier,
) {
    val isDark = KanaThemeTokens.palette.isDark
    Box(modifier = modifier.background(if (isDark) bgDark else bgLight)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawSceneGround(isDark)
            drawSceneProps(propKey, isDark)
        }
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp, top = 4.dp, bottom = 4.dp)
                .fillMaxHeight(0.92f)
                .aspectRatio(1f),
        ) {
            MarkerAnimalCanvas(
                animal = animal,
                mood = mood,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private fun DrawScope.drawSceneGround(isDark: Boolean) {
    val ink = if (isDark) Color(0xFF3A3A40) else MarkerPalette.InkBlack.copy(alpha = 0.22f)
    val groundY = size.height * 0.80f
    drawLine(ink, Offset(size.width * 0.06f, groundY), Offset(size.width * 0.94f, groundY), strokeWidth = 2.2f, cap = StrokeCap.Round)
}

private fun DrawScope.drawSceneProps(propKey: String, isDark: Boolean) {
    val w = size.width
    val h = size.height
    val ink = if (isDark) MarkerPalette.StickerPaper.copy(alpha = 0.85f) else MarkerPalette.InkBlack
    val strokeW = (h * 0.024f).coerceIn(1.8f, 3.2f)
    val s = markerStroke(strokeW)

    when (propKey) {
        "morning" -> {
            drawCircle(MarkerPalette.Gold, radius = h * 0.16f, center = Offset(w * 0.16f, h * 0.30f))
            drawCircle(ink, radius = h * 0.16f, center = Offset(w * 0.16f, h * 0.30f), style = s)
            drawRoundRect(MarkerPalette.LeafMatcha, Offset(w * 0.30f, h * 0.50f), Size(h * 0.30f, h * 0.28f), CornerRadius(6f))
            drawRoundRect(ink, Offset(w * 0.30f, h * 0.50f), Size(h * 0.30f, h * 0.28f), CornerRadius(6f), style = s)
        }
        "evening" -> {
            drawCircle(MarkerPalette.Gold, radius = h * 0.14f, center = Offset(w * 0.16f, h * 0.28f))
            drawCircle(if (isDark) Color(0xFF171820) else Color(0xFFECEAE4), radius = h * 0.11f, center = Offset(w * 0.19f, h * 0.25f))
            drawRoundRect(MarkerPalette.KuramaVermilion, Offset(w * 0.34f, h * 0.26f), Size(h * 0.26f, h * 0.32f), CornerRadius(14f))
            drawRoundRect(ink, Offset(w * 0.34f, h * 0.26f), Size(h * 0.26f, h * 0.32f), CornerRadius(14f), style = s)
        }
        "conbini" -> {
            val stripeW = (w * 0.44f) / 3f
            listOf(MarkerPalette.LeafMatcha, MarkerPalette.StickerPaper, MarkerPalette.KuramaVermilion).forEachIndexed { idx, col ->
                drawRect(col, Offset(w * 0.08f + idx * stripeW, h * 0.22f), Size(stripeW, h * 0.18f))
            }
            drawRect(ink, Offset(w * 0.08f, h * 0.22f), Size(w * 0.44f, h * 0.18f), style = s)
            val tri = Path().apply {
                moveTo(w * 0.28f, h * 0.48f); lineTo(w * 0.36f, h * 0.78f); lineTo(w * 0.20f, h * 0.78f); close()
            }
            drawPath(tri, MarkerPalette.StickerPaper); drawPath(tri, ink, style = s)
        }
        "train" -> {
            drawRoundRect(MarkerPalette.StickerPaper, Offset(w * 0.08f, h * 0.42f), Size(w * 0.48f, h * 0.36f), CornerRadius(14f))
            drawRoundRect(ink, Offset(w * 0.08f, h * 0.42f), Size(w * 0.48f, h * 0.36f), CornerRadius(14f), style = s)
            drawLine(MarkerPalette.Indigo, Offset(w * 0.10f, h * 0.64f), Offset(w * 0.54f, h * 0.64f), strokeWidth = strokeW * 2.2f, cap = StrokeCap.Round)
            drawRoundRect(MarkerPalette.IndigoSoft, Offset(w * 0.16f, h * 0.48f), Size(w * 0.12f, h * 0.10f), CornerRadius(4f))
            drawRoundRect(MarkerPalette.IndigoSoft, Offset(w * 0.34f, h * 0.48f), Size(w * 0.12f, h * 0.10f), CornerRadius(4f))
        }
        "shrine", "journey" -> {
            drawRect(MarkerPalette.BandanaRed, Offset(w * 0.16f, h * 0.32f), Size(strokeW * 3.5f, h * 0.48f))
            drawRect(MarkerPalette.BandanaRed, Offset(w * 0.40f, h * 0.32f), Size(strokeW * 3.5f, h * 0.48f))
            drawRoundRect(MarkerPalette.BandanaRed, Offset(w * 0.10f, h * 0.24f), Size(w * 0.38f, strokeW * 3.5f), CornerRadius(4f))
            drawRoundRect(MarkerPalette.BandanaRed, Offset(w * 0.13f, h * 0.40f), Size(w * 0.32f, strokeW * 2.6f), CornerRadius(3f))
            drawCircle(MarkerPalette.Gold, radius = h * 0.11f, center = Offset(w * 0.54f, h * 0.26f))
        }
        "mountain" -> {
            val mt = Path().apply {
                moveTo(w * 0.06f, h * 0.80f); lineTo(w * 0.24f, h * 0.26f); lineTo(w * 0.34f, h * 0.26f); lineTo(w * 0.54f, h * 0.80f); close()
            }
            drawPath(mt, MarkerPalette.Indigo); drawPath(mt, ink, style = s)
            val cap = Path().apply {
                moveTo(w * 0.24f, h * 0.26f); lineTo(w * 0.34f, h * 0.26f); lineTo(w * 0.39f, h * 0.40f); lineTo(w * 0.29f, h * 0.36f); lineTo(w * 0.19f, h * 0.40f); close()
            }
            drawPath(cap, MarkerPalette.StickerPaper); drawPath(cap, ink, style = s)
        }
        "festival" -> {
            drawLine(ink, Offset(w * 0.06f, h * 0.24f), Offset(w * 0.62f, h * 0.30f), strokeWidth = strokeW)
            listOf(0.16f to MarkerPalette.KuramaVermilion, 0.32f to MarkerPalette.Gold, 0.48f to MarkerPalette.KuramaVermilion).forEach { (fx, col) ->
                drawOval(col, Offset(w * fx - h * 0.10f, h * 0.28f), Size(h * 0.20f, h * 0.26f))
                drawOval(ink, Offset(w * fx - h * 0.10f, h * 0.28f), Size(h * 0.20f, h * 0.26f), style = s)
            }
        }
        else -> { // bookshop, afternoon, shuffle, search, heatmap, error, clinic, leech
            drawRoundRect(MarkerPalette.Indigo, Offset(w * 0.12f, h * 0.58f), Size(w * 0.34f, h * 0.20f), CornerRadius(6f))
            drawRoundRect(ink, Offset(w * 0.12f, h * 0.58f), Size(w * 0.34f, h * 0.20f), CornerRadius(6f), style = s)
            drawRoundRect(MarkerPalette.LeafMatcha, Offset(w * 0.16f, h * 0.40f), Size(w * 0.30f, h * 0.18f), CornerRadius(6f))
            drawRoundRect(ink, Offset(w * 0.16f, h * 0.40f), Size(w * 0.30f, h * 0.18f), CornerRadius(6f), style = s)
            drawRoundRect(MarkerPalette.Gold, Offset(w * 0.20f, h * 0.24f), Size(w * 0.24f, h * 0.16f), CornerRadius(6f))
            drawRoundRect(ink, Offset(w * 0.20f, h * 0.24f), Size(w * 0.24f, h * 0.16f), CornerRadius(6f), style = s)
        }
    }
}
