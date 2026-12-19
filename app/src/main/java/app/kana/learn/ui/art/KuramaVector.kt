package app.kana.learn.ui.art

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.sin

/**
 * Hand-drawn thick-marker Kurama nine-tailed kitsune fox.
 * Features an iconic fanning 9-tail flame silhouette, sharp dark-tipped fox ears,
 * double cheek tufts, fluffy cream chest ruff, and mischievous kitsune wink.
 */
internal fun DrawScope.drawKuramaVector(state: AnimalMotionState) {
    val b = centeredMarkerBoard()
    val locked = state.locked
    val ink = MarkerPalette.ink(locked)
    val vermilion = MarkerPalette.spot(MarkerPalette.KuramaVermilion, locked)
    val cream = MarkerPalette.spot(MarkerPalette.CreamBelly, locked)
    val charcoal = MarkerPalette.spot(MarkerPalette.SumiCharcoal, locked)
    val gold = MarkerPalette.spot(MarkerPalette.KuramaFlameGold, locked)

    val breathY = when (state.mood) {
        AnimalMood.SLEEPING -> 2.8f + state.breathPhase * 0.7f
        AnimalMood.CHEERING -> -state.hopProgress * 6.0f
        else -> state.breathPhase * 1.0f
    }
    val headTilt = when (state.mood) {
        AnimalMood.THINKING -> state.headTiltDeg
        AnimalMood.PROUD -> -4f
        AnimalMood.SLEEPING -> 4f
        else -> state.breathPhase * 1.1f
    }
    val fanSpread = when (state.mood) {
        AnimalMood.CHEERING -> 1.08f
        AnimalMood.SLEEPING -> 0.78f
        else -> 1.0f
    }
    val waveAmp = when (state.mood) {
        AnimalMood.CHEERING -> 6.5f
        AnimalMood.SLEEPING -> 1.2f
        else -> 3.6f
    }

    val tailAngles = floatArrayOf(-76f, -57f, -38f, -19f, 0f, 19f, 38f, 57f, 76f)
    val tailLengths = floatArrayOf(34f, 39f, 44f, 47f, 49f, 47f, 44f, 39f, 34f)
    val tailPivot = b.pt(50f, 67f)

    val bodyPath = buildKuramaBodyPath(b)
    val leftEarPath = buildKuramaEarPath(b, isLeft = true)
    val rightEarPath = buildKuramaEarPath(b, isLeft = false)
    val headPath = buildKuramaHeadPath(b)

    translate(top = b.s(breathY)) {
        // 1. Die-cut sticker border around all 9 tails + body + sharp fox ears + head
        if (state.showStickerBorder) {
            for (i in tailAngles.indices) {
                val deg = tailAngles[i] * fanSpread + sin(state.tailWagPhase * 2f * PI + i * 0.55).toFloat() * waveAmp
                rotate(degrees = deg, pivot = tailPivot) {
                    drawDieCutBackdrop(listOf(buildFlameTailPath(b, tailLengths[i])), b, enabled = true, locked = locked)
                }
            }
            drawDieCutBackdrop(listOf(bodyPath), b, enabled = true, locked = locked)
            rotate(degrees = headTilt, pivot = b.pt(50f, 56f)) {
                drawDieCutBackdrop(listOf(leftEarPath, rightEarPath, headPath), b, enabled = true, locked = locked)
            }
        }

        // 2. Render 9 flame-curved tails from outer edges toward center
        val drawOrder = intArrayOf(0, 8, 1, 7, 2, 6, 3, 5, 4)
        for (i in drawOrder) {
            val deg = tailAngles[i] * fanSpread + sin(state.tailWagPhase * 2f * PI + i * 0.55).toFloat() * waveAmp
            val len = tailLengths[i]
            val tailShape = buildFlameTailPath(b, len)
            val tailTip = buildTailCreamTipPath(b, len)
            rotate(degrees = deg, pivot = tailPivot) {
                drawPath(tailShape, color = vermilion)
                drawPath(tailTip, color = cream)
                drawPath(tailShape, color = ink, style = markerStroke(b.inkWidth * 0.85f))
            }
        }

        // 3. Sleek seated kitsune torso + fluffy cream chest ruff + charcoal socks
        drawPath(bodyPath, color = vermilion)
        val ruffPath = Path().apply {
            moveTo(b.x(41f), b.y(59f)); lineTo(b.x(38f), b.y(69f)); lineTo(b.x(44f), b.y(68f))
            lineTo(b.x(50f), b.y(76f)); lineTo(b.x(56f), b.y(68f)); lineTo(b.x(62f), b.y(69f))
            lineTo(b.x(59f), b.y(59f)); close()
        }
        drawPath(ruffPath, color = cream)
        drawPath(ruffPath, color = ink, style = markerStroke(b.thinInkWidth * 0.9f))
        drawPath(bodyPath, color = ink, style = markerStroke(b.inkWidth))

        val pawY = if (state.mood == AnimalMood.CHEERING) 82f else 85.5f
        drawKuramaPaw(b, cx = 43.5f, cy = pawY, sockColor = charcoal, ink = ink)
        drawKuramaPaw(b, cx = 56.5f, cy = pawY, sockColor = charcoal, ink = ink)

        // 4. Charismatic angular kitsune head + tall sharp ears
        rotate(degrees = headTilt, pivot = b.pt(50f, 56f)) {
            drawKuramaEar(b, leftEarPath, true, vermilion, charcoal, cream, ink)
            drawKuramaEar(b, rightEarPath, false, vermilion, charcoal, cream, ink)
            drawPath(headPath, color = vermilion)

            val foxMask = Path().apply {
                moveTo(b.x(27f), b.y(49f)); quadraticTo(b.x(39f), b.y(47f), b.x(46f), b.y(50f))
                quadraticTo(b.x(50f), b.y(47f), b.x(54f), b.y(50f))
                quadraticTo(b.x(61f), b.y(47f), b.x(73f), b.y(49f))
                cubicTo(b.x(67f), b.y(57f), b.x(57f), b.y(61.5f), b.x(50f), b.y(62f))
                cubicTo(b.x(43f), b.y(61.5f), b.x(33f), b.y(57f), b.x(27f), b.y(49f)); close()
            }
            drawPath(foxMask, color = cream)
            drawPath(headPath, color = ink, style = markerStroke(b.inkWidth))

            // Forehead kitsune diamond crest
            val crest = Path().apply {
                moveTo(b.x(50f), b.y(33.5f)); lineTo(b.x(52.4f), b.y(36.8f))
                lineTo(b.x(50f), b.y(40.0f)); lineTo(b.x(47.6f), b.y(36.8f)); close()
            }
            drawPath(crest, color = gold)
            drawPath(crest, color = ink, style = markerStroke(b.thinInkWidth * 0.6f))

            drawKuramaEyes(b, state, ink, gold)
            val nose = Path().apply {
                moveTo(b.x(47.6f), b.y(51.8f)); lineTo(b.x(52.4f), b.y(51.8f)); lineTo(b.x(50f), b.y(54.8f)); close()
            }
            drawPath(nose, color = ink)
            drawKuramaMouth(b, state.mood, ink, cream)
        }
    }

    drawMoodOverlay(b, state, anchorX = 83f, anchorY = 16f)
}

