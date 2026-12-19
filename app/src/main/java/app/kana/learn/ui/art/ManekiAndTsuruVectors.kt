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
 * Hand-drawn thick-marker Maneki-neko calico lucky cat with waving paw & gold bell,
 * plus crisp folded Origami Tsuru paper crane with flapping wings.
 */
internal fun DrawScope.drawManekiVector(state: AnimalMotionState) {
    val b = centeredMarkerBoard()
    val locked = state.locked
    val ink = MarkerPalette.ink(locked)
    val cream = MarkerPalette.spot(MarkerPalette.CreamBelly, locked)
    val ochre = MarkerPalette.spot(MarkerPalette.ShibaOchre, locked)
    val charcoal = MarkerPalette.spot(MarkerPalette.SumiCharcoal, locked)
    val gold = MarkerPalette.spot(MarkerPalette.Gold, locked)
    val pink = MarkerPalette.spot(MarkerPalette.BlushPink, locked)

    val breathY = when (state.mood) {
        AnimalMood.SLEEPING -> 3.0f + state.breathPhase * 0.7f
        AnimalMood.CHEERING -> -state.hopProgress * 6.0f
        else -> state.breathPhase * 1.0f
    }
    val pawWaveDeg = when (state.mood) {
        AnimalMood.CHEERING -> sin(state.tailWagPhase * 2f * PI).toFloat() * 18f
        AnimalMood.SLEEPING -> -16f
        else -> sin(state.tailWagPhase * 2f * PI).toFloat() * 9.5f
    }
    val headTilt = when (state.mood) {
        AnimalMood.THINKING -> state.headTiltDeg
        AnimalMood.PROUD -> -3.5f
        AnimalMood.SLEEPING -> 4.5f
        else -> state.breathPhase * 0.9f
    }

    val bodyPath = buildManekiBodyPath(b)
    val raisedPawPath = buildManekiRaisedPawPath(b)
    val headPath = buildManekiHeadPath(b)
    val leftEarPath = buildManekiEarPath(b, isLeft = true)
    val rightEarPath = buildManekiEarPath(b, isLeft = false)
    val tailPath = buildManekiTailPath(b)

    translate(top = b.s(breathY)) {
        if (state.showStickerBorder) {
            drawDieCutBackdrop(listOf(tailPath, bodyPath), b, enabled = true, locked = locked)
            rotate(degrees = pawWaveDeg, pivot = b.pt(31f, 62f)) {
                drawDieCutBackdrop(listOf(raisedPawPath), b, enabled = true, locked = locked)
            }
            rotate(degrees = headTilt, pivot = b.pt(50f, 52f)) {
                drawDieCutBackdrop(listOf(leftEarPath, rightEarPath, headPath), b, enabled = true, locked = locked)
            }
        }

        drawMarkerShape(tailPath, MarkerPalette.SumiCharcoal, b, b.inkWidth * 0.9f, locked)
        drawPath(bodyPath, color = cream)
        val bodySpot = Path().apply {
            moveTo(b.x(56f), b.y(66f))
            cubicTo(b.x(68f), b.y(66f), b.x(72f), b.y(78f), b.x(64f), b.y(85f))
            cubicTo(b.x(57f), b.y(84f), b.x(53f), b.y(74f), b.x(56f), b.y(66f)); close()
        }
        drawPath(bodySpot, color = ochre)
        drawPath(bodyPath, color = ink, style = markerStroke(b.inkWidth))

        // Oval gold Koban coin held on chest
        drawOval(gold, b.pt(44f, 67f), Size(b.s(13.5f), b.s(16.5f)))
        drawOval(ink, b.pt(44f, 67f), Size(b.s(13.5f), b.s(16.5f)), style = markerStroke(b.thinInkWidth))
        drawLine(ink, b.pt(50.7f, 70.5f), b.pt(50.7f, 80.0f), strokeWidth = b.thinInkWidth * 0.85f, cap = StrokeCap.Round)
        drawLine(ink, b.pt(47.2f, 75.2f), b.pt(54.2f, 75.2f), strokeWidth = b.thinInkWidth * 0.85f, cap = StrokeCap.Round)

        // Red collar + dangling gold lucky bell
        val collar = Path().apply {
            moveTo(b.x(33.5f), b.y(56.5f)); quadraticTo(b.x(50f), b.y(62.2f), b.x(66.5f), b.y(56.5f))
            lineTo(b.x(65.5f), b.y(61.8f)); quadraticTo(b.x(50f), b.y(66.8f), b.x(34.5f), b.y(61.8f)); close()
        }
        drawMarkerShape(collar, MarkerPalette.BandanaRed, b, b.inkWidth * 0.88f, locked)
        drawCircle(gold, b.s(4.2f), b.pt(50f, 65.5f))
        drawCircle(ink, b.s(4.2f), b.pt(50f, 65.5f), style = markerStroke(b.thinInkWidth))
        drawLine(ink, b.pt(47.2f, 66.2f), b.pt(52.8f, 66.2f), strokeWidth = b.thinInkWidth * 0.85f, cap = StrokeCap.Round)

        // Raised beckoning left paw + tucked right paw
        rotate(degrees = pawWaveDeg, pivot = b.pt(31f, 62f)) {
            drawMarkerShape(raisedPawPath, MarkerPalette.CreamBelly, b, b.inkWidth * 0.92f, locked)
            drawCircle(pink, b.s(2.4f), b.pt(24.5f, 48.0f))
        }
        drawOval(cream, b.pt(55.5f, 76f), Size(b.s(11f), b.s(8.5f)))
        drawOval(ink, b.pt(55.5f, 76f), Size(b.s(11f), b.s(8.5f)), style = markerStroke(b.thinInkWidth))

        // Rounded calico cat head + pointed ears + asymmetric patches
        rotate(degrees = headTilt, pivot = b.pt(50f, 52f)) {
            drawMarkerShape(leftEarPath, MarkerPalette.ShibaOchre, b, b.inkWidth, locked)
            drawMarkerShape(rightEarPath, MarkerPalette.SumiCharcoal, b, b.inkWidth, locked)
            drawPath(Path().apply { moveTo(b.x(30f), b.y(30f)); lineTo(b.x(30f), b.y(20.5f)); lineTo(b.x(37.5f), b.y(26.5f)); close() }, pink)
            drawPath(Path().apply { moveTo(b.x(70f), b.y(30f)); lineTo(b.x(70f), b.y(20.5f)); lineTo(b.x(62.5f), b.y(26.5f)); close() }, pink)

            drawPath(headPath, color = cream)
            val leftPatch = Path().apply {
                moveTo(b.x(26.5f), b.y(38f)); cubicTo(b.x(28f), b.y(26f), b.x(40f), b.y(22.5f), b.x(49f), b.y(23.5f))
                cubicTo(b.x(46f), b.y(33f), b.x(37f), b.y(38f), b.x(26.5f), b.y(38f)); close()
            }
            val rightPatch = Path().apply {
                moveTo(b.x(56f), b.y(24f)); cubicTo(b.x(66f), b.y(25f), b.x(73f), b.y(31f), b.x(74.5f), b.y(39f))
                cubicTo(b.x(66f), b.y(39f), b.x(60f), b.y(33f), b.x(56f), b.y(24f)); close()
            }
            drawPath(leftPatch, color = ochre)
            drawPath(rightPatch, color = charcoal)
            drawPath(headPath, color = ink, style = markerStroke(b.inkWidth))

            drawManekiEyes(b, state, ink)
            val nose = Path().apply { moveTo(b.x(47.4f), b.y(45f)); lineTo(b.x(52.6f), b.y(45f)); lineTo(b.x(50f), b.y(48f)); close() }
            drawPath(nose, pink); drawPath(nose, ink, style = markerStroke(b.thinInkWidth * 0.7f))
            val smile = Path().apply {
                moveTo(b.x(44.2f), b.y(50.6f)); quadraticTo(b.x(47.2f), b.y(53.4f), b.x(50f), b.y(49.6f))
                quadraticTo(b.x(52.8f), b.y(53.4f), b.x(55.8f), b.y(50.6f))
            }
            drawPath(smile, ink, style = markerStroke(b.thinInkWidth))

            val wStroke = b.thinInkWidth * 0.85f
            listOf(Triple(21f, 43f, 44.5f), Triple(20.5f, 47.5f, 47.5f), Triple(22f, 52f, 50.2f)).forEach { (ox, oy, iy) ->
                drawLine(ink, b.pt(ox, oy), b.pt(31.2f, iy), strokeWidth = wStroke, cap = StrokeCap.Round)
                drawLine(ink, b.pt(100f - ox, oy), b.pt(68.8f, iy), strokeWidth = wStroke, cap = StrokeCap.Round)
            }
        }
    }
    drawMoodOverlay(b, state, anchorX = 82f, anchorY = 18f)
}

