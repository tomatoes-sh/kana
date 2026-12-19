package app.kana.learn.ui.art

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.sin

/**
 * Hand-drawn thick-marker Tanuki (Japanese raccoon dog) companion.
 * Features a chubby cream belly, dark bandit eye mask with bright expressive eyes,
 * striped fluffy tail, round ears, indigo scarf, and iconic matcha transformation head leaf.
 */
internal fun DrawScope.drawTanukiVector(state: AnimalMotionState) {
    val board = centeredMarkerBoard()
    val locked = state.locked
    val ink = MarkerPalette.ink(locked)
    val fur = MarkerPalette.spot(MarkerPalette.TanukiTaupe, locked)
    val deep = MarkerPalette.spot(MarkerPalette.TanukiDeep, locked)
    val mask = MarkerPalette.spot(MarkerPalette.SumiCharcoal, locked)
    val cream = MarkerPalette.spot(MarkerPalette.CreamBelly, locked)

    val breathY = when (state.mood) {
        AnimalMood.SLEEPING -> 3.0f + state.breathPhase * 0.9f
        AnimalMood.CHEERING -> -state.hopProgress * 6.0f
        else -> state.breathPhase * 1.1f
    }
    val tailWag = when (state.mood) {
        AnimalMood.CHEERING -> sin(state.tailWagPhase * 2f * PI).toFloat() * 12f
        AnimalMood.SLEEPING -> -3f
        else -> sin(state.tailWagPhase * 2f * PI).toFloat() * 5.5f
    }
    val headTilt = when (state.mood) {
        AnimalMood.THINKING -> state.headTiltDeg
        AnimalMood.PROUD -> -3f
        AnimalMood.SLEEPING -> 5f
        else -> state.breathPhase * 1.0f
    }
    val leafBounce = state.earPerkPhase * 6.5f

    val tailPath = buildTanukiTailPath(board)
    val bodyPath = buildTanukiBodyPath(board)
    val headPath = buildTanukiHeadPath(board)
    val leftEarPath = buildTanukiEarPath(board, cx = 31f, cy = 26f)
    val rightEarPath = buildTanukiEarPath(board, cx = 69f, cy = 26f)
    val leafPath = buildTanukiLeafPath(board)

    translate(top = board.s(breathY)) {
        // 1. Die-cut sticker border silhouette
        if (state.showStickerBorder) {
            rotate(degrees = tailWag, pivot = board.pt(67f, 74f)) {
                drawDieCutBackdrop(listOf(tailPath), board, enabled = true, locked = locked)
            }
            drawDieCutBackdrop(listOf(bodyPath), board, enabled = true, locked = locked)
            rotate(degrees = headTilt, pivot = board.pt(50f, 54f)) {
                drawDieCutBackdrop(listOf(leftEarPath, rightEarPath, headPath), board, enabled = true, locked = locked)
                rotate(degrees = leafBounce, pivot = board.pt(50f, 23f)) {
                    drawDieCutBackdrop(listOf(leafPath), board, enabled = true, locked = locked)
                }
            }
        }

        // 2. Plump striped tanuki tail
        rotate(degrees = tailWag, pivot = board.pt(67f, 74f)) {
            drawPath(tailPath, color = fur)
            // Two bold horizontal marker stripes across fluffy tail
            drawLine(mask, board.pt(71f, 65f), board.pt(81f, 71f), strokeWidth = board.s(4.2f), cap = StrokeCap.Round)
            drawLine(mask, board.pt(77f, 57f), board.pt(86f, 62f), strokeWidth = board.s(4.0f), cap = StrokeCap.Round)
            drawPath(tailPath, color = ink, style = markerStroke(board.inkWidth))
        }

        // 3. Round cozy chubby body + big cream belly
        drawPath(bodyPath, color = fur)
        drawOval(
            color = cream,
            topLeft = board.pt(33.5f, 60.5f),
            size = Size(board.s(33f), board.s(24.5f)),
        )
        // Subtle happy belly fold mark
        val bellyLine = Path().apply {
            moveTo(board.x(44.5f), board.y(78.5f))
            quadraticTo(board.x(50f), board.y(80.5f), board.x(55.5f), board.y(78.5f))
        }
        drawPath(bellyLine, color = ink.copy(alpha = 0.45f), style = markerStroke(board.thinInkWidth * 0.75f))
        drawPath(bodyPath, color = ink, style = markerStroke(board.inkWidth))

        // Indigo bookworm study scarf around neck
        val scarf = Path().apply {
            moveTo(board.x(33.5f), board.y(57.5f))
            quadraticTo(board.x(50f), board.y(63.5f), board.x(66.5f), board.y(57.5f))
            lineTo(board.x(65f), board.y(63.2f))
            quadraticTo(board.x(50f), board.y(68.2f), board.x(35f), board.y(63.2f))
            close()
        }
        val scarfTail = Path().apply {
            moveTo(board.x(38f), board.y(63f))
            lineTo(board.x(34.5f), board.y(72.5f))
            lineTo(board.x(41.5f), board.y(71.5f))
            lineTo(board.x(43f), board.y(64f))
            close()
        }
        drawMarkerShape(scarfTail, MarkerPalette.Indigo, board, board.thinInkWidth, locked)
        drawMarkerShape(scarf, MarkerPalette.Indigo, board, board.inkWidth * 0.88f, locked)

        // Short stubby dark tanuki paws
        val pawY = if (state.mood == AnimalMood.CHEERING) 80.5f else 84.5f
        drawTanukiPaw(board, cx = 37.5f, cy = pawY, fill = deep, ink = ink)
        drawTanukiPaw(board, cx = 62.5f, cy = pawY, fill = deep, ink = ink)

        // 4. Round head + round dark ears + matcha head leaf + bandit mask
        rotate(degrees = headTilt, pivot = board.pt(50f, 54f)) {
            drawMarkerShape(leftEarPath, MarkerPalette.TanukiDeep, board, board.inkWidth, locked)
            drawCircle(color = cream, radius = board.s(3.2f), center = board.pt(31.5f, 26.8f))
            drawMarkerShape(rightEarPath, MarkerPalette.TanukiDeep, board, board.inkWidth, locked)
            drawCircle(color = cream, radius = board.s(3.2f), center = board.pt(68.5f, 26.8f))

            drawPath(headPath, color = fur)
            // Classic twin-teardrop dark Tanuki bandit mask
            drawOval(
                color = mask,
                topLeft = board.pt(28.5f, 35.5f),
                size = Size(board.s(17.5f), board.s(13.2f)),
            )
            drawOval(
                color = mask,
                topLeft = board.pt(54.0f, 35.5f),
                size = Size(board.s(17.5f), board.s(13.2f)),
            )
            // Soft cream muzzle & forehead bridge
            drawOval(
                color = cream,
                topLeft = board.pt(39.2f, 43.2f),
                size = Size(board.s(21.6f), board.s(14.0f)),
            )
            drawPath(headPath, color = ink, style = markerStroke(board.inkWidth))

            // Iconic Matcha transformation leaf perched on head
            rotate(degrees = leafBounce, pivot = board.pt(50f, 23f)) {
                drawMarkerShape(leafPath, MarkerPalette.LeafMatcha, board, board.inkWidth * 0.88f, locked)
                val vein = Path().apply {
                    moveTo(board.x(49.5f), board.y(22.5f))
                    quadraticTo(board.x(50.5f), board.y(17.0f), board.x(53.5f), board.y(13.2f))
                }
                drawPath(vein, color = ink, style = markerStroke(board.thinInkWidth * 0.85f))
            }

            // Bright cream eyes inside dark bandit mask for crystal legibility on OLED dark
            drawTanukiEyes(board, state, cream, ink)

            // Button nose + gentle smile
            drawOval(
                color = ink,
                topLeft = board.pt(46.8f, 44.6f),
                size = Size(board.s(6.4f), board.s(4.4f)),
            )
            val mouth = Path().apply {
                when (state.mood) {
                    AnimalMood.THINKING -> {
                        moveTo(board.x(47f), board.y(52.2f))
                        quadraticTo(board.x(50f), board.y(51.0f), board.x(53f), board.y(52.4f))
                    }
                    else -> {
                        moveTo(board.x(44.5f), board.y(51.2f))
                        quadraticTo(board.x(47.3f), board.y(54.0f), board.x(50f), board.y(50.6f))
                        quadraticTo(board.x(52.7f), board.y(54.0f), board.x(55.5f), board.y(51.2f))
                    }
                }
            }
            drawPath(mouth, color = ink, style = markerStroke(board.thinInkWidth))
        }
    }

    drawMoodOverlay(board, state, anchorX = 82f, anchorY = 18f)
}

