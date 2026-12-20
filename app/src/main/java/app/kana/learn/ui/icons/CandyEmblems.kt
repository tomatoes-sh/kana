package app.kana.learn.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaPalette
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens

/**
 * Tier 2 Duolingo-grade lineless multi-tone 2.5D Candy Emblems for content surfaces,
 * quick-practice cards, badges, streaks, and progression markers.
 * Zero black marker outlines, zero hardcoded hex literals, zero raw .dp or alpha literals.
 */
enum class CandyEmblemKind {
    FLAME,
    GEM,
    CROWN,
    KANJI_BLOCK,
    GRAMMAR_BRIDGE,
    SPEED_BELL,
    LOOKALIKE_MIRROR,
    DECK_BOX,
    TORII_GATE,
    CHEST,
}

@Composable
fun CandyEmblem(
    kind: CandyEmblemKind,
    modifier: Modifier = Modifier,
    size: Dp = KanaSpacing.section,
    contentDescription: String? = null,
) {
    val palette = KanaThemeTokens.palette
    val semMod = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier.clearAndSetSemantics {}
    }

    Canvas(
        modifier = modifier
            .size(size)
            .then(semMod),
    ) {
        when (kind) {
            CandyEmblemKind.FLAME -> drawCandyFlame(palette)
            CandyEmblemKind.GEM -> drawCandyGem(palette)
            CandyEmblemKind.CROWN -> drawCandyCrown(palette)
            CandyEmblemKind.KANJI_BLOCK -> drawCandyKanjiBlock(palette)
            CandyEmblemKind.GRAMMAR_BRIDGE -> drawCandyGrammarBridge(palette)
            CandyEmblemKind.SPEED_BELL -> drawCandySpeedBell(palette)
            CandyEmblemKind.LOOKALIKE_MIRROR -> drawCandyLookalikeMirror(palette)
            CandyEmblemKind.DECK_BOX -> drawCandyDeckBox(palette)
            CandyEmblemKind.TORII_GATE -> drawCandyToriiGate(palette)
            CandyEmblemKind.CHEST -> drawCandyChest(palette)
        }
    }
}

internal fun DrawScope.drawCandyFlame(p: KanaPalette) {
    val w = size.width
    val h = size.height
    val lip = Path().apply {
        moveTo(w * 0.52f, h * 0.14f)
        cubicTo(w * 0.80f, h * 0.34f, w * 0.88f, h * 0.62f, w * 0.82f, h * 0.78f)
        cubicTo(w * 0.76f, h * 0.94f, w * 0.24f, h * 0.94f, w * 0.18f, h * 0.78f)
        cubicTo(w * 0.12f, h * 0.62f, w * 0.22f, h * 0.42f, w * 0.34f, h * 0.32f)
        cubicTo(w * 0.34f, h * 0.45f, w * 0.42f, h * 0.48f, w * 0.46f, h * 0.38f)
        cubicTo(w * 0.50f, h * 0.28f, w * 0.49f, h * 0.20f, w * 0.52f, h * 0.14f)
        close()
    }
    drawPath(lip, color = p.gameHardLip)

    val outer = Path().apply {
        moveTo(w * 0.52f, h * 0.08f)
        cubicTo(w * 0.78f, h * 0.28f, w * 0.86f, h * 0.56f, w * 0.80f, h * 0.73f)
        cubicTo(w * 0.74f, h * 0.88f, w * 0.26f, h * 0.88f, w * 0.20f, h * 0.73f)
        cubicTo(w * 0.14f, h * 0.56f, w * 0.24f, h * 0.38f, w * 0.35f, h * 0.28f)
        cubicTo(w * 0.35f, h * 0.40f, w * 0.42f, h * 0.44f, w * 0.46f, h * 0.34f)
        cubicTo(w * 0.50f, h * 0.24f, w * 0.49f, h * 0.15f, w * 0.52f, h * 0.08f)
        close()
    }
    drawPath(outer, color = p.gameHardFill)

    val core = Path().apply {
        moveTo(w * 0.52f, h * 0.36f)
        cubicTo(w * 0.68f, h * 0.50f, w * 0.70f, h * 0.70f, w * 0.62f, h * 0.79f)
        cubicTo(w * 0.55f, h * 0.85f, w * 0.41f, h * 0.85f, w * 0.36f, h * 0.76f)
        cubicTo(w * 0.31f, h * 0.66f, w * 0.38f, h * 0.50f, w * 0.52f, h * 0.36f)
        close()
    }
    drawPath(core, color = p.brandFill)
    drawOval(
        color = p.reduceMotionLightenTarget.copy(alpha = KanaAlphas.candySpecular),
        topLeft = Offset(w * 0.44f, h * 0.58f),
        size = Size(w * 0.15f, h * 0.18f),
    )
}