private fun DrawScope.drawManekiEyes(b: MarkerBoard, state: AnimalMotionState, ink: Color) {
    val stroke = markerStroke(b.thinInkWidth * 1.15f)
    when (state.mood) {
        AnimalMood.CHEERING, AnimalMood.PROUD -> {
            drawPath(Path().apply { moveTo(b.x(35f), b.y(42f)); quadraticTo(b.x(39f), b.y(37.2f), b.x(43f), b.y(42f)) }, ink, style = stroke)
            drawPath(Path().apply { moveTo(b.x(57f), b.y(42f)); quadraticTo(b.x(61f), b.y(37.2f), b.x(65f), b.y(42f)) }, ink, style = stroke)
        }
        AnimalMood.SLEEPING -> {
            drawPath(Path().apply { moveTo(b.x(35f), b.y(41f)); quadraticTo(b.x(39f), b.y(44.5f), b.x(43f), b.y(41f)) }, ink, style = stroke)
            drawPath(Path().apply { moveTo(b.x(57f), b.y(41f)); quadraticTo(b.x(61f), b.y(44.5f), b.x(65f), b.y(41f)) }, ink, style = stroke)
        }
        AnimalMood.IDLE, AnimalMood.THINKING -> {
            if (state.blinkAmount > 0.65f) {
                drawLine(ink, b.pt(35.5f, 41f), b.pt(42.5f, 41f), strokeWidth = b.thinInkWidth * 1.1f, cap = StrokeCap.Round)
                drawLine(ink, b.pt(57.5f, 41f), b.pt(64.5f, 41f), strokeWidth = b.thinInkWidth * 1.1f, cap = StrokeCap.Round)
            } else {
                val dx = if (state.mood == AnimalMood.THINKING) 1.0f else 0f
                drawCircle(ink, b.s(2.55f), b.pt(39f + dx, 41f))
                drawCircle(ink, b.s(2.55f), b.pt(61f + dx, 41f))
            }
        }
    }
}