private fun DrawScope.drawTanukiEyes(
    board: MarkerBoard,
    state: AnimalMotionState,
    cream: Color,
    ink: Color,
) {
    val lightStroke = markerStroke(board.thinInkWidth * 1.1f)
    when (state.mood) {
        AnimalMood.CHEERING, AnimalMood.PROUD -> {
            val lArc = Path().apply {
                moveTo(board.x(33.5f), board.y(42.5f))
                quadraticTo(board.x(37.2f), board.y(38.2f), board.x(41.0f), board.y(42.5f))
            }
            val rArc = Path().apply {
                moveTo(board.x(59.0f), board.y(42.5f))
                quadraticTo(board.x(62.8f), board.y(38.2f), board.x(66.5f), board.y(42.5f))
            }
            drawPath(lArc, color = cream, style = lightStroke)
            drawPath(rArc, color = cream, style = lightStroke)
        }

        AnimalMood.SLEEPING -> {
            val lArc = Path().apply {
                moveTo(board.x(33.5f), board.y(41.5f))
                quadraticTo(board.x(37.2f), board.y(45.0f), board.x(41.0f), board.y(41.5f))
            }
            val rArc = Path().apply {
                moveTo(board.x(59.0f), board.y(41.5f))
                quadraticTo(board.x(62.8f), board.y(45.0f), board.x(66.5f), board.y(41.5f))
            }
            drawPath(lArc, color = cream, style = lightStroke)
            drawPath(rArc, color = cream, style = lightStroke)
        }

        AnimalMood.IDLE, AnimalMood.THINKING -> {
            if (state.blinkAmount > 0.65f) {
                drawLine(cream, board.pt(34f, 41.8f), board.pt(40.5f, 41.8f), strokeWidth = board.thinInkWidth * 1.1f, cap = StrokeCap.Round)
                drawLine(cream, board.pt(59.5f, 41.8f), board.pt(66f, 41.8f), strokeWidth = board.thinInkWidth * 1.1f, cap = StrokeCap.Round)
            } else {
                val shiftX = if (state.mood == AnimalMood.THINKING) 1.0f else 0f
                drawCircle(color = cream, radius = board.s(3.2f), center = board.pt(37.5f, 41.8f))
                drawCircle(color = cream, radius = board.s(3.2f), center = board.pt(62.5f, 41.8f))
                drawCircle(color = ink, radius = board.s(1.65f), center = board.pt(37.5f + shiftX, 41.8f))
                drawCircle(color = ink, radius = board.s(1.65f), center = board.pt(62.5f + shiftX, 41.8f))
            }
        }
    }
}

