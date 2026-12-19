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
 * Hand-drawn naive 2D thick-marker Shiba Inu companion.
 * Triangular ears with pink interiors, cream maro eyebrows & urajiro cheeks,
 * red knotted bandana with cream dots, curled wagging tail, and 5 animated moods.
 */
internal fun DrawScope.drawShibaVector(state: AnimalMotionState) {
    val b = centeredMarkerBoard()
    val locked = state.locked
    val ink = MarkerPalette.ink(locked)
    val ochre = MarkerPalette.spot(MarkerPalette.ShibaOchre, locked)
    val cream = MarkerPalette.spot(MarkerPalette.CreamBelly, locked)
    val pink = MarkerPalette.spot(MarkerPalette.BlushPink, locked)

    val breathY = when (state.mood) {
        AnimalMood.SLEEPING -> 3.0f + state.breathPhase * 0.8f
        AnimalMood.CHEERING -> -state.hopProgress * 6.5f
        else -> state.breathPhase * 1.1f
    }
    val tailSwingDeg = when (state.mood) {
        AnimalMood.CHEERING -> sin(state.tailWagPhase * 2f * PI).toFloat() * 14f
        AnimalMood.SLEEPING -> -5f + state.breathPhase * 1.5f
        else -> sin(state.tailWagPhase * 2f * PI).toFloat() * 6.5f
    }
    val headTilt = when (state.mood) {
        AnimalMood.THINKING -> state.headTiltDeg
        AnimalMood.PROUD -> -3.5f
        AnimalMood.SLEEPING -> 4.5f
        else -> state.breathPhase * 1.2f
    }
    val earTwitch = state.earPerkPhase * 4.5f
    val pawY = if (state.mood == AnimalMood.CHEERING) 80f else 84f

    val tailPath = buildShibaTailPath(b)
    val bodyPath = buildShibaBodyPath(b)
    val leftEarPath = buildShibaEarPath(b, isLeft = true)
    val rightEarPath = buildShibaEarPath(b, isLeft = false)
    val headPath = buildShibaHeadPath(b)
    val leftPawPath = buildShibaPawPath(b, cx = 40f, cy = pawY)
    val rightPawPath = buildShibaPawPath(b, cx = 60f, cy = pawY)

    translate(top = b.s(breathY)) {
        // 1. Die-cut warm off-white sticker outer silhouette
        if (state.showStickerBorder) {
            rotate(degrees = tailSwingDeg, pivot = b.pt(68f, 70f)) {
                drawDieCutBackdrop(listOf(tailPath), b, enabled = true, locked = locked)
            }
            drawDieCutBackdrop(listOf(bodyPath, leftPawPath, rightPawPath), b, enabled = true, locked = locked)
            rotate(degrees = headTilt, pivot = b.pt(50f, 54f)) {
                rotate(degrees = -earTwitch, pivot = b.pt(31f, 30f)) {
                    drawDieCutBackdrop(listOf(leftEarPath), b, enabled = true, locked = locked)
                }
                rotate(degrees = earTwitch, pivot = b.pt(69f, 30f)) {
                    drawDieCutBackdrop(listOf(rightEarPath), b, enabled = true, locked = locked)
                }
                drawDieCutBackdrop(listOf(headPath), b, enabled = true, locked = locked)
            }
        }

        // 2. Curled wagging Shiba tail behind right haunch
        rotate(degrees = tailSwingDeg, pivot = b.pt(68f, 70f)) {
            drawPath(tailPath, color = ochre)
            val tailInner = Path().apply {
                moveTo(b.x(75f), b.y(52f))
                cubicTo(b.x(81f), b.y(52f), b.x(81f), b.y(61f), b.x(73f), b.y(61f))
                cubicTo(b.x(69f), b.y(60f), b.x(70f), b.y(53f), b.x(75f), b.y(52f)); close()
            }
            drawPath(tailInner, color = cream)
            drawPath(tailPath, color = ink, style = markerStroke(b.inkWidth))
            val curlLine = Path().apply {
                moveTo(b.x(75f), b.y(55f)); quadraticTo(b.x(78f), b.y(58f), b.x(73f), b.y(60f))
            }
            drawPath(curlLine, color = ink, style = markerStroke(b.thinInkWidth))
        }

        // 3. Plump seated body + cream chest bib
        drawPath(bodyPath, color = ochre)
        val chestBib = Path().apply {
            moveTo(b.x(39f), b.y(61f))
            cubicTo(b.x(36f), b.y(72f), b.x(39f), b.y(85f), b.x(50f), b.y(86f))
            cubicTo(b.x(61f), b.y(85f), b.x(64f), b.y(72f), b.x(61f), b.y(61f)); close()
        }
        drawPath(chestBib, color = cream)
        drawPath(bodyPath, color = ink, style = markerStroke(b.inkWidth))

        // 4. Red knotted Japanese bandana + cream polka-dots
        val bandanaPath = Path().apply {
            moveTo(b.x(33f), b.y(57f)); quadraticTo(b.x(50f), b.y(62f), b.x(67f), b.y(57f))
            lineTo(b.x(64f), b.y(64f)); lineTo(b.x(50f), b.y(73f)); lineTo(b.x(36f), b.y(64f)); close()
        }
        val knotPath = Path().apply {
            moveTo(b.x(65f), b.y(59f)); lineTo(b.x(72f), b.y(57f)); lineTo(b.x(71f), b.y(63f)); close()
        }
        drawMarkerShape(knotPath, MarkerPalette.BandanaRed, b, b.thinInkWidth, locked)
        drawMarkerShape(bandanaPath, MarkerPalette.BandanaRed, b, b.inkWidth * 0.92f, locked)
        drawCircle(cream, b.s(1.3f), b.pt(44f, 64f))
        drawCircle(cream, b.s(1.3f), b.pt(56f, 64f))
        drawCircle(cream, b.s(1.3f), b.pt(50f, 68f))

        // 5. Stubby front paws with crisp toe ticks
        drawShibaPaw(b, leftPawPath, cx = 40f, cy = pawY, cream = cream, ink = ink)
        drawShibaPaw(b, rightPawPath, cx = 60f, cy = pawY, cream = cream, ink = ink)

        // 6. Head + perked triangular ears + urajiro face
        rotate(degrees = headTilt, pivot = b.pt(50f, 54f)) {
            rotate(degrees = -earTwitch, pivot = b.pt(31f, 30f)) {
                drawMarkerShape(leftEarPath, MarkerPalette.ShibaOchre, b, b.inkWidth, locked)
                val innerL = Path().apply {
                    moveTo(b.x(26.5f), b.y(29.5f)); lineTo(b.x(25.2f), b.y(19.5f)); lineTo(b.x(35.0f), b.y(25.0f)); close()
                }
                drawPath(innerL, color = pink)
            }
            rotate(degrees = earTwitch, pivot = b.pt(69f, 30f)) {
                drawMarkerShape(rightEarPath, MarkerPalette.ShibaOchre, b, b.inkWidth, locked)
                val innerR = Path().apply {
                    moveTo(b.x(73.5f), b.y(29.5f)); lineTo(b.x(74.8f), b.y(19.5f)); lineTo(b.x(65.0f), b.y(25.0f)); close()
                }
                drawPath(innerR, color = pink)
            }

            drawPath(headPath, color = ochre)
            val urajiro = Path().apply {
                moveTo(b.x(23.5f), b.y(45f))
                cubicTo(b.x(29f), b.y(41f), b.x(41f), b.y(42f), b.x(45.5f), b.y(39f))
                quadraticTo(b.x(50f), b.y(36.5f), b.x(54.5f), b.y(39f))
                cubicTo(b.x(59f), b.y(42f), b.x(71f), b.y(41f), b.x(76.5f), b.y(45f))
                cubicTo(b.x(75f), b.y(54f), b.x(64f), b.y(59.5f), b.x(50f), b.y(59.5f))
                cubicTo(b.x(36f), b.y(59.5f), b.x(25f), b.y(54f), b.x(23.5f), b.y(45f)); close()
            }
            drawPath(urajiro, color = cream)
            drawPath(headPath, color = ink, style = markerStroke(b.inkWidth))

            // Iconic cream Shiba maro eyebrow dots & rosy cheeks
            val browLiftL = if (state.mood == AnimalMood.THINKING) -1.5f else 0f
            drawOval(cream, b.pt(35.8f, 29.8f + browLiftL), Size(b.s(6.2f), b.s(3.8f)))
            drawOval(cream, b.pt(58.0f, 29.8f), Size(b.s(6.2f), b.s(3.8f)))
            drawOval(pink.copy(alpha = 0.72f), b.pt(27.5f, 45.2f), Size(b.s(7.4f), b.s(4.6f)))
            drawOval(pink.copy(alpha = 0.72f), b.pt(65.1f, 45.2f), Size(b.s(7.4f), b.s(4.6f)))

            drawShibaEyes(b, state, ink)
            val nose = Path().apply {
                moveTo(b.x(46.8f), b.y(44.2f)); quadraticTo(b.x(50f), b.y(43.2f), b.x(53.2f), b.y(44.2f))
                quadraticTo(b.x(52.4f), b.y(47.4f), b.x(50f), b.y(48.0f))
                quadraticTo(b.x(47.6f), b.y(47.4f), b.x(46.8f), b.y(44.2f)); close()
            }
            drawPath(nose, color = ink)
            drawShibaMouth(b, state.mood, ink, pink)
        }
    }

    drawMoodOverlay(b, state, anchorX = 82f, anchorY = 18f)
}