private fun DrawScope.drawKuramaEar(
    b: MarkerBoard,
    earPath: Path,
    isLeft: Boolean,
    vermilion: Color,
    charcoal: Color,
    cream: Color,
    ink: Color,
) {
    drawPath(earPath, color = vermilion)
    val tip = Path().apply {
        if (isLeft) {
            moveTo(b.x(29.8f), b.y(19.5f)); lineTo(b.x(30.4f), b.y(27.5f)); lineTo(b.x(36.8f), b.y(26.0f)); close()
        } else {
            moveTo(b.x(70.2f), b.y(19.5f)); lineTo(b.x(69.6f), b.y(27.5f)); lineTo(b.x(63.2f), b.y(26.0f)); close()
        }
    }
    val inner = Path().apply {
        if (isLeft) {
            moveTo(b.x(32.5f), b.y(35.5f)); lineTo(b.x(33.0f), b.y(27.0f)); lineTo(b.x(39.0f), b.y(31.5f)); close()
        } else {
            moveTo(b.x(67.5f), b.y(35.5f)); lineTo(b.x(67.0f), b.y(27.0f)); lineTo(b.x(61.0f), b.y(31.5f)); close()
        }
    }
    drawPath(tip, color = charcoal)
    drawPath(inner, color = cream)
    drawPath(earPath, color = ink, style = markerStroke(b.inkWidth))
}