private fun DrawScope.drawTanukiPaw(board: MarkerBoard, cx: Float, cy: Float, fill: Color, ink: Color) {
    val paw = Path().apply {
        moveTo(board.x(cx - 5.2f), board.y(cy))
        cubicTo(board.x(cx - 5.5f), board.y(cy - 4.2f), board.x(cx + 5.5f), board.y(cy - 4.2f), board.x(cx + 5.2f), board.y(cy))
        cubicTo(board.x(cx + 5.5f), board.y(cy + 4.2f), board.x(cx - 5.5f), board.y(cy + 4.2f), board.x(cx - 5.2f), board.y(cy))
        close()
    }
    drawPath(paw, color = fill)
    drawPath(paw, color = ink, style = markerStroke(board.inkWidth * 0.88f))
}

private fun buildTanukiTailPath(board: MarkerBoard): Path = Path().apply {
    moveTo(board.x(67f), board.y(76f))
    cubicTo(board.x(82f), board.y(78f), board.x(91f), board.y(66f), board.x(87f), board.y(56f))
    cubicTo(board.x(83f), board.y(49f), board.x(71f), board.y(54f), board.x(66f), board.y(66f))
    close()
}

private fun buildTanukiBodyPath(board: MarkerBoard): Path = Path().apply {
    moveTo(board.x(33f), board.y(57f))
    cubicTo(board.x(24f), board.y(68f), board.x(25f), board.y(83f), board.x(36f), board.y(87f))
    lineTo(board.x(64f), board.y(87f))
    cubicTo(board.x(75f), board.y(83f), board.x(76f), board.y(68f), board.x(67f), board.y(57f))
    close()
}

private fun buildTanukiHeadPath(board: MarkerBoard): Path = Path().apply {
    moveTo(board.x(50f), board.y(23.5f))
    cubicTo(board.x(68f), board.y(23.5f), board.x(77f), board.y(33f), board.x(76.5f), board.y(45.5f))
    cubicTo(board.x(76f), board.y(56.5f), board.x(65f), board.y(60.5f), board.x(50f), board.y(60.5f))
    cubicTo(board.x(35f), board.y(60.5f), board.x(24f), board.y(56.5f), board.x(23.5f), board.y(45.5f))
    cubicTo(board.x(23f), board.y(33f), board.x(32f), board.y(23.5f), board.x(50f), board.y(23.5f))
    close()
}

private fun buildTanukiEarPath(board: MarkerBoard, cx: Float, cy: Float): Path = Path().apply {
    moveTo(board.x(cx - 7.5f), board.y(cy))
    cubicTo(board.x(cx - 8f), board.y(cy - 8.5f), board.x(cx + 8f), board.y(cy - 8.5f), board.x(cx + 7.5f), board.y(cy))
    cubicTo(board.x(cx + 8f), board.y(cy + 7.5f), board.x(cx - 8f), board.y(cy + 7.5f), board.x(cx - 7.5f), board.y(cy))
    close()
}

private fun buildTanukiLeafPath(board: MarkerBoard): Path = Path().apply {
    moveTo(board.x(49.5f), board.y(23.5f))
    cubicTo(board.x(40.5f), board.y(21.5f), board.x(41.5f), board.y(12.5f), board.x(54.5f), board.y(11.0f))
    cubicTo(board.x(60.5f), board.y(17.5f), board.x(56.5f), board.y(23.5f), board.x(49.5f), board.y(23.5f))
    close()
}
