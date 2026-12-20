package app.kana.learn.ui.lesson

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import app.kana.learn.audio.BenchoFoleySynthesizer
import app.kana.learn.audio.FoleySound
import app.kana.learn.audio.HapticComposer
import app.kana.learn.audio.HapticCue
import app.kana.learn.model.AnswerPhase
import app.kana.learn.model.LessonQuestion
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.KanaSprings
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.motion.CardDealContainer
import app.kana.learn.ui.motion.InkSparkBurst
import app.kana.learn.ui.motion.StrokePathAnimator
import app.kana.learn.ui.motion.normalizedPointsToStrokes
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaMotion
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaStudyGlyphType
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.studyGlyphFontFamily
import kotlin.math.hypot
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Interactive finger stroke-hook tracing stage (ExerciseKind.STROKE_TRACE).
 * Pairs a >= 240dp square drawing plate, faint guide glyph, animated Sunny Yuzu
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
    val reduceMotion = rememberEffectiveReduceMotion()
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val context = LocalContext.current
    val haptics = remember(context) { HapticComposer.getInstance(context) }
    val foley = remember { BenchoFoleySynthesizer.getInstance() }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val innerRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)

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
                    val px = with(density) { KanaSpacing.sm.toPx() }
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
            delay(KanaMotion.STROKE_VERIFY_DELAY_MS)
            onCompleteStrokeTrace(true)
        }
    }

    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(KanaSpacing.md)) {
        CardDealContainer(cardKey = question.id, modifier = Modifier.weight(1f).fillMaxWidth()) {
            StudyPlate(
                elevated = false,
                cornerRadius = KanaRadii.card,
                contentPadding = PaddingValues(KanaSpacing.md),
                modifier = Modifier.fillMaxSize(),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    PromptHeaderTag(label = question.promptLabel, isReask = question.isReask)

                    val padShape = RoundedCornerShape(innerRadius)
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(vertical = KanaSpacing.sm)
                            .sizeIn(
                                minWidth = KanaSpacing.strokePadMin,
                                minHeight = KanaSpacing.strokePadMin,
                                maxWidth = KanaSpacing.strokePadMax,
                                maxHeight = KanaSpacing.strokePadMax,
                            )
                            .aspectRatio(1f)
                            .graphicsLayer { translationX = shakeAnim.value }
                            .clip(padShape)
                            .background(palette.elevatedL2)
                            .border(
                                width = if (isCorrectRevealed || verified) KanaSpacing.strokeDangerBanner else KanaSpacing.hairline,
                                color = if (isCorrectRevealed || verified) palette.matcha else palette.divider,
                                shape = padShape,
                            )
                            .onSizeChanged { canvasSidePx = minOf(it.width, it.height).toFloat() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val col = palette.divider.copy(alpha = KanaAlphas.softBadgeWell)
                            val w = KanaSpacing.strokeStandard.toPx()
                            drawLine(col, Offset(size.width * 0.5f, size.height * 0.08f), Offset(size.width * 0.5f, size.height * 0.92f), w, pathEffect = dashGuide)
                            drawLine(col, Offset(size.width * 0.08f, size.height * 0.5f), Offset(size.width * 0.92f, size.height * 0.5f), w, pathEffect = dashGuide)
                        }

                        Text(
                            text = question.heroGlyph,
                            color = palette.inkPrimary.copy(alpha = KanaAlphas.strokeGuideWater),
                            style = KanaStudyGlyphType.strokeGuide.copy(fontFamily = glyphFont),
                            textAlign = TextAlign.Center,
                        )

                        StrokePathAnimator(
                            strokes = guideStrokes,
                            strokeColor = palette.brandInk.copy(alpha = KanaAlphas.strokeGuideMuted),
                            guideColor = palette.brandInk.copy(alpha = KanaAlphas.lessonStageDim),
                            activeStrokeColor = palette.brandInk.copy(alpha = KanaAlphas.strokeGuideActive),
                            strokeWidth = KanaSpacing.strokeGuideWidth,
                            durationPerStrokeMs = KanaMotion.STROKE_GUIDE_DURATION_MS,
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
                            val inkStroke = Stroke(
                                width = KanaSpacing.strokeInkWidth.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            )
                            val drawStrokePath: (List<Offset>) -> Unit = { pts ->
                                if (pts.size == 1) {
                                    drawCircle(palette.brandInk, radius = KanaSpacing.strokeDotRadius.toPx(), center = pts[0])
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
                                    drawPath(path, color = palette.brandInk, style = inkStroke)
                                }
                            }
                            completedStrokes.forEach(drawStrokePath)
                            if (activeStroke.isNotEmpty()) drawStrokePath(activeStroke)
                        }

                        InkSparkBurst(
                            triggerKey = sparkTrigger,
                            color = palette.brandFill,
                            modifier = Modifier.align(Alignment.Center),
                            secondaryColor = palette.matcha,
                            radius = KanaSpacing.badgeHeroWell,
                        )
                    }

                    val caption = validationCue.ifBlank { question.strokeHookCue.ifBlank { "Trace along the stroke guide." } }
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(innerRadius)).background(if (validationCue.isNotBlank()) palette.brandSoft else palette.elevatedL2).padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.sm)) {
                        Text(caption, color = if (validationCue.isNotBlank()) palette.brandInk else palette.inkSecondary, style = KanaType.footnote, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        if (!isCorrectRevealed) {
            AdaptiveAccessibilityRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalSpacing = KanaSpacing.smPlus,
                verticalSpacing = KanaSpacing.sm,
                leadingWeight = 0f,
                trailingWeight = 1f,
                leadingContent = {
                    TactileBevelTextButton(
                        text = "Clear",
                        onClick = { completedStrokes.clear(); activeStroke.clear(); totalTravelPx = 0f; validationCue = ""; drawTick += 1; haptics.play(HapticCue.TICK, hapticsEnabled = hapticsEnabled) },
                        modifier = Modifier.defaultMinSize(minWidth = KanaSpacing.clearButtonMinWidth),
                        tone = KanaButtonTone.SURFACE_ELEVATED,
                        enabled = hasInk && !verified,
                    )
                },
                trailingContent = {
                    TactileBevelTextButton("Check stroke", { handleVerifyStroke() }, Modifier.fillMaxWidth(), KanaButtonTone.BRAND_YUZU, enabled = !verified)
                },
            )
        } else {
            TactileBevelTextButton("Continue", onContinueAfterReveal, Modifier.fillMaxWidth(), KanaButtonTone.GOOD_GREEN)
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
