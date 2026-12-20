package app.kana.learn.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import app.kana.learn.audio.BenchoFoleySynthesizer
import app.kana.learn.audio.FoleySound
import app.kana.learn.audio.HapticComposer
import app.kana.learn.audio.HapticCue
import app.kana.learn.model.AnswerPhase
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.components.TactileOptionKeycap
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.tabular
import app.kana.learn.ui.theme.tactileColors

private val VOWEL_KEYS = listOf("a", "i", "u", "e", "o")
private val CONSONANT_KEYS = listOf("k", "s", "t", "n", "h", "m", "y", "r", "w")
private val VOICED_KEYS = listOf("g", "z", "d", "b", "p", "f", "j", "c")

/**
 * Built-in thumb-zone tactile Romaji keypad built on R3.1 bevel keycaps so the OS keyboard
 * never interrupts 2-letter kana recall prompts.
 */
@Composable
internal fun ThumbRomajiPad(
    typedInput: String,
    phase: AnswerPhase,
    soundFxEnabled: Boolean,
    hapticsEnabled: Boolean,
    onTypedInputChange: (String) -> Unit,
    onSubmitTyped: () -> Unit,
    onContinueAfterReveal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val context = LocalContext.current
    val haptics = remember(context) { HapticComposer.getInstance(context) }
    val foley = remember { BenchoFoleySynthesizer.getInstance() }
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    val isAsking = phase == AnswerPhase.ASKING
    val isCorrect = phase == AnswerPhase.REVEALED_CORRECT

    fun appendChar(ch: String) {
        if (!isAsking || typedInput.length >= 12) return
        haptics.play(HapticCue.TICK, hapticsEnabled = hapticsEnabled)
        foley.play(FoleySound.TICK, enabled = soundFxEnabled)
        onTypedInputChange(typedInput + ch)
    }

    fun backspace() {
        if (!isAsking || typedInput.isEmpty()) return
        haptics.play(HapticCue.TICK, hapticsEnabled = hapticsEnabled)
        foley.play(FoleySound.TICK, enabled = soundFxEnabled)
        onTypedInputChange(typedInput.dropLast(1))
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
    ) {
        val pillShape = RoundedCornerShape(KanaRadii.keycap)
        val pillBg = if (isCorrect) palette.ankiReviewGreenSoft else palette.studyPlate
        val pillBorder = when {
            isCorrect -> palette.ankiReviewGreen
            typedInput.isNotEmpty() -> palette.brandInk
            else -> palette.studyPlateBorder
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = KanaSpacing.buttonTallHeight)
                .clip(pillShape)
                .background(pillBg)
                .border(KanaSpacing.strokeStandard, pillBorder, pillShape)
                .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.sm),
            contentAlignment = Alignment.Center,
        ) {
            if (isCorrect) {
                Icon(
                    imageVector = KanaIcons.Check,
                    contentDescription = "Correct reading",
                    tint = palette.ankiReviewGreen,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(KanaSpacing.inlineIconSize),
                )
            }
            Text(
                text = typedInput.ifEmpty { "Tap romaji keys" },
                color = when {
                    isCorrect -> palette.ankiReviewGreen
                    typedInput.isEmpty() -> palette.inkMuted
                    else -> palette.inkPrimary
                },
                style = if (typedInput.isEmpty()) {
                    KanaType.subhead
                } else {
                    KanaType.title2.copy(
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Black,
                    ).tabular()
                },
                textAlign = TextAlign.Center,
                maxLines = if (isAx) Int.MAX_VALUE else 1,
            )
            if (typedInput.isNotEmpty() && isAsking) {
                val clearInteraction = remember { MutableInteractionSource() }
                val clearPressed by clearInteraction.collectIsPressedAsState()
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(KanaSpacing.minTouchTarget)
                        .iosPressScale(pressed = clearPressed)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = clearInteraction,
                            indication = null,
                            role = Role.Button,
                        ) {
                            haptics.play(HapticCue.TICK, hapticsEnabled = hapticsEnabled)
                            onTypedInputChange("")
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = KanaIcons.Close,
                        contentDescription = "Clear romaji",
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(KanaSpacing.iconSm),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
        ) {
            VOWEL_KEYS.forEach { key ->
                RomajiKeycap(
                    label = key,
                    isVowel = true,
                    enabled = isAsking,
                    onClick = { appendChar(key) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
        ) {
            CONSONANT_KEYS.forEach { key ->
                RomajiKeycap(
                    label = key,
                    isVowel = false,
                    enabled = isAsking,
                    onClick = { appendChar(key) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
        ) {
            VOICED_KEYS.forEach { key ->
                RomajiKeycap(
                    label = key,
                    isVowel = false,
                    enabled = isAsking,
                    onClick = { appendChar(key) },
                    modifier = Modifier.weight(1f),
                )
            }
            val canDel = isAsking && typedInput.isNotEmpty()
            TactileOptionKeycap(
                onClick = { backspace() },
                colors = palette.tactileColors(if (canDel) KanaButtonTone.SURFACE_ELEVATED else KanaButtonTone.SURFACE_NEUTRAL),
                enabled = canDel,
                cornerRadius = KanaRadii.control,
                lipDepth = KanaSpacing.bevelLipKeycap,
                minHeight = KanaSpacing.minTouchTarget,
                contentPadding = PaddingValues(horizontal = KanaSpacing.xs, vertical = KanaSpacing.xs),
                modifier = Modifier.weight(1.35f),
            ) { fg ->
                Icon(
                    imageVector = KanaIcons.Back,
                    contentDescription = "Backspace",
                    tint = fg,
                    modifier = Modifier.size(KanaSpacing.closeGlyphSize),
                )
            }
        }

        val canSubmit = isAsking && typedInput.isNotBlank()
        TactileBevelTextButton(
            text = if (isCorrect) "Continue" else "Check",
            onClick = { if (isCorrect) onContinueAfterReveal() else onSubmitTyped() },
            tone = if (isCorrect) KanaButtonTone.GOOD_GREEN else KanaButtonTone.BRAND_YUZU,
            enabled = isCorrect || canSubmit,
            cornerRadius = KanaRadii.control,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun RomajiKeycap(
    label: String,
    isVowel: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val tone = if (isVowel) KanaButtonTone.SURFACE_ELEVATED else KanaButtonTone.SURFACE_NEUTRAL

    TactileOptionKeycap(
        onClick = onClick,
        colors = palette.tactileColors(tone),
        enabled = enabled,
        cornerRadius = KanaRadii.control,
        lipDepth = KanaSpacing.bevelLipKeycap,
        minHeight = KanaSpacing.minTouchTarget,
        contentPadding = PaddingValues(horizontal = KanaSpacing.xxs, vertical = KanaSpacing.xs),
        modifier = modifier,
    ) { fg ->
        Text(
            text = label,
            color = fg,
            style = if (isVowel) {
                KanaType.title2.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold)
            } else {
                KanaType.headline.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold)
            },
            maxLines = 1,
        )
    }
}
