package app.kana.learn.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.tabular

private val VOWEL_KEYS = listOf("a", "i", "u", "e", "o")
private val CONSONANT_KEYS = listOf("k", "s", "t", "n", "h", "m", "y", "r", "w")
private val VOICED_KEYS = listOf("g", "z", "d", "b", "p", "f", "j", "c")

/**
 * Built-in thumb-zone tactile Romaji keypad for ExerciseKind.GLYPH_TO_ROMAJI_TYPED
 * and untyped WORD_READING prompts so the OS keyboard never slams up and down for 2-letter kana.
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
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // High-contrast typed Romaji pill directly above keypad
        val pillShape = RoundedCornerShape(16.dp)
        val pillBg = if (isCorrect) palette.ankiReviewGreenSoft else palette.studyPlate
        val pillBorder = when {
            isCorrect -> palette.ankiReviewGreen
            typedInput.isNotEmpty() -> palette.vermilion.copy(alpha = 0.55f)
            else -> palette.studyPlateBorder
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(pillShape)
                .background(pillBg)
                .border(1.dp, pillBorder, pillShape)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (isCorrect) {
                Icon(
                    imageVector = KanaIcons.Check,
                    contentDescription = "Correct reading",
                    tint = palette.ankiReviewGreen,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(20.dp),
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
                        letterSpacing = 1.5.sp,
                    ).tabular()
                },
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
            if (typedInput.isNotEmpty() && isAsking) {
                val clearInteraction = remember { MutableInteractionSource() }
                val clearPressed by clearInteraction.collectIsPressedAsState()
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(40.dp)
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
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        // Row 1: Vowels (a i u e o)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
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

        // Row 2: Unvoiced consonants (k s t n h m y r w)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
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

        // Row 3: Voiced consonants (g z d b p f j c) + Backspace
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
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
            val delInteraction = remember { MutableInteractionSource() }
            val delPressed by delInteraction.collectIsPressedAsState()
            val canDel = isAsking && typedInput.isNotEmpty()
            val delShape = RoundedCornerShape(12.dp)
            Box(
                modifier = Modifier
                    .weight(1.35f)
                    .height(48.dp)
                    .iosPressScale(pressed = delPressed && canDel)
                    .clip(delShape)
                    .background(if (canDel) palette.vermilionSoft else palette.elevatedL2)
                    .clickable(
                        enabled = canDel,
                        interactionSource = delInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = { backspace() },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = KanaIcons.Back,
                    contentDescription = "Backspace",
                    tint = if (canDel) palette.vermilion else palette.inkMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Full-width Check / Continue pill CTA
        val ctaInteraction = remember { MutableInteractionSource() }
        val ctaPressed by ctaInteraction.collectIsPressedAsState()
        val canSubmit = isAsking && typedInput.isNotBlank()
        val ctaEnabled = isCorrect || canSubmit
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .iosPressScale(pressed = ctaPressed && ctaEnabled)
                .clip(CircleShape)
                .background(
                    when {
                        isCorrect -> palette.matcha
                        canSubmit -> palette.vermilion
                        else -> palette.vermilion.copy(alpha = 0.42f)
                    },
                )
                .clickable(
                    enabled = ctaEnabled,
                    interactionSource = ctaInteraction,
                    indication = null,
                    role = Role.Button,
                ) {
                    if (isCorrect) onContinueAfterReveal() else onSubmitTyped()
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (isCorrect) "Continue" else "Check",
                color = Color.White,
                style = KanaType.headline,
            )
        }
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
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .height(48.dp)
            .iosPressScale(pressed = pressed && enabled)
            .clip(shape)
            .background(if (isVowel) palette.elevatedL2 else palette.studyPlate)
            .border(0.5.dp, palette.studyPlateBorder, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (enabled) palette.inkPrimary else palette.inkMuted,
            fontFamily = ZenMaruFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (isVowel) 20.sp else 18.sp,
            maxLines = 1,
        )
    }
}