private fun DrawScope.drawKuramaEyes(b: MarkerBoard, state: AnimalMotionState, ink: Color, gold: Color) {
    val stroke = markerStroke(b.thinInkWidth * 1.15f)
    when (state.mood) {
        AnimalMood.CHEERING -> {
            drawPath(Path().apply { moveTo(b.x(35f), b.y(46.2f)); quadraticTo(b.x(39.5f), b.y(41.5f), b.x(44f), b.y(46.2f)) }, ink, style = stroke)
            drawPath(Path().apply { moveTo(b.x(56f), b.y(46.2f)); quadraticTo(b.x(60.5f), b.y(41.5f), b.x(65f), b.y(46.2f)) }, ink, style = stroke)
        }
        AnimalMood.SLEEPING -> {
            drawPath(Path().apply { moveTo(b.x(35.5f), b.y(45.0f)); quadraticTo(b.x(39.5f), b.y(48.8f), b.x(43.5f), b.y(45.0f)) }, ink, style = stroke)
            drawPath(Path().apply { moveTo(b.x(56.5f), b.y(45.0f)); quadraticTo(b.x(60.5f), b.y(48.8f), b.x(64.5f), b.y(45.0f)) }, ink, style = stroke)
        }
        AnimalMood.PROUD -> {
            drawFoxAlmondEye(b, 39.5f, 45.2f, ink, gold)
            val wink = Path().apply { moveTo(b.x(56.5f), b.y(45.5f)); lineTo(b.x(61.5f), b.y(43.2f)); lineTo(b.x(65.0f), b.y(46.5f)) }
            drawPath(wink, ink, style = stroke)
        }
        AnimalMood.IDLE, AnimalMood.THINKING -> {
            if (state.blinkAmount > 0.65f) {
                drawLine(ink, b.pt(35.5f, 45.4f), b.pt(43.5f, 45.4f), strokeWidth = b.thinInkWidth * 1.1f, cap = StrokeCap.Round)
                drawLine(ink, b.pt(56.5f, 45.4f), b.pt(64.5f, 45.4f), strokeWidth = b.thinInkWidth * 1.1f, cap = StrokeCap.Round)
            } else {
                drawFoxAlmondEye(b, 39.5f, 45.2f, ink, gold)
                if (state.mood == AnimalMood.IDLE && state.earPerkPhase > 0.55f) {
                    val wink = Path().apply { moveTo(b.x(56.5f), b.y(45.5f)); lineTo(b.x(61.5f), b.y(43.5f)); lineTo(b.x(64.8f), b.y(46.5f)) }
                    drawPath(wink, ink, style = stroke)
                } else {
                    drawFoxAlmondEye(b, 60.5f, 45.2f, ink, gold)
                }
            }
        }
    }
}

private fun DrawScope.drawFoxAlmondEye(b: MarkerBoard, cx: Float, cy: Float, ink: Color, iris: Color) {
    val outerX = if (cx < 50f) cx - 4.4f else cx + 4.4f
    val innerX = if (cx < 50f) cx + 3.6f else cx - 3.6f
    val eye = Path().apply {
        moveTo(b.x(outerX), b.y(cy - 1.2f))
        quadraticTo(b.x(cx), b.y(cy - 3.8f), b.x(innerX), b.y(cy + 0.8f))
        quadraticTo(b.x(cx), b.y(cy + 3.2f), b.x(outerX), b.y(cy - 1.2f)); close()
    }
    drawPath(eye, iris)
    drawPath(eye, ink, style = markerStroke(b.thinInkWidth * 0.9f))
    drawCircle(ink, b.s(1.55f), b.pt(cx, cy))
}

private fun DrawScope.drawKuramaMouth(b: MarkerBoard, mood: AnimalMood, ink: Color, cream: Color) {
    val stroke = markerStroke(b.thinInkWidth)
    when (mood) {
        AnimalMood.CHEERING -> {
            drawPath(Path().apply { moveTo(b.x(44.5f), b.y(56.5f)); quadraticTo(b.x(50f), b.y(60.5f), b.x(55.5f), b.y(56.5f)) }, ink, style = stroke)
            val fang = Path().apply { moveTo(b.x(52.8f), b.y(57.2f)); lineTo(b.x(54.2f), b.y(59.2f)); lineTo(b.x(55.0f), b.y(56.8f)); close() }
            drawPath(fang, cream); drawPath(fang, ink, style = markerStroke(b.thinInkWidth * 0.6f))
        }
        AnimalMood.THINKING -> drawPath(Path().apply { moveTo(b.x(46.5f), b.y(57.5f)); quadraticTo(b.x(50f), b.y(56.2f), b.x(53.5f), b.y(57.2f)) }, ink, style = stroke)
        else -> drawPath(Path().apply { moveTo(b.x(45.2f), b.y(56.8f)); quadraticTo(b.x(50.2f), b.y(59.6f), b.x(55.2f), b.y(56.0f)) }, ink, style = stroke)
    }
}