private fun DrawScope.drawShibaEyes(b: MarkerBoard, state: AnimalMotionState, ink: Color) {
    val stroke = markerStroke(b.thinInkWidth * 1.15f)
    when (state.mood) {
        AnimalMood.CHEERING, AnimalMood.PROUD -> {
            drawPath(Path().apply { moveTo(b.x(34.5f), b.y(40.5f)); quadraticTo(b.x(38.5f), b.y(35.8f), b.x(42.5f), b.y(40.5f)) }, ink, style = stroke)
            drawPath(Path().apply { moveTo(b.x(57.5f), b.y(40.5f)); quadraticTo(b.x(61.5f), b.y(35.8f), b.x(65.5f), b.y(40.5f)) }, ink, style = stroke)
        }
        AnimalMood.SLEEPING -> {
            drawPath(Path().apply { moveTo(b.x(34.5f), b.y(39.2f)); quadraticTo(b.x(38.5f), b.y(43.2f), b.x(42.5f), b.y(39.2f)) }, ink, style = stroke)
            drawPath(Path().apply { moveTo(b.x(57.5f), b.y(39.2f)); quadraticTo(b.x(61.5f), b.y(43.2f), b.x(65.5f), b.y(39.2f)) }, ink, style = stroke)
        }
        AnimalMood.IDLE, AnimalMood.THINKING -> {
            if (state.blinkAmount > 0.65f) {
                drawLine(ink, b.pt(35f, 39.5f), b.pt(42f, 39.5f), strokeWidth = b.thinInkWidth * 1.1f, cap = StrokeCap.Round)
                drawLine(ink, b.pt(58f, 39.5f), b.pt(65f, 39.5f), strokeWidth = b.thinInkWidth * 1.1f, cap = StrokeCap.Round)
            } else {
                val dx = if (state.mood == AnimalMood.THINKING) 1.2f else 0f
                val dy = if (state.mood == AnimalMood.THINKING) -0.8f else 0f
                drawCircle(ink, b.s(2.65f), b.pt(38.5f + dx, 39.5f + dy))
                drawCircle(ink, b.s(2.65f), b.pt(61.5f + dx, 39.5f + dy))
            }
        }
    }
}

