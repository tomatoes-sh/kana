package app.kana.learn.ui.art

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.sin

/**
 * Authentic flat risograph & thick-marker zine color tokens.
 * Zero gradients, zero 3D specular shading, pure matte ink craft.
 */
object MarkerPalette {
    val InkBlack = Color(0xFF141416)
    val StickerPaper = Color(0xFFFAF6EE)
    val ShibaOchre = Color(0xFFE89B4C)
    val ShibaShade = Color(0xFFD58335)
    val KuramaVermilion = Color(0xFFE85432)
    val KuramaFlameGold = Color(0xFFF3BF43)
    val CreamBelly = Color(0xFFFAF3E3)
    val SumiCharcoal = Color(0xFF23252C)
    val TanukiTaupe = Color(0xFFB58C67)
    val TanukiDeep = Color(0xFF6A5142)
    val LeafMatcha = Color(0xFF3D9A68)
    val MatchaLight = Color(0xFF79C493)
    val Indigo = Color(0xFF2D5388)
    val IndigoSoft = Color(0xFF6792C7)
    val Gold = Color(0xFFEAB33A)
    val BlushPink = Color(0xFFF29A9A)
    val BandanaRed = Color(0xFFD93B2B)
    val ClayTerra = Color(0xFFC96846)
    val WashiCard = Color(0xFFF4EDE0)
    val DarkCardGround = Color(0xFF1E2026)

    // Muted locked monochrome tones legible on both #000000 OLED Dark and #FAF9F6 Paper Light
    val LockedLight = Color(0xFFABA69D)
    val LockedMid = Color(0xFF88837B)
    val LockedDark = Color(0xFF5D5A55)
    val LockedInk = Color(0xFF3B3936)

    fun spot(color: Color, locked: Boolean): Color {
        if (!locked) return color
        val lum = color.red * 0.299f + color.green * 0.587f + color.blue * 0.114f
        return when {
            lum > 0.78f -> LockedLight
            lum > 0.42f -> LockedMid
            else -> LockedDark
        }
    }

    fun ink(locked: Boolean): Color = if (locked) LockedInk else InkBlack
}

/**
 * Motion inputs read exclusively inside Compose Canvas draw scopes for zero-recomposition 120fps motion.
 */
data class AnimalMotionState(
    val mood: AnimalMood = AnimalMood.IDLE,
    val breathPhase: Float = 0f,
    val blinkAmount: Float = 0f,
    val tailWagPhase: Float = 0f,
    val earPerkPhase: Float = 0f,
    val hopProgress: Float = 0f,
    val headTiltDeg: Float = 0f,
    val showStickerBorder: Boolean = true,
    val locked: Boolean = false,
)

/**
 * Maps any Canvas size onto a centered 100x100 square illustration artboard.
 */
internal data class MarkerBoard(
    val ox: Float,
    val oy: Float,
    val unit: Float,
) {
    fun x(u: Float): Float = ox + u * unit
    fun y(u: Float): Float = oy + u * unit
    fun pt(ux: Float, uy: Float): Offset = Offset(x(ux), y(uy))
    fun s(u: Float): Float = u * unit

    val inkWidth: Float get() = (2.9f * unit).coerceAtLeast(1.35f)
    val thinInkWidth: Float get() = (2.0f * unit).coerceAtLeast(1.0f)
    val stickerWidth: Float get() = (8.6f * unit).coerceAtLeast(4.0f)
}

internal fun DrawScope.centeredMarkerBoard(paddingUnits: Float = 0f): MarkerBoard {
    val span = (100f + paddingUnits * 2f)
    val unit = minOf(size.width, size.height) / span
    val ox = (size.width - 100f * unit) * 0.5f
    val oy = (size.height - 100f * unit) * 0.5f
    return MarkerBoard(ox = ox, oy = oy, unit = unit)
}

internal fun markerStroke(width: Float): Stroke = Stroke(
    width = width,
    cap = StrokeCap.Round,
    join = StrokeJoin.Round,
)

internal fun DrawScope.drawDieCutBackdrop(
    paths: List<Path>,
    board: MarkerBoard,
    enabled: Boolean,
    locked: Boolean = false,
) {
    if (!enabled) return
    val borderColor = if (locked) MarkerPalette.StickerPaper.copy(alpha = 0.72f) else MarkerPalette.StickerPaper
    val stroke = markerStroke(board.stickerWidth)
    for (p in paths) {
        drawPath(path = p, color = borderColor)
        drawPath(path = p, color = borderColor, style = stroke)
    }
}

internal fun DrawScope.drawMarkerShape(
    path: Path,
    fill: Color,
    board: MarkerBoard,
    strokeWidth: Float = board.inkWidth,
    locked: Boolean = false,
) {
    drawPath(path = path, color = MarkerPalette.spot(fill, locked))
    drawPath(
        path = path,
        color = MarkerPalette.ink(locked),
        style = markerStroke(strokeWidth),
    )
}

