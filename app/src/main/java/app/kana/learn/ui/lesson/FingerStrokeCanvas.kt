package app.kana.learn.ui.lesson

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.audio.BenchoFoleySynthesizer
import app.kana.learn.audio.FoleySound
import app.kana.learn.audio.HapticComposer
import app.kana.learn.audio.HapticCue
import app.kana.learn.model.AnswerPhase
import app.kana.learn.model.LessonQuestion
import app.kana.learn.ui.components.KanaSprings
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.motion.*
import app.kana.learn.ui.theme.*
import kotlin.math.hypot
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Interactive finger stroke-hook tracing stage (ExerciseKind.STROKE_TRACE).
 * Pairs a >= 240dp square drawing plate, faint 156sp guide glyph, animated vermilion
 * StrokePathAnimator guide, and thick finger-drag ink drawing with travel verification.
 */
@Composable
internal fun FingerStrokeCanvas(
    question: LessonQuestion,
    phase: AnswerPhase,
    soundFxEnabled: Boolean,
    hapticsEnabled: Boolean,
    onCompleteStrokeTrace: (passed: Boolean) -> Unit,
    onContinueAfterReveal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val context = LocalContext.current
    val haptics = remember(context) { HapticComposer.getInstance(context) }
    val foley = remember { BenchoFoleySynthesizer.getInstance() }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val guideStrokes = remember(question.heroGlyph) { normalizedPointsToStrokes(guidePolylinesForKana(question.heroGlyph)) }
    val completedStrokes = remember(question.id) { mutableStateListOf<List<Offset>>() }
    val activeStroke = remember(question.id) { mutableStateListOf<Offset>() }
    var drawTick by remember(question.id) { mutableIntStateOf(0) }
    var totalTravelPx by remember(question.id) { mutableFloatStateOf(0f) }
    var canvasSidePx by remember(question.id) { mutableFloatStateOf(0f) }
    var validationCue by remember(question.id) { mutableStateOf("") }
    var sparkTrigger by remember(question.id) { mutableIntStateOf(0) }
    var verified by remember(question.id) { mutableStateOf(false) }
    val shakeAnim = remember(question.id) { Animatable(0f) }
    val dashGuide = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f) }

    val isCorrectRevealed = phase == AnswerPhase.REVEALED_CORRECT
    val hasInk = completedStrokes.isNotEmpty() || activeStroke.isNotEmpty()

    fun hasMinimumStrokeTravel(): Boolean {
        if (canvasSidePx <= 1f) return false
        val allPts = completedStrokes.flatten() + activeStroke
        if (allPts.size < 4) return false
        val spanX = allPts.maxOf { it.x } - allPts.minOf { it.x }
        val spanY = allPts.maxOf { it.y } - allPts.minOf { it.y }
        return (spanX >= canvasSidePx * 0.14f || spanY >= canvasSidePx * 0.14f) &&
            totalTravelPx >= canvasSidePx * 0.42f
    }

    fun handleVerifyStroke() {
        if (verified || isCorrectRevealed) return
        if (!hasMinimumStrokeTravel()) {
            validationCue = "Trace the full stroke path across the guide."
            haptics.play(HapticCue.WRONG, hapticsEnabled = hapticsEnabled)
            foley.play(FoleySound.BUMP, enabled = soundFxEnabled)
            if (!reduceMotion) {
                scope.launch {
                    val px = with(density) { 8.dp.toPx() }
                    shakeAnim.snapTo(0f)
                    shakeAnim.animateTo(px, KanaSprings.interactive)
                    shakeAnim.animateTo(-px * 0.75f, KanaSprings.interactive)
                    shakeAnim.animateTo(0f, KanaSprings.snappy)
                }
            }
            return
        }
        verified = true
        validationCue = ""
        sparkTrigger += 1
        haptics.play(HapticCue.CORRECT, hapticsEnabled = hapticsEnabled)
        foley.play(FoleySound.PAID, enabled = soundFxEnabled)
        scope.launch {
            delay(240L)
            onCompleteStrokeTrace(true)
        }
    }

    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CardDealContainer(cardKey = question.id, modifier = Modifier.weight(1f).fillMaxWidth()) {
            StudyPlate(
                elevated = false,
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    PromptHeaderTag(label = question.promptLabel, isReask = question.isReask)

                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(vertical = 8.dp)
                            .sizeIn(minWidth = 240.dp, minHeight = 240.dp, maxWidth = 312.dp, maxHeight = 312.dp)
                            .aspectRatio(1f)
                            .graphicsLayer { translationX = shakeAnim.value }
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.elevatedL2)
                            .border(
                                width = if (isCorrectRevealed || verified) 1.5.dp else 0.5.dp,
                                color = if (isCorrectRevealed || verified) palette.matcha else palette.divider,
                                shape = RoundedCornerShape(16.dp),
                            )
                            .onSizeChanged { canvasSidePx = minOf(it.width, it.height).toFloat() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val col = palette.divider.copy(alpha = 0.65f)
                            val w = 1.dp.toPx()
                            drawLine(col, Offset(size.width * 0.5f, size.height * 0.08f), Offset(size.width * 0.5f, size.height * 0.92f), w, pathEffect = dashGuide)
                            drawLine(col, Offset(size.width * 0.08f, size.height * 0.5f), Offset(size.width * 0.92f, size.height * 0.5f), w, pathEffect = dashGuide)
                        }

                        Text(
                            text = question.heroGlyph,
                            color = palette.inkPrimary.copy(alpha = 0.14f),
                            fontFamily = glyphFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 156.sp,
                            lineHeight = 164.sp,
                            textAlign = TextAlign.Center,
                        )

                        StrokePathAnimator(
                            strokes = guideStrokes,
                            strokeColor = palette.vermilion.copy(alpha = 0.34f),
                            guideColor = palette.vermilion.copy(alpha = 0.16f),
                            activeStrokeColor = palette.vermilion.copy(alpha = 0.62f),
                            strokeWidth = 5.dp,
                            durationPerStrokeMs = 760,
                            repeat = true,
                            playKey = question.id,
                            modifier = Modifier.fillMaxSize(),
                        )

                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(question.id, verified, isCorrectRevealed) {
                                    if (verified || isCorrectRevealed) return@pointerInput
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            validationCue = ""
                                            activeStroke.clear()
                                            activeStroke.add(start)
                                            drawTick += 1
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            val pos = change.position
                                            val prev = activeStroke.lastOrNull()
                                            if (prev == null) {
                                                activeStroke.add(pos)
                                                drawTick += 1
                                            } else {
                                                val seg = hypot(pos.x - prev.x, pos.y - prev.y)
                                                if (seg >= 2f) {
                                                    totalTravelPx += seg
                                                    activeStroke.add(pos)
                                                    drawTick += 1
                                                }
                                            }
                                        },
                                        onDragEnd = {
                                            if (activeStroke.isNotEmpty()) {
                                                completedStrokes.add(activeStroke.toList())
                                                activeStroke.clear()
                                                drawTick += 1
                                            }
                                        },
                                        onDragCancel = {
                                            if (activeStroke.isNotEmpty()) {
                                                completedStrokes.add(activeStroke.toList())
                                                activeStroke.clear()
                                                drawTick += 1
                                            }
                                        },
                                    )
                                },
                        ) {
                            if (drawTick < 0) return@Canvas
                            val inkStroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            val drawStrokePath: (List<Offset>) -> Unit = { pts ->
                                if (pts.size == 1) {
                                    drawCircle(palette.vermilion, radius = 6.dp.toPx(), center = pts[0])
                                } else if (pts.size >= 2) {
                                    val path = Path().apply {
                                        moveTo(pts[0].x, pts[0].y)
                                        for (i in 1 until pts.size) {
                                            val p = pts[i - 1]
                                            val c = pts[i]
                                            quadraticTo(p.x, p.y, (p.x + c.x) * 0.5f, (p.y + c.y) * 0.5f)
                                        }
                                        lineTo(pts.last().x, pts.last().y)
                                    }
                                    drawPath(path, color = palette.vermilion, style = inkStroke)
                                }
                            }
                            completedStrokes.forEach(drawStrokePath)
                            if (activeStroke.isNotEmpty()) drawStrokePath(activeStroke)
                        }

                        InkSparkBurst(sparkTrigger, palette.vermilion, Modifier.align(Alignment.Center), palette.matcha, 60.dp)
                    }

                    val caption = validationCue.ifBlank { question.strokeHookCue.ifBlank { "Trace along the vermilion guide." } }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (validationCue.isNotBlank()) palette.vermilionSoft else palette.elevatedL2)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(caption, color = if (validationCue.isNotBlank()) palette.vermilion else palette.inkSecondary, style = KanaType.footnote, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!isCorrectRevealed) {
                val clearInt = remember { MutableInteractionSource() }
                val clearPressed by clearInt.collectIsPressedAsState()
                Box(
                    modifier = Modifier
                        .height(52.dp).defaultMinSize(minWidth = 92.dp)
                        .iosPressScale(pressed = clearPressed && hasInk)
                        .clip(CircleShape)
                        .background(if (hasInk) palette.studyPlate else palette.elevatedL2.copy(alpha = 0.6f))
                        .clickable(enabled = hasInk && !verified, interactionSource = clearInt, indication = null, role = Role.Button) {
                            completedStrokes.clear(); activeStroke.clear(); totalTravelPx = 0f; validationCue = ""; drawTick += 1
                            haptics.play(HapticCue.TICK, hapticsEnabled = hapticsEnabled)
                        }.padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center,
                ) { Text("Clear", color = if (hasInk) palette.inkPrimary else palette.inkMuted, style = KanaType.headline) }
            }
            val ctaInt = remember { MutableInteractionSource() }
            val ctaPressed by ctaInt.collectIsPressedAsState()
            Box(
                modifier = Modifier
                    .weight(1f).height(52.dp)
                    .iosPressScale(pressed = ctaPressed)
                    .clip(CircleShape)
                    .background(if (isCorrectRevealed) palette.matcha else palette.vermilion)
                    .clickable(enabled = isCorrectRevealed || !verified, interactionSource = ctaInt, indication = null, role = Role.Button) {
                        if (isCorrectRevealed) onContinueAfterReveal() else handleVerifyStroke()
                    },
                contentAlignment = Alignment.Center,
            ) { Text(if (isCorrectRevealed) "Got it" else "Check stroke", color = Color.White, style = KanaType.headline) }
        }
    }
}