private fun DrawScope.drawKuramaPaw(b: MarkerBoard, cx: Float, cy: Float, sockColor: Color, ink: Color) {
    val paw = Path().apply {
        moveTo(b.x(cx - 4.2f), b.y(cy))
        cubicTo(b.x(cx - 4.6f), b.y(cy - 3.6f), b.x(cx + 4.6f), b.y(cy - 3.6f), b.x(cx + 4.2f), b.y(cy))
        cubicTo(b.x(cx + 4.5f), b.y(cy + 3.4f), b.x(cx - 4.5f), b.y(cy + 3.4f), b.x(cx - 4.2f), b.y(cy)); close()
    }
    drawPath(paw, sockColor); drawPath(paw, ink, style = markerStroke(b.inkWidth * 0.85f))
}

private fun buildFlameTailPath(b: MarkerBoard, length: Float): Path = Path().apply {
    val tipY = 67f - length
    moveTo(b.x(46f), b.y(67f))
    cubicTo(b.x(41.5f), b.y(67f - length * 0.42f), b.x(43.2f), b.y(67f - length * 0.80f), b.x(50f), b.y(tipY))
    cubicTo(b.x(56.8f), b.y(67f - length * 0.80f), b.x(58.5f), b.y(67f - length * 0.42f), b.x(54f), b.y(67f)); close()
}

private fun buildTailCreamTipPath(b: MarkerBoard, length: Float): Path = Path().apply {
    val tipY = 67f - length
    val seamY = 67f - length * 0.68f
    moveTo(b.x(45.2f), b.y(seamY))
    quadraticTo(b.x(46.6f), b.y(67f - length * 0.88f), b.x(50f), b.y(tipY))
    quadraticTo(b.x(53.4f), b.y(67f - length * 0.88f), b.x(54.8f), b.y(seamY))
    quadraticTo(b.x(50f), b.y(seamY + 2.5f), b.x(45.2f), b.y(seamY)); close()
}

private fun buildKuramaBodyPath(b: MarkerBoard): Path = Path().apply {
    moveTo(b.x(40f), b.y(60f)); cubicTo(b.x(35f), b.y(70f), b.x(35f), b.y(82f), b.x(40f), b.y(86.5f))
    lineTo(b.x(60f), b.y(86.5f)); cubicTo(b.x(65f), b.y(82f), b.x(65f), b.y(70f), b.x(60f), b.y(60f)); close()
}

private fun buildKuramaEarPath(b: MarkerBoard, isLeft: Boolean): Path = Path().apply {
    if (isLeft) {
        moveTo(b.x(30.5f), b.y(38.5f)); quadraticTo(b.x(27.5f), b.y(27f), b.x(29.8f), b.y(19.2f))
        quadraticTo(b.x(38f), b.y(23f), b.x(43.5f), b.y(32f)); close()
    } else {
        moveTo(b.x(69.5f), b.y(38.5f)); quadraticTo(b.x(72.5f), b.y(27f), b.x(70.2f), b.y(19.2f))
        quadraticTo(b.x(62f), b.y(23f), b.x(56.5f), b.y(32f)); close()
    }
}

private fun buildKuramaHeadPath(b: MarkerBoard): Path = Path().apply {
    moveTo(b.x(50f), b.y(30.5f))
    cubicTo(b.x(61f), b.y(30.5f), b.x(68.5f), b.y(35f), b.x(71f), b.y(42.5f))
    lineTo(b.x(76.5f), b.y(45.0f)); lineTo(b.x(72.2f), b.y(48.2f)); lineTo(b.x(74.5f), b.y(51.8f))
    cubicTo(b.x(67f), b.y(57.5f), b.x(57.5f), b.y(61.5f), b.x(50f), b.y(62.2f))
    cubicTo(b.x(42.5f), b.y(61.5f), b.x(33f), b.y(57.5f), b.x(25.5f), b.y(51.8f))
    lineTo(b.x(27.8f), b.y(48.2f)); lineTo(b.x(23.5f), b.y(45.0f)); lineTo(b.x(29f), b.y(42.5f))
    cubicTo(b.x(31.5f), b.y(35f), b.x(39f), b.y(30.5f), b.x(50f), b.y(30.5f)); close()
}
