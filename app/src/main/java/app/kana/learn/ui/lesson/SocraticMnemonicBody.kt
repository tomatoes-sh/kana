package app.kana.learn.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import app.kana.learn.model.LessonQuestion
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType

@Composable
internal fun LookalikeTagPill(text: String, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = KanaSpacing.smPlus, vertical = KanaSpacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = fg,
            style = KanaType.caption1.copy(fontWeight = FontWeight.Bold),
            maxLines = if (isAx) Int.MAX_VALUE else 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun MnemonicPromptBody(
    session: LessonSessionState,
    question: LessonQuestion,
    innerRadius: Dp,
    onMnemonicDraftChange: (String) -> Unit,
    onSaveMnemonic: (String, String) -> Unit,
    onSkipMnemonic: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val charId = session.mnemonicCharId ?: question.targetCharId ?: ""
    val glyph = question.explainJp.ifBlank { question.heroGlyph }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(KanaSpacing.md)) {
        Text("Add your own visual hook", color = palette.ankiLearnRed, style = KanaType.headline, modifier = Modifier.semantics { heading() })
        Text(
            text = "You missed $glyph three times today. Write your own note for $glyph (${question.explainReading}).",
            color = palette.inkSecondary,
            style = KanaType.subhead,
        )
        OutlinedTextField(
            value = session.mnemonicDraft,
            onValueChange = onMnemonicDraftChange,
            maxLines = 3,
            textStyle = KanaType.body.copy(color = palette.inkPrimary),
            placeholder = { Text("What visual detail makes $glyph stick?", color = palette.inkMuted, style = KanaType.subhead) },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (session.mnemonicDraft.isNotBlank() && charId.isNotBlank()) {
                        onSaveMnemonic(charId, session.mnemonicDraft.trim())
                    }
                },
            ),
            shape = RoundedCornerShape(innerRadius),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = palette.elevatedL2,
                unfocusedContainerColor = palette.elevatedL2,
                focusedBorderColor = palette.brandFill,
                unfocusedBorderColor = Color.Transparent,
                focusedTextColor = palette.inkPrimary,
                unfocusedTextColor = palette.inkPrimary,
                cursorColor = palette.brandInk,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        AdaptiveAccessibilityRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalSpacing = KanaSpacing.smPlus,
            verticalSpacing = KanaSpacing.sm,
            leadingWeight = 1f,
            trailingWeight = 1.3f,
            leadingContent = {
                TactileBevelTextButton(
                    text = "Skip for now",
                    onClick = onSkipMnemonic,
                    tone = KanaButtonTone.SURFACE_ELEVATED,
                    cornerRadius = innerRadius,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            trailingContent = {
                TactileBevelTextButton(
                    text = "Save note",
                    onClick = { onSaveMnemonic(charId, session.mnemonicDraft.trim()) },
                    tone = KanaButtonTone.BRAND_YUZU,
                    cornerRadius = innerRadius,
                    enabled = session.mnemonicDraft.isNotBlank() && charId.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
        )
    }
}

internal fun cleanSocraticPunctuation(raw: String): String = raw.trim().trimEnd('.', '!', '?', '。', '！', '？')