private fun DrawScope.drawShibaMouth(b: MarkerBoard, mood: AnimalMood, ink: Color, pink: Color) {
    val stroke = markerStroke(b.thinInkWidth * 1.05f)
    when (mood) {
        AnimalMood.CHEERING -> {
            val tongue = Path().apply {
                moveTo(b.x(45f), b.y(50f)); quadraticTo(b.x(50f), b.y(57.5f), b.x(55f), b.y(50f)); close()
            }
            drawPath(tongue, pink); drawPath(tongue, ink, style = stroke)
            val wTop = Path().apply {
                moveTo(b.x(43.5f), b.y(49.5f)); quadraticTo(b.x(47f), b.y(52f), b.x(50f), b.y(49f))
                quadraticTo(b.x(53f), b.y(52f), b.x(56.5f), b.y(49.5f))
            }
            drawPath(wTop, ink, style = stroke)
        }
        AnimalMood.THINKING -> drawCircle(ink, b.s(1.6f), b.pt(51.5f, 51.8f), style = markerStroke(b.thinInkWidth * 0.95f))
        else -> {
            val wSmile = Path().apply {
                moveTo(b.x(44.2f), b.y(50.8f)); quadraticTo(b.x(47.2f), b.y(53.4f), b.x(50f), b.y(49.8f))
                quadraticTo(b.x(52.8f), b.y(53.4f), b.x(55.8f), b.y(50.8f))
            }
            drawPath(wSmile, ink, style = stroke)
        }
    }
}

