package app.kana.learn.ui.icons

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaPalette

/**
 * Companion Tier 2 Candy Emblem drawers (split cleanly under 200 lines).
 * Uses strictly KanaPalette & KanaAlphas tokens (zero raw hex, zero raw .dp, zero raw alphas).
 */
internal fun DrawScope.drawCandyGrammarBridge(p: KanaPalette) {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = p.gameSkyFill,
        topLeft = Offset(w * 0.10f, h * 0.66f),
        size = Size(w * 0.80f, h * 0.22f),
        cornerRadius = CornerRadius(w * 0.11f),
    )
    val archLip = Path().apply {
        moveTo(w * 0.14f, h * 0.66f)
        quadraticTo(w * 0.50f, h * 0.22f, w * 0.86f, h * 0.66f)
    }
    drawPath(archLip, color = p.gameAgainLip, style = Stroke(width = w * 0.16f, cap = StrokeCap.Round))
    val archFace = Path().apply {
        moveTo(w * 0.14f, h * 0.60f)
        quadraticTo(w * 0.50f, h * 0.16f, w * 0.86f, h * 0.60f)
    }
    drawPath(archFace, color = p.gameAgainFill, style = Stroke(width = w * 0.14f, cap = StrokeCap.Round))
    drawCircle(p.brandFill, radius = w * 0.08f, center = Offset(w * 0.24f, h * 0.40f))
    drawCircle(p.brandFill, radius = w * 0.08f, center = Offset(w * 0.76f, h * 0.40f))
}

internal fun DrawScope.drawCandySpeedBell(p: KanaPalette) {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = p.brandFill,
        topLeft = Offset(w * 0.36f, h * 0.08f),
        size = Size(w * 0.28f, h * 0.14f),
        cornerRadius = CornerRadius(w * 0.07f),
    )
    drawCircle(p.gameBerryLip, radius = w * 0.38f, center = Offset(w * 0.50f, h * 0.60f))
    drawCircle(p.gameBerryFill, radius = w * 0.38f, center = Offset(w * 0.50f, h * 0.54f))
    drawCircle(p.reduceMotionLightenTarget, radius = w * 0.25f, center = Offset(w * 0.50f, h * 0.54f))
    drawLine(
        color = p.gameBerryOnFill,
        start = Offset(w * 0.50f, h * 0.54f),
        end = Offset(w * 0.64f, h * 0.42f),
        strokeWidth = w * 0.09f,
        cap = StrokeCap.Round,
    )
    drawCircle(p.brandFill, radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.54f))
}

internal fun DrawScope.drawCandyLookalikeMirror(p: KanaPalette) {
    val w = size.width
    val h = size.height
    rotate(-8f, pivot = Offset(w * 0.36f, h * 0.50f)) {
        drawRoundRect(
            color = p.gameSkyLip,
            topLeft = Offset(w * 0.10f, h * 0.24f),
            size = Size(w * 0.46f, h * 0.58f),
            cornerRadius = CornerRadius(w * 0.14f),
        )
        drawRoundRect(
            color = p.gameSkyFill,
            topLeft = Offset(w * 0.10f, h * 0.18f),
            size = Size(w * 0.46f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.14f),
        )
    }
    rotate(8f, pivot = Offset(w * 0.64f, h * 0.54f)) {
        drawRoundRect(
            color = p.brandLip,
            topLeft = Offset(w * 0.44f, h * 0.28f),
            size = Size(w * 0.46f, h * 0.58f),
            cornerRadius = CornerRadius(w * 0.14f),
        )
        drawRoundRect(
            color = p.brandFill,
            topLeft = Offset(w * 0.44f, h * 0.22f),
            size = Size(w * 0.46f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.14f),
        )
    }
    drawCircle(p.gameGoodFill, radius = w * 0.15f, center = Offset(w * 0.50f, h * 0.72f))
    drawCircle(
        color = p.reduceMotionLightenTarget.copy(alpha = KanaAlphas.candyGlossBright),
        radius = w * 0.055f,
        center = Offset(w * 0.47f, h * 0.69f),
    )
}

