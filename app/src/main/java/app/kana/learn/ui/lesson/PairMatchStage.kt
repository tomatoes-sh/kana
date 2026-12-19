package app.kana.learn.ui.lesson

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.audio.BenchoFoleySynthesizer
import app.kana.learn.audio.FoleySound
import app.kana.learn.audio.HapticComposer
import app.kana.learn.audio.HapticCue
import app.kana.learn.model.LessonQuestion
import app.kana.learn.ui.components.KanaSprings
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.CardDealContainer
import app.kana.learn.ui.motion.InkSparkBurst
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.*
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class MatchColumnItem(val pairKey: Int, val label: String)

/**
 * Rapid 4x2 Tap-to-Match board (left: 4 JP glyphs/words; right: 4 shuffled readings/meanings).
 * Matches flash green + InkSparkBurst + HapticComposer light impact and smoothly recede;
 * mismatches fire a horizontal spring shake + warm bump foley and increment mistakes.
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
    val reduceMotion = LocalReduceMotion.current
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
                delay(200L)
                val updated = matchedKeys + key + rItem.pairKey
                matchedKeys = updated
                flashingKey = null
                selectedLeft = null
                selectedRight = null
                if (updated.size >= pairs.size && !completed) {
                    completed = true
                    delay(140L)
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
                    val px = with(density) { 10.dp.toPx() }
                    shakeOffset.snapTo(0f)
                    shakeOffset.animateTo(px, KanaSprings.interactive)
                    shakeOffset.animateTo(-px * 0.8f, KanaSprings.interactive)
                    shakeOffset.animateTo(px * 0.45f, KanaSprings.snappy)
                    shakeOffset.animateTo(0f, KanaSprings.snappy)
                } else {
                    delay(240L)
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
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        PromptHeaderTag(label = question.promptLabel, isReask = question.isReask)
                        if (question.subPrompt.isNotBlank()) {
                            Text(question.subPrompt, color = palette.inkSecondary, style = KanaType.footnote.copy(fontWeight = FontWeight.Normal))
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.elevatedL2)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = "${matchedKeys.size.coerceAtMost(pairs.size)}/${pairs.size}",
                            color = if (matchedKeys.size >= pairs.size) palette.matcha else palette.inkPrimary,
                            style = KanaType.footnote.copy(fontWeight = FontWeight.Bold).tabular(),
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(0.25f))

                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (rowIdx in pairs.indices) {
                        val leftItem = leftItems[rowIdx]
                        val rightItem = rightItems[rowIdx]
                        val leftMatched = leftItem.pairKey in matchedKeys
                        val rightMatched = rightItem.pairKey in matchedKeys
                        val leftWrong = mismatchPair?.first == rowIdx
                        val rightWrong = mismatchPair?.second == rowIdx
                        val busy = flashingKey != null || mismatchPair != null

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                secondaryColor = palette.vermilion,
                radius = 52.dp,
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
    val reduceMotion = LocalReduceMotion.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val tileAlpha by animateFloatAsState(if (isMatched) 0.16f else 1f, tween(220), label = "pairAlpha")
    val tileScale by animateFloatAsState(
        targetValue = if (isMatched && !reduceMotion) 0.94f else if (isFlashingMatch && !reduceMotion) 1.03f else 1f,
        animationSpec = KanaSprings.snappy,
        label = "pairScale",
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            isFlashingMatch -> palette.ankiReviewGreenSoft
            isMismatch -> palette.ankiLearnRedSoft
            isSelected -> palette.vermilionSoft
            isMatched -> palette.elevatedL2
            else -> palette.studyPlate
        },
        animationSpec = tween(140),
        label = "pairBg",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isFlashingMatch -> palette.ankiReviewGreen
            isMismatch -> palette.ankiLearnRed
            isSelected -> palette.vermilion
            else -> palette.studyPlateBorder
        },
        animationSpec = tween(140),
        label = "pairBorder",
    )
    val inkColor = when {
        isFlashingMatch -> palette.ankiReviewGreen
        isMismatch -> palette.ankiLearnRed
        isSelected -> palette.vermilion
        isMatched -> palette.inkMuted
        else -> palette.inkPrimary
    }
    val shape = RoundedCornerShape(16.dp)
    val fontSize = when {
        isJapanese && label.length <= 2 -> 28.sp
        isJapanese && label.length <= 5 -> 20.sp
        isJapanese -> 16.sp
        label.length <= 12 -> 16.sp
        else -> 14.sp
    }

    Box(
        modifier = modifier
            .heightIn(min = 64.dp)
            .graphicsLayer { translationX = shakePx; alpha = tileAlpha; scaleX = tileScale; scaleY = tileScale }
            .iosPressScale(pressed = pressed && enabled, reduceMotion = reduceMotion)
            .clip(shape)
            .background(bgColor)
            .border(if (isSelected || isFlashingMatch || isMismatch) 1.5.dp else 0.5.dp, borderColor, shape)
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (isFlashingMatch || isMatched) {
            Icon(
                imageVector = KanaIcons.Check,
                contentDescription = "Matched pair",
                tint = if (isFlashingMatch) palette.ankiReviewGreen else palette.inkMuted,
                modifier = Modifier.align(Alignment.TopEnd).size(14.dp),
            )
        }
        Text(
            text = label,
            color = inkColor,
            fontFamily = if (isJapanese) glyphFont else ZenKakuFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            lineHeight = (fontSize.value * 1.2f).sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