private fun guidePolylinesForKana(glyph: String): List<List<Offset>> = when (glyph.trim()) {
    "ぬ" -> listOf(listOf(Offset(0.35f, 0.20f), Offset(0.36f, 0.48f), Offset(0.42f, 0.72f)), listOf(Offset(0.62f, 0.23f), Offset(0.48f, 0.56f), Offset(0.24f, 0.66f), Offset(0.32f, 0.40f), Offset(0.66f, 0.36f), Offset(0.80f, 0.58f), Offset(0.68f, 0.78f), Offset(0.58f, 0.70f), Offset(0.72f, 0.66f), Offset(0.86f, 0.78f)))
    "め" -> listOf(listOf(Offset(0.35f, 0.20f), Offset(0.36f, 0.48f), Offset(0.42f, 0.72f)), listOf(Offset(0.62f, 0.23f), Offset(0.48f, 0.56f), Offset(0.24f, 0.66f), Offset(0.32f, 0.40f), Offset(0.66f, 0.36f), Offset(0.80f, 0.58f), Offset(0.66f, 0.78f)))
    "わ" -> listOf(listOf(Offset(0.36f, 0.16f), Offset(0.36f, 0.84f)), listOf(Offset(0.20f, 0.36f), Offset(0.47f, 0.30f), Offset(0.20f, 0.62f), Offset(0.52f, 0.34f), Offset(0.79f, 0.46f), Offset(0.78f, 0.70f), Offset(0.60f, 0.82f)))
    "れ" -> listOf(listOf(Offset(0.35f, 0.16f), Offset(0.35f, 0.84f)), listOf(Offset(0.19f, 0.36f), Offset(0.46f, 0.30f), Offset(0.19f, 0.62f), Offset(0.54f, 0.36f), Offset(0.65f, 0.54f), Offset(0.68f, 0.78f), Offset(0.87f, 0.66f)))
    "ね" -> listOf(listOf(Offset(0.34f, 0.16f), Offset(0.34f, 0.84f)), listOf(Offset(0.18f, 0.36f), Offset(0.45f, 0.30f), Offset(0.18f, 0.62f), Offset(0.56f, 0.34f), Offset(0.73f, 0.58f), Offset(0.64f, 0.79f), Offset(0.56f, 0.70f), Offset(0.70f, 0.68f), Offset(0.84f, 0.79f)))
    "る" -> listOf(listOf(Offset(0.30f, 0.21f), Offset(0.68f, 0.19f), Offset(0.32f, 0.48f), Offset(0.64f, 0.44f), Offset(0.76f, 0.68f), Offset(0.56f, 0.82f), Offset(0.40f, 0.74f), Offset(0.50f, 0.67f), Offset(0.59f, 0.76f)))
    "ろ" -> listOf(listOf(Offset(0.30f, 0.21f), Offset(0.68f, 0.19f), Offset(0.32f, 0.48f), Offset(0.64f, 0.44f), Offset(0.75f, 0.68f), Offset(0.56f, 0.82f), Offset(0.36f, 0.83f)))
    "シ" -> listOf(listOf(Offset(0.25f, 0.24f), Offset(0.42f, 0.31f)), listOf(Offset(0.19f, 0.47f), Offset(0.36f, 0.54f)), listOf(Offset(0.29f, 0.80f), Offset(0.58f, 0.68f), Offset(0.83f, 0.31f)))
    "ツ" -> listOf(listOf(Offset(0.24f, 0.24f), Offset(0.32f, 0.43f)), listOf(Offset(0.46f, 0.20f), Offset(0.53f, 0.39f)), listOf(Offset(0.79f, 0.25f), Offset(0.66f, 0.58f), Offset(0.31f, 0.82f)))
    "ソ" -> listOf(listOf(Offset(0.28f, 0.23f), Offset(0.39f, 0.44f)), listOf(Offset(0.76f, 0.24f), Offset(0.60f, 0.60f), Offset(0.30f, 0.82f)))
    "ン" -> listOf(listOf(Offset(0.23f, 0.30f), Offset(0.42f, 0.39f)), listOf(Offset(0.28f, 0.78f), Offset(0.58f, 0.66f), Offset(0.82f, 0.34f)))
    else -> listOf(listOf(Offset(0.26f, 0.30f), Offset(0.74f, 0.30f)), listOf(Offset(0.50f, 0.20f), Offset(0.46f, 0.56f), Offset(0.68f, 0.78f)))
}
