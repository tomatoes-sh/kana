package app.kana.learn.ui.lesson

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import app.kana.learn.audio.BenchoFoleySynthesizer
import app.kana.learn.audio.FoleySound
import app.kana.learn.audio.HapticComposer
import app.kana.learn.audio.HapticCue
import app.kana.learn.model.LessonQuestion
import app.kana.learn.ui.components.KanaSprings
import app.kana.learn.ui.components.TactileOptionKeycap
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.motion.CardDealContainer
import app.kana.learn.ui.motion.InkSparkBurst
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaMotion
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaStudyGlyphType
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.studyGlyphFontFamily
import app.kana.learn.ui.theme.tabular
import app.kana.learn.ui.theme.tactileColors
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class MatchColumnItem(val pairKey: Int, val label: String)

/**
 * Rapid 4x2 Tap-to-Match board built on R3.1 TactileOptionKeycap tiles.
 * Matches flash GOOD_GREEN + InkSparkBurst; mismatches shake horizontally + warm bump foley.
 */
@Composable
internal fun PairMatchStage(
    question: LessonQuestion,
    soundFxEnabled: Boolean,
    hapticsEnabled: Boolean,
    onCompletePairMatch: (mistakes: Int) -> Unit,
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

    val pairs = remember(question.id, question.matchPairs) { question.matchPairs.take(4) }
    val leftItems = remember(question.id, pairs) { pairs.mapIndexed { idx, (jp, _) -> MatchColumnItem(idx, jp) } }
    val rightItems = remember(question.id, pairs) {
        val base = pairs.mapIndexed { idx, (_, en) -> MatchColumnItem(idx, en) }
        if (base.size <= 1) base else {
            var shuffled = base.shuffled(Random(question.id.hashCode()))
            if (shuffled.indices.all { shuffled[it].pairKey == it }) shuffled = shuffled.drop(1) + shuffled.first()
            shuffled
        }
    }

    var selectedLeft by remember(question.id) { mutableStateOf<Int?>(null) }
    var selectedRight by remember(question.id) { mutableStateOf<Int?>(null) }
    var matchedKeys by remember(question.id) { mutableStateOf(emptySet<Int>()) }
    var flashingKey by remember(question.id) { mutableStateOf<Int?>(null) }
    var mismatchPair by remember(question.id) { mutableStateOf<Pair<Int, Int>?>(null) }
    var mistakes by remember(question.id) { mutableIntStateOf(0) }
    var sparkTrigger by remember(question.id) { mutableIntStateOf(0) }
    var completed by remember(question.id) { mutableStateOf(false) }
    val shakeOffset = remember(question.id) { Animatable(0f) }

    fun evaluatePair(leftIdx: Int, rightIdx: Int) {
        val lItem = leftItems.getOrNull(leftIdx) ?: return
        val rItem = rightItems.getOrNull(rightIdx) ?: return
        val isMatch = lItem.pairKey == rItem.pairKey || pairs[lItem.pairKey].second == rItem.label
        if (isMatch) {
            val key = lItem.pairKey
            flashingKey = key
            sparkTrigger += 1
            haptics.play(HapticCue.SELECT, hapticsEnabled = hapticsEnabled)
            foley.play(FoleySound.GLINT, enabled = soundFxEnabled)
            scope.launch {
                delay(KanaMotion.PAIR_MATCH_FLASH_MS)
                val updated = matchedKeys + key + rItem.pairKey
                matchedKeys = updated
                flashingKey = null
                selectedLeft = null
                selectedRight = null
                if (updated.size >= pairs.size && !completed) {
                    completed = true
                    delay(KanaMotion.PAIR_COMPLETE_SETTLE_MS)
                    onCompletePairMatch(mistakes)
                }
            }
        } else {
            mistakes += 1
            mismatchPair = leftIdx to rightIdx
            haptics.play(HapticCue.WRONG, hapticsEnabled = hapticsEnabled)
            foley.play(FoleySound.BUMP, enabled = soundFxEnabled)
            scope.launch {
                if (!reduceMotion) {
                    val px = with(density) { KanaSpacing.smPlus.toPx() }
                    shakeOffset.snapTo(0f)
                    shakeOffset.animateTo(px, KanaSprings.interactive)
                    shakeOffset.animateTo(-px * 0.8f, KanaSprings.interactive)
                    shakeOffset.animateTo(px * 0.45f, KanaSprings.snappy)
                    shakeOffset.animateTo(0f, KanaSprings.snappy)
                } else {
                    delay(KanaMotion.PAIR_MISMATCH_HOLD_MS)
                }
                mismatchPair = null
                selectedLeft = null
                selectedRight = null
            }
        }
    }

    LaunchedEffect(question.id, pairs.size) {
        if (pairs.isEmpty() && !completed) {
            completed = true
            onCompletePairMatch(0)
        }
    }

    CardDealContainer(cardKey = question.id, modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(KanaSpacing.md)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
                        PromptHeaderTag(label = question.promptLabel, isReask = question.isReask)
                        if (question.subPrompt.isNotBlank()) {
                            Text(
                                text = question.subPrompt,
                                color = palette.inkSecondary,
                                style = KanaType.footnote.copy(fontWeight = FontWeight.Normal),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.elevatedL2)
                            .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.xs),
                    ) {
                        Text(
                            text = "${matchedKeys.size.coerceAtMost(pairs.size)}/${pairs.size}",
                            color = if (matchedKeys.size >= pairs.size) palette.matcha else palette.inkPrimary,
                            style = KanaType.footnote.copy(fontWeight = FontWeight.Bold).tabular(),
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(0.25f))

                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus)) {
                    for (rowIdx in pairs.indices) {
                        val leftItem = leftItems[rowIdx]
                        val rightItem = rightItems[rowIdx]
                        val leftMatched = leftItem.pairKey in matchedKeys
                        val rightMatched = rightItem.pairKey in matchedKeys
                        val leftWrong = mismatchPair?.first == rowIdx
                        val rightWrong = mismatchPair?.second == rowIdx
                        val busy = flashingKey != null || mismatchPair != null

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus)) {
                            PairMatchTile(
                                label = leftItem.label,
                                isJapanese = true,
                                glyphFont = glyphFont,
                                isSelected = selectedLeft == rowIdx,
                                isFlashingMatch = flashingKey == leftItem.pairKey,
                                isMatched = leftMatched,
                                isMismatch = leftWrong,
                                shakePx = if (leftWrong) shakeOffset.value else 0f,
                                enabled = !leftMatched && !busy,
                                onClick = {
                                    haptics.play(HapticCue.TICK, hapticsEnabled = hapticsEnabled)
                                    foley.play(FoleySound.TICK, enabled = soundFxEnabled)
                                    selectedLeft = if (selectedLeft == rowIdx) null else rowIdx
                                    val r = selectedRight
                                    if (selectedLeft != null && r != null) evaluatePair(rowIdx, r)
                                },
                                modifier = Modifier.weight(1f),
                            )
                            PairMatchTile(
                                label = rightItem.label,
                                isJapanese = false,
                                glyphFont = glyphFont,
                                isSelected = selectedRight == rowIdx,
                                isFlashingMatch = flashingKey == rightItem.pairKey,
                                isMatched = rightMatched,
                                isMismatch = rightWrong,
                                shakePx = if (rightWrong) shakeOffset.value else 0f,
                                enabled = !rightMatched && !busy,
                                onClick = {
                                    haptics.play(HapticCue.TICK, hapticsEnabled = hapticsEnabled)
                                    foley.play(FoleySound.TICK, enabled = soundFxEnabled)
                                    selectedRight = if (selectedRight == rowIdx) null else rowIdx
                                    val l = selectedLeft
                                    if (l != null && selectedRight != null) evaluatePair(l, rowIdx)
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(0.5f))
            }

            InkSparkBurst(
                triggerKey = sparkTrigger,
                color = palette.matcha,
                secondaryColor = palette.brandFill,
                radius = KanaSpacing.hankoDefaultSize,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

@Composable
private fun PairMatchTile(
    label: String,
    isJapanese: Boolean,
    glyphFont: FontFamily,
    isSelected: Boolean,
    isFlashingMatch: Boolean,
    isMatched: Boolean,
    isMismatch: Boolean,
    shakePx: Float,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold

    val tileAlpha by animateFloatAsState(
        targetValue = if (isMatched) KanaAlphas.lessonStageDim else 1f,
        animationSpec = tween(durationMillis = KanaMotion.PAIR_FADE_MS, easing = KanaMotion.standardDecelEasing),
        label = "pairAlpha",
    )
    val tileScale by animateFloatAsState(
        targetValue = when {
            isMatched && !reduceMotion -> KanaAlphas.pairScaleDone
            isFlashingMatch && !reduceMotion -> KanaAlphas.pairScaleMatch
            else -> 1f
        },
        animationSpec = KanaSprings.snappy,
        label = "pairScale",
    )

    val tone = when {
        isFlashingMatch -> KanaButtonTone.GOOD_GREEN
        isMismatch -> KanaButtonTone.AGAIN_CORAL
        isSelected -> KanaButtonTone.BRAND_YUZU
        isMatched -> KanaButtonTone.SURFACE_ELEVATED
        else -> KanaButtonTone.SURFACE_NEUTRAL
    }
    val textStyle = when {
        isJapanese && label.length <= 2 -> KanaStudyGlyphType.pair.copy(fontFamily = glyphFont)
        isJapanese && label.length <= 5 -> KanaStudyGlyphType.cell.copy(fontFamily = glyphFont)
        isJapanese -> KanaType.headline.copy(fontFamily = glyphFont)
        label.length <= 12 -> KanaType.headline.copy(fontFamily = ZenKakuFamily)
        else -> KanaType.footnote.copy(fontFamily = ZenKakuFamily, fontWeight = FontWeight.Bold)
    }

    TactileOptionKeycap(
        onClick = onClick,
        colors = palette.tactileColors(tone),
        enabled = enabled,
        cornerRadius = KanaRadii.keycap,
        lipDepth = KanaSpacing.bevelLipKeycap,
        minHeight = KanaSpacing.textKeycapMinHeight,
        contentPadding = PaddingValues(horizontal = KanaSpacing.md, vertical = KanaSpacing.smPlus),
        modifier = modifier.graphicsLayer {
            translationX = shakePx
            alpha = tileAlpha
            scaleX = tileScale
            scaleY = tileScale
        },
    ) { fg ->
        if (isFlashingMatch || isMatched) {
            Icon(
                imageVector = KanaIcons.Check,
                contentDescription = "Matched pair",
                tint = fg,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(KanaSpacing.iconSm),
            )
        }
        Text(
            text = label,
            color = fg,
            style = textStyle,
            maxLines = if (isAx) Int.MAX_VALUE else 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
