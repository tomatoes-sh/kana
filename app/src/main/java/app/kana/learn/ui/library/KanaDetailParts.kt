package app.kana.learn.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import app.kana.learn.model.KanaChar
import app.kana.learn.ui.components.InsetGroupedSection
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaStudyGlyphType
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.tabular

@Composable
internal fun KanaMnemonicAndActionsSection(
    kana: KanaChar,
    mnemonicText: String,
    hasUnsavedChanges: Boolean,
    savedFlash: Boolean,
    enrolled: Boolean,
    onMnemonicChange: (String) -> Unit,
    onAddToReview: () -> Unit,
    onPracticeMixups: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val focusManager = LocalFocusManager.current
    val innerRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)
    InsetGroupedSection(header = "Your personal note", cornerRadius = KanaRadii.card) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(KanaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Memory cue", color = palette.inkSecondary, style = KanaType.footnote)
                when {
                    hasUnsavedChanges -> Text("Unsaved", color = palette.brandInk, style = KanaType.footnote)
                    savedFlash -> Text("Saved", color = palette.ankiReviewGreen, style = KanaType.footnote)
                }
            }
            OutlinedTextField(
                value = mnemonicText,
                onValueChange = onMnemonicChange,
                maxLines = 3,
                textStyle = KanaType.body.copy(color = palette.inkPrimary),
                placeholder = {
                    Text("Write your own memory hook for ${kana.glyph}...", color = palette.inkMuted, style = KanaType.subhead)
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() },
                ),
                shape = RoundedCornerShape(innerRadius),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = palette.canvasAlt,
                    unfocusedContainerColor = palette.canvasAlt,
                    focusedBorderColor = palette.brandFill,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = palette.inkPrimary,
                    unfocusedTextColor = palette.inkPrimary,
                    cursorColor = palette.brandInk,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
            ) {
                TactileBevelTextButton(
                    text = if (enrolled) "In review" else "Add to review",
                    onClick = onAddToReview,
                    tone = if (enrolled) KanaButtonTone.GOOD_GREEN else KanaButtonTone.SURFACE_ELEVATED,
                    cornerRadius = innerRadius,
                    enabled = !enrolled,
                    modifier = Modifier.fillMaxWidth(),
                )
                TactileBevelTextButton(
                    text = "Practice mix-ups",
                    onClick = onPracticeMixups,
                    tone = KanaButtonTone.BRAND_YUZU,
                    cornerRadius = innerRadius,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LookalikeTwinPickerRow(
    lookalikes: List<KanaChar>,
    selectedId: String?,
    glyphFont: FontFamily,
    onSelect: (String) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val innerRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
    ) {
        lookalikes.forEach { twin ->
            val selected = twin.id == selectedId
            val twinInt = remember { MutableInteractionSource() }
            val twinPressed by twinInt.collectIsPressedAsState()
            Row(
                modifier = Modifier
                    .defaultMinSize(minWidth = KanaSpacing.minTouchTarget, minHeight = KanaSpacing.minTouchTarget)
                    .iosPressScale(pressed = twinPressed)
                    .clip(RoundedCornerShape(innerRadius))
                    .background(if (selected) palette.ankiNewBlueSoft else palette.canvasAlt)
                    .clickable(interactionSource = twinInt, indication = null, role = Role.Tab) { onSelect(twin.id) }
                    .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
            ) {
                Text(
                    text = twin.glyph,
                    color = if (selected) palette.ankiNewBlue else palette.inkPrimary,
                    style = KanaStudyGlyphType.cell.copy(fontFamily = glyphFont),
                )
                Text(
                    text = twin.romaji,
                    color = if (selected) palette.ankiNewBlue else palette.inkSecondary,
                    style = KanaType.footnote,
                )
            }
        }
    }
}

@Composable
internal fun KanaAudioChip(label: String, isSlow: Boolean, onClick: () -> Unit) {
    val palette = KanaThemeTokens.palette
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        modifier = Modifier
            .defaultMinSize(minWidth = KanaSpacing.minTouchTarget, minHeight = KanaSpacing.minTouchTarget)
            .iosPressScale(pressed = pressed)
            .clip(CircleShape)
            .background(if (isSlow) palette.canvasAlt else palette.brandSoft)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = KanaSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
    ) {
        Icon(
            imageVector = KanaIcons.Speaker,
            contentDescription = if (isSlow) "Play slow audio $label" else "$label audio",
            tint = if (isSlow) palette.inkPrimary else palette.brandInk,
            modifier = Modifier.size(KanaSpacing.iconSm),
        )
        Text(
            text = label,
            color = if (isSlow) palette.inkPrimary else palette.brandInk,
            style = KanaType.footnote.tabular(),
        )
    }
}