internal fun DrawScope.drawCandyGem(p: KanaPalette) {
    val w = size.width
    val h = size.height
    val base = Path().apply {
        moveTo(w * 0.50f, h * 0.12f)
        lineTo(w * 0.86f, h * 0.40f)
        lineTo(w * 0.72f, h * 0.88f)
        lineTo(w * 0.28f, h * 0.88f)
        lineTo(w * 0.14f, h * 0.40f)
        close()
    }
    drawPath(base, color = p.gameSkyLip)

    val face = Path().apply {
        moveTo(w * 0.50f, h * 0.08f)
        lineTo(w * 0.84f, h * 0.36f)
        lineTo(w * 0.70f, h * 0.80f)
        lineTo(w * 0.30f, h * 0.80f)
        lineTo(w * 0.16f, h * 0.36f)
        close()
    }
    drawPath(face, color = p.gameSkyFill)

    val topFacet = Path().apply {
        moveTo(w * 0.50f, h * 0.08f)
        lineTo(w * 0.68f, h * 0.38f)
        lineTo(w * 0.32f, h * 0.38f)
        close()
    }
    drawPath(topFacet, color = p.reduceMotionLightenTarget.copy(alpha = KanaAlphas.candyFacetTint))
    drawOval(
        color = p.reduceMotionLightenTarget.copy(alpha = KanaAlphas.candySpecular),
        topLeft = Offset(w * 0.28f, h * 0.28f),
        size = Size(w * 0.14f, h * 0.10f),
    )
}

internal fun DrawScope.drawCandyCrown(p: KanaPalette) {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = p.brandLip,
        topLeft = Offset(w * 0.14f, h * 0.66f),
        size = Size(w * 0.72f, h * 0.22f),
        cornerRadius = CornerRadius(w * 0.10f),
    )
    val crown = Path().apply {
        moveTo(w * 0.16f, h * 0.72f)
        lineTo(w * 0.12f, h * 0.28f)
        lineTo(w * 0.36f, h * 0.46f)
        lineTo(w * 0.50f, h * 0.16f)
        lineTo(w * 0.64f, h * 0.46f)
        lineTo(w * 0.88f, h * 0.28f)
        lineTo(w * 0.84f, h * 0.72f)
        close()
    }
    drawPath(crown, color = p.brandFill)
    drawCircle(color = p.gameAgainFill, radius = w * 0.08f, center = Offset(w * 0.50f, h * 0.58f))
    drawCircle(
        color = p.reduceMotionLightenTarget.copy(alpha = KanaAlphas.candySpecular),
        radius = w * 0.045f,
        center = Offset(w * 0.50f, h * 0.24f),
    )
}

internal fun DrawScope.drawCandyKanjiBlock(p: KanaPalette) {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = p.brandLip,
        topLeft = Offset(w * 0.12f, h * 0.18f),
        size = Size(w * 0.76f, h * 0.74f),
        cornerRadius = CornerRadius(w * 0.22f),
    )
    drawRoundRect(
        color = p.brandFill,
        topLeft = Offset(w * 0.12f, h * 0.10f),
        size = Size(w * 0.76f, h * 0.72f),
        cornerRadius = CornerRadius(w * 0.22f),
    )
    drawRoundRect(
        color = p.reduceMotionLightenTarget.copy(alpha = KanaAlphas.candyFacetTint),
        topLeft = Offset(w * 0.20f, h * 0.16f),
        size = Size(w * 0.36f, h * 0.10f),
        cornerRadius = CornerRadius(w * 0.05f),
    )
    val strokeW = Stroke(width = w * 0.10f, cap = StrokeCap.Round).width
    drawLine(p.brandOnFill, Offset(w * 0.30f, h * 0.36f), Offset(w * 0.70f, h * 0.36f), strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(p.brandOnFill, Offset(w * 0.50f, h * 0.28f), Offset(w * 0.50f, h * 0.66f), strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(p.brandOnFill, Offset(w * 0.34f, h * 0.54f), Offset(w * 0.66f, h * 0.54f), strokeWidth = strokeW, cap = StrokeCap.Round)
}