private fun DrawScope.drawShibaPaw(b: MarkerBoard, pawPath: Path, cx: Float, cy: Float, cream: Color, ink: Color) {
    drawPath(pawPath, color = cream)
    drawPath(pawPath, color = ink, style = markerStroke(b.inkWidth * 0.9f))
    drawLine(ink, b.pt(cx - 1.6f, cy + 1.5f), b.pt(cx - 1.6f, cy + 4.0f), strokeWidth = b.thinInkWidth * 0.85f, cap = StrokeCap.Round)
    drawLine(ink, b.pt(cx + 1.6f, cy + 1.5f), b.pt(cx + 1.6f, cy + 4.0f), strokeWidth = b.thinInkWidth * 0.85f, cap = StrokeCap.Round)
}

private fun buildShibaTailPath(b: MarkerBoard): Path = Path().apply {
    moveTo(b.x(66f), b.y(72f))
    cubicTo(b.x(84f), b.y(72f), b.x(89f), b.y(56f), b.x(81f), b.y(47f))
    cubicTo(b.x(74f), b.y(41f), b.x(63f), b.y(48f), b.x(66f), b.y(59f))
    cubicTo(b.x(67f), b.y(63f), b.x(66f), b.y(68f), b.x(66f), b.y(72f)); close()
}

private fun buildShibaBodyPath(b: MarkerBoard): Path = Path().apply {
    moveTo(b.x(35f), b.y(58f)); cubicTo(b.x(28f), b.y(68f), b.x(28f), b.y(82f), b.x(36f), b.y(86f))
    lineTo(b.x(64f), b.y(86f)); cubicTo(b.x(72f), b.y(82f), b.x(72f), b.y(68f), b.x(65f), b.y(58f)); close()
}

private fun buildShibaEarPath(b: MarkerBoard, isLeft: Boolean): Path = Path().apply {
    if (isLeft) {
        moveTo(b.x(24.5f), b.y(35f)); quadraticTo(b.x(21f), b.y(22f), b.x(23.5f), b.y(14f))
        quadraticTo(b.x(33f), b.y(16f), b.x(41.5f), b.y(24.5f)); close()
    } else {
        moveTo(b.x(75.5f), b.y(35f)); quadraticTo(b.x(79f), b.y(22f), b.x(76.5f), b.y(14f))
        quadraticTo(b.x(67f), b.y(16f), b.x(58.5f), b.y(24.5f)); close()
    }
}

private fun buildShibaHeadPath(b: MarkerBoard): Path = Path().apply {
    moveTo(b.x(50f), b.y(22.5f))
    cubicTo(b.x(65f), b.y(22.5f), b.x(74f), b.y(30f), b.x(77.5f), b.y(41.5f))
    quadraticTo(b.x(81f), b.y(45.5f), b.x(76f), b.y(49.5f))
    cubicTo(b.x(72f), b.y(57f), b.x(62f), b.y(60.5f), b.x(50f), b.y(60.5f))
    cubicTo(b.x(38f), b.y(60.5f), b.x(28f), b.y(57f), b.x(24f), b.y(49.5f))
    quadraticTo(b.x(19f), b.y(45.5f), b.x(22.5f), b.y(41.5f))
    cubicTo(b.x(26f), b.y(30f), b.x(35f), b.y(22.5f), b.x(50f), b.y(22.5f)); close()
}

private fun buildShibaPawPath(b: MarkerBoard, cx: Float, cy: Float): Path = Path().apply {
    moveTo(b.x(cx - 5.5f), b.y(cy))
    cubicTo(b.x(cx - 6f), b.y(cy - 4.8f), b.x(cx + 6f), b.y(cy - 4.8f), b.x(cx + 5.5f), b.y(cy))
    cubicTo(b.x(cx + 6f), b.y(cy + 4.8f), b.x(cx - 6f), b.y(cy + 4.8f), b.x(cx - 5.5f), b.y(cy)); close()
}