internal fun DrawScope.drawCandyDeckBox(p: KanaPalette) {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = p.gameSkyFill,
        topLeft = Offset(w * 0.20f, h * 0.10f),
        size = Size(w * 0.60f, h * 0.44f),
        cornerRadius = CornerRadius(w * 0.12f),
    )
    drawRoundRect(
        color = p.brandFill,
        topLeft = Offset(w * 0.14f, h * 0.22f),
        size = Size(w * 0.72f, h * 0.52f),
        cornerRadius = CornerRadius(w * 0.14f),
    )
    drawRoundRect(
        color = p.gameGoodLip,
        topLeft = Offset(w * 0.10f, h * 0.42f),
        size = Size(w * 0.80f, h * 0.48f),
        cornerRadius = CornerRadius(w * 0.16f),
    )
    drawRoundRect(
        color = p.gameGoodFill,
        topLeft = Offset(w * 0.10f, h * 0.36f),
        size = Size(w * 0.80f, h * 0.46f),
        cornerRadius = CornerRadius(w * 0.16f),
    )
    drawRoundRect(
        color = p.reduceMotionLightenTarget.copy(alpha = KanaAlphas.candyGlossBright),
        topLeft = Offset(w * 0.34f, h * 0.52f),
        size = Size(w * 0.32f, h * 0.10f),
        cornerRadius = CornerRadius(w * 0.05f),
    )
}

internal fun DrawScope.drawCandyToriiGate(p: KanaPalette) {
    val w = size.width
    val h = size.height
    drawRoundRect(p.gameAgainLip, Offset(w * 0.24f, h * 0.32f), Size(w * 0.14f, h * 0.58f), CornerRadius(w * 0.06f))
    drawRoundRect(p.gameAgainLip, Offset(w * 0.62f, h * 0.32f), Size(w * 0.14f, h * 0.58f), CornerRadius(w * 0.06f))
    drawRoundRect(p.gameAgainFill, Offset(w * 0.16f, h * 0.40f), Size(w * 0.68f, h * 0.12f), CornerRadius(w * 0.06f))
    drawRoundRect(p.gameAgainLip, Offset(w * 0.08f, h * 0.20f), Size(w * 0.84f, h * 0.16f), CornerRadius(w * 0.08f))
    drawRoundRect(p.gameAgainFill, Offset(w * 0.08f, h * 0.14f), Size(w * 0.84f, h * 0.16f), CornerRadius(w * 0.08f))
    drawRoundRect(p.brandFill, Offset(w * 0.43f, h * 0.28f), Size(w * 0.14f, h * 0.20f), CornerRadius(w * 0.05f))
}

internal fun DrawScope.drawCandyChest(p: KanaPalette) {
    val w = size.width
    val h = size.height
    // Theme-stable deep indigo wood vault matching reward_treasure_chest.json in both Light & OLED Dark
    drawRoundRect(p.chestVaultLip, Offset(w * 0.12f, h * 0.44f), Size(w * 0.76f, h * 0.44f), CornerRadius(w * 0.14f))
    drawRoundRect(p.chestVaultFill, Offset(w * 0.12f, h * 0.38f), Size(w * 0.76f, h * 0.42f), CornerRadius(w * 0.14f))
    drawRoundRect(p.gameSkyLip, Offset(w * 0.10f, h * 0.16f), Size(w * 0.80f, h * 0.30f), CornerRadius(w * 0.15f))
    drawRoundRect(p.brandFill, Offset(w * 0.24f, h * 0.16f), Size(w * 0.11f, h * 0.66f), CornerRadius(w * 0.04f))
    drawRoundRect(p.brandFill, Offset(w * 0.65f, h * 0.16f), Size(w * 0.11f, h * 0.66f), CornerRadius(w * 0.04f))
    drawRoundRect(p.brandLip, Offset(w * 0.40f, h * 0.36f), Size(w * 0.20f, h * 0.26f), CornerRadius(w * 0.07f))
    drawRoundRect(p.brandFill, Offset(w * 0.40f, h * 0.32f), Size(w * 0.20f, h * 0.24f), CornerRadius(w * 0.07f))
    drawRoundRect(
        color = p.reduceMotionLightenTarget.copy(alpha = KanaAlphas.candyFacetTint),
        topLeft = Offset(w * 0.22f, h * 0.22f),
        size = Size(w * 0.30f, h * 0.07f),
        cornerRadius = CornerRadius(w * 0.04f),
    )
}