internal fun DrawScope.drawTsuruVector(state: AnimalMotionState) {
    val b = centeredMarkerBoard()
    val locked = state.locked
    val ink = MarkerPalette.ink(locked)
    val cream = MarkerPalette.spot(MarkerPalette.CreamBelly, locked)
    val gold = MarkerPalette.spot(MarkerPalette.Gold, locked)

    val floatY = when (state.mood) {
        AnimalMood.SLEEPING -> 4.5f + state.breathPhase * 0.6f
        AnimalMood.CHEERING -> -state.hopProgress * 6.5f
        else -> state.breathPhase * 2.2f
    }
    val flapDeg = when (state.mood) {
        AnimalMood.CHEERING -> sin(state.tailWagPhase * 2f * PI).toFloat() * 16f
        AnimalMood.SLEEPING -> 14f
        AnimalMood.PROUD -> -10f + state.breathPhase * 3f
        else -> sin(state.tailWagPhase * 2f * PI).toFloat() * 7.5f
    }
    val tilt = if (state.mood == AnimalMood.THINKING) state.headTiltDeg else 0f

    val backWing = Path().apply { moveTo(b.x(42f), b.y(52f)); lineTo(b.x(22f), b.y(22f)); lineTo(b.x(56f), b.y(46f)); close() }
    val frontWing = Path().apply { moveTo(b.x(44f), b.y(56f)); lineTo(b.x(76f), b.y(23f)); lineTo(b.x(63f), b.y(58f)); close() }
    val bodyDiamond = Path().apply { moveTo(b.x(31f), b.y(59f)); lineTo(b.x(52f), b.y(45f)); lineTo(b.x(70f), b.y(59f)); lineTo(b.x(51f), b.y(76f)); close() }
    val neckAndHead = Path().apply { moveTo(b.x(35f), b.y(61f)); lineTo(b.x(24f), b.y(33f)); lineTo(b.x(14f), b.y(39f)); lineTo(b.x(24f), b.y(43f)); lineTo(b.x(31f), b.y(64f)); close() }
    val tailSpike = Path().apply { moveTo(b.x(63f), b.y(57f)); lineTo(b.x(84f), b.y(34f)); lineTo(b.x(71f), b.y(63f)); close() }

    translate(top = b.s(floatY)) {
        rotate(degrees = tilt, pivot = b.pt(50f, 56f)) {
            if (state.showStickerBorder) {
                rotate(degrees = -flapDeg, pivot = b.pt(48f, 50f)) { drawDieCutBackdrop(listOf(backWing), b, true, locked) }
                drawDieCutBackdrop(listOf(neckAndHead, tailSpike, bodyDiamond), b, true, locked)
                rotate(degrees = flapDeg, pivot = b.pt(52f, 56f)) { drawDieCutBackdrop(listOf(frontWing), b, true, locked) }
            }

            rotate(degrees = -flapDeg, pivot = b.pt(48f, 50f)) {
                drawMarkerShape(backWing, MarkerPalette.CreamBelly, b, b.inkWidth, locked)
                drawLine(ink.copy(alpha = 0.35f), b.pt(25f, 26f), b.pt(47f, 49f), strokeWidth = b.thinInkWidth * 0.7f, cap = StrokeCap.Round)
            }
            drawMarkerShape(tailSpike, MarkerPalette.KuramaVermilion, b, b.inkWidth, locked)
            drawMarkerShape(neckAndHead, MarkerPalette.KuramaVermilion, b, b.inkWidth, locked)

            val headFold = Path().apply { moveTo(b.x(24f), b.y(33f)); lineTo(b.x(14f), b.y(39f)); lineTo(b.x(23.5f), b.y(40.5f)); close() }
            drawPath(headFold, cream); drawPath(headFold, ink, style = markerStroke(b.thinInkWidth * 0.85f))
            if (state.mood == AnimalMood.SLEEPING) {
                drawLine(ink, b.pt(20.5f, 38.2f), b.pt(24f, 38.2f), strokeWidth = b.thinInkWidth * 0.9f, cap = StrokeCap.Round)
            } else {
                drawCircle(ink, b.s(1.55f), b.pt(22.5f, 37.8f))
            }

            drawMarkerShape(bodyDiamond, MarkerPalette.KuramaVermilion, b, b.inkWidth, locked)
            val lowerFacet = Path().apply { moveTo(b.x(31f), b.y(59f)); lineTo(b.x(70f), b.y(59f)); lineTo(b.x(51f), b.y(76f)); close() }
            drawPath(lowerFacet, cream); drawPath(lowerFacet, ink, style = markerStroke(b.thinInkWidth))

            rotate(degrees = flapDeg, pivot = b.pt(52f, 56f)) {
                drawMarkerShape(frontWing, MarkerPalette.KuramaVermilion, b, b.inkWidth, locked)
                drawLine(ink, b.pt(76f, 23f), b.pt(55f, 56f), strokeWidth = b.thinInkWidth * 0.85f, cap = StrokeCap.Round)
                if (state.mood == AnimalMood.PROUD) drawCircle(gold, b.s(2.1f), b.pt(67f, 36f))
            }
        }
    }
    drawMoodOverlay(b, state, anchorX = 83f, anchorY = 17f)
}