internal fun DrawScope.drawRisoSparkle(
    center: Offset,
    radius: Float,
    color: Color,
    strokeWidth: Float,
    locked: Boolean = false,
) {
    val c = MarkerPalette.spot(color, locked)
    val inner = radius * 0.28f
    val star = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + inner * 0.4f, center.y - inner * 0.4f, center.x + radius, center.y)
        quadraticTo(center.x + inner * 0.4f, center.y + inner * 0.4f, center.x, center.y + radius)
        quadraticTo(center.x - inner * 0.4f, center.y + inner * 0.4f, center.x - radius, center.y)
        quadraticTo(center.x - inner * 0.4f, center.y - inner * 0.4f, center.x, center.y - radius)
        close()
    }
    drawPath(path = star, color = c)
    drawPath(path = star, color = MarkerPalette.ink(locked), style = markerStroke(strokeWidth * 0.65f))
}

internal fun DrawScope.drawMoodOverlay(
    board: MarkerBoard,
    state: AnimalMotionState,
    anchorX: Float = 80f,
    anchorY: Float = 18f,
) {
    val ink = MarkerPalette.ink(state.locked)
    val phase = state.breathPhase
    when (state.mood) {
        AnimalMood.CHEERING -> {
            val lift = state.hopProgress * 3.5f
            drawRisoSparkle(
                center = board.pt(16f, 20f - lift),
                radius = board.s(4.6f),
                color = MarkerPalette.Gold,
                strokeWidth = board.thinInkWidth,
                locked = state.locked,
            )
            drawRisoSparkle(
                center = board.pt(84f, 18f - lift * 0.8f),
                radius = board.s(5.0f),
                color = MarkerPalette.KuramaVermilion,
                strokeWidth = board.thinInkWidth,
                locked = state.locked,
            )
            drawRisoSparkle(
                center = board.pt(88f, 34f - lift * 0.5f),
                radius = board.s(3.2f),
                color = MarkerPalette.LeafMatcha,
                strokeWidth = board.thinInkWidth,
                locked = state.locked,
            )
        }

        AnimalMood.THINKING -> {
            val bob = sin(phase * PI).toFloat() * 1.6f
            val bx = anchorX
            val by = anchorY + bob
            val bubble = Path().apply {
                moveTo(board.x(bx - 8f), board.y(by))
                cubicTo(board.x(bx - 9f), board.y(by - 8f), board.x(bx + 9f), board.y(by - 8f), board.x(bx + 8f), board.y(by))
                cubicTo(board.x(bx + 9f), board.y(by + 7f), board.x(bx - 7f), board.y(by + 7f), board.x(bx - 8f), board.y(by))
                close()
            }
            drawMarkerShape(bubble, MarkerPalette.StickerPaper, board, board.thinInkWidth, state.locked)
            drawCircle(
                color = MarkerPalette.StickerPaper,
                radius = board.s(2.1f),
                center = board.pt(bx - 9f, by + 8f),
            )
            drawCircle(
                color = ink,
                radius = board.s(2.1f),
                center = board.pt(bx - 9f, by + 8f),
                style = markerStroke(board.thinInkWidth * 0.85f),
            )
            val qPath = Path().apply {
                moveTo(board.x(bx - 2.3f), board.y(by - 2.2f))
                cubicTo(board.x(bx - 2.0f), board.y(by - 5.2f), board.x(bx + 2.8f), board.y(by - 5.0f), board.x(bx + 2.2f), board.y(by - 1.8f))
                quadraticTo(board.x(bx + 1.4f), board.y(by - 0.2f), board.x(bx), board.y(by + 0.8f))
            }
            drawPath(qPath, color = ink, style = markerStroke(board.thinInkWidth * 0.9f))
            drawCircle(color = ink, radius = board.s(0.95f), center = board.pt(bx, by + 3.2f))
        }

        AnimalMood.SLEEPING -> {
            val drift = phase * 3.5f
            drawSleepZ(board, anchorX - 6f, anchorY + 7f - drift * 0.5f, 4.4f, ink)
            drawSleepZ(board, anchorX + 3f, anchorY - 2f - drift, 6.0f, ink)
        }

        AnimalMood.PROUD -> {
            drawRisoSparkle(
                center = board.pt(anchorX + 2f, anchorY + 1f),
                radius = board.s(4.8f),
                color = MarkerPalette.Gold,
                strokeWidth = board.thinInkWidth,
                locked = state.locked,
            )
        }

        AnimalMood.IDLE -> Unit
    }
}

private fun DrawScope.drawSleepZ(
    board: MarkerBoard,
    cx: Float,
    cy: Float,
    sizeUnits: Float,
    ink: Color,
) {
    val half = sizeUnits * 0.5f
    val zPath = Path().apply {
        moveTo(board.x(cx - half), board.y(cy - half))
        lineTo(board.x(cx + half), board.y(cy - half))
        lineTo(board.x(cx - half), board.y(cy + half))
        lineTo(board.x(cx + half), board.y(cy + half))
    }
    drawPath(path = zPath, color = ink, style = markerStroke(board.thinInkWidth))
}