private fun buildManekiBodyPath(b: MarkerBoard): Path = Path().apply {
    moveTo(b.x(33f), b.y(58f)); cubicTo(b.x(27f), b.y(69f), b.x(28f), b.y(83f), b.x(38f), b.y(86.5f))
    lineTo(b.x(63f), b.y(86.5f)); cubicTo(b.x(73f), b.y(83f), b.x(73f), b.y(69f), b.x(67f), b.y(58f)); close()
}

private fun buildManekiRaisedPawPath(b: MarkerBoard): Path = Path().apply {
    moveTo(b.x(32f), b.y(65f)); cubicTo(b.x(22f), b.y(63f), b.x(17f), b.y(54f), b.x(19f), b.y(45f))
    cubicTo(b.x(20.5f), b.y(40f), b.x(28.5f), b.y(40.5f), b.x(30f), b.y(47f))
    cubicTo(b.x(31f), b.y(53f), b.x(34f), b.y(58f), b.x(35f), b.y(62f)); close()
}

private fun buildManekiHeadPath(b: MarkerBoard): Path = Path().apply {
    moveTo(b.x(50f), b.y(23f)); cubicTo(b.x(67f), b.y(23f), b.x(75.5f), b.y(32f), b.x(75.5f), b.y(44f))
    cubicTo(b.x(75.5f), b.y(55f), b.x(65f), b.y(59.5f), b.x(50f), b.y(59.5f))
    cubicTo(b.x(35f), b.y(59.5f), b.x(24.5f), b.y(55f), b.x(24.5f), b.y(44f))
    cubicTo(b.x(24.5f), b.y(32f), b.x(33f), b.y(23f), b.x(50f), b.y(23f)); close()
}

private fun buildManekiEarPath(b: MarkerBoard, isLeft: Boolean): Path = Path().apply {
    if (isLeft) {
        moveTo(b.x(26f), b.y(34f)); quadraticTo(b.x(25f), b.y(22f), b.x(28.5f), b.y(15.5f))
        quadraticTo(b.x(37f), b.y(18f), b.x(43f), b.y(25f)); close()
    } else {
        moveTo(b.x(74f), b.y(34f)); quadraticTo(b.x(75f), b.y(22f), b.x(71.5f), b.y(15.5f))
        quadraticTo(b.x(63f), b.y(18f), b.x(57f), b.y(25f)); close()
    }
}

private fun buildManekiTailPath(b: MarkerBoard): Path = Path().apply {
    moveTo(b.x(68f), b.y(78f)); cubicTo(b.x(81f), b.y(79f), b.x(87f), b.y(69f), b.x(82f), b.y(61f))
    cubicTo(b.x(79f), b.y(57f), b.x(72f), b.y(61f), b.x(75f), b.y(66f))
    cubicTo(b.x(76f), b.y(69f), b.x(73f), b.y(73f), b.x(67f), b.y(73f)); close()
}
