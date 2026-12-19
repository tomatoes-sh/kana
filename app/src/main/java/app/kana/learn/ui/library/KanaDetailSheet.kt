package app.kana.learn.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.KanaChar
import app.kana.learn.model.MasteryRecord
import app.kana.learn.ui.components.IosSheetGrabber
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.LookalikeStrokeCanvas
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.studyGlyphFontFamily
import app.kana.learn.ui.theme.tabular

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun KanaDetailSheet(
    kana: KanaChar,
    record: MasteryRecord?,
    lookalikes: List<KanaChar>,
    slowAudioDefault: Boolean,
    onDismiss: () -> Unit,
    onPlayAudio: (audioKey: String, slow: Boolean) -> Unit,
    onSaveMnemonic: (charId: String, note: String) -> Unit,
    onDrillLookalikes: (charId: String) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val savedBaseline = record?.mnemonic.orEmpty()
    var mnemonicText by remember(kana.id, savedBaseline) { mutableStateOf(savedBaseline) }
    var savedFlash by remember(kana.id) { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var comparedTwinId by remember(kana.id, lookalikes) { mutableStateOf(lookalikes.firstOrNull()?.id) }

    val hasUnsavedChanges = mnemonicText.trim() != savedBaseline.trim()
    val latestHasUnsaved by rememberUpdatedState(hasUnsavedChanges)

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = false,
        confirmValueChange = { target ->
            if (target == SheetValue.Hidden && latestHasUnsaved) {
                showDiscardDialog = true
                false
            } else {
                true
            }
        },
    )

    fun attemptDismiss() {
        if (hasUnsavedChanges) {
            showDiscardDialog = true
        } else {
            onDismiss()
        }
    }

    val level = (record?.level ?: 0).coerceIn(0, 5)
    val tokenDrawable = KanaAssets.MASTERY_TOKENS[level]
    val totalShown = record?.totalShown ?: 0
    val totalCorrect = record?.totalCorrect ?: 0
    val totalWrong = record?.totalWrong ?: 0
    val medianLabel = record?.medianMs?.let { ms ->
        if (ms < 1000L) "${ms}ms" else String.format("%.1fs", ms / 1000.0)
    } ?: "New"
    val comparedTwin = lookalikes.firstOrNull { it.id == comparedTwinId } ?: lookalikes.firstOrNull()

    ModalBottomSheet(
        onDismissRequest = { attemptDismiss() },
        sheetState = sheetState,
        dragHandle = null,
        containerColor = palette.canvas,
        contentColor = palette.inkPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            IosSheetGrabber()

            // Top bar with Cancel / Save affordance matching HIG Rule 14
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = { attemptDismiss() })
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = if (hasUnsavedChanges) "Cancel" else "Close",
                        color = palette.inkSecondary,
                        style = KanaType.body,
                    )
                }

                Text(
                    text = "Kana detail",
                    color = palette.inkPrimary,
                    style = KanaType.headline,
                )

                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CircleShape)
                        .clickable(
                            enabled = hasUnsavedChanges,
                            role = Role.Button,
                            onClick = {
                                onSaveMnemonic(kana.id, mnemonicText.trim())
                                savedFlash = true
                            },
                        )
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Text(
                        text = "Save",
                        color = if (hasUnsavedChanges) palette.vermilion else palette.inkMuted.copy(alpha = 0.45f),
                        style = KanaType.headline,
                    )
                }
            }

            StudyPlate(elevated = false, cornerRadius = 22.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = kana.glyph,
                        color = palette.inkPrimary,
                        fontFamily = glyphFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 96.sp,
                        lineHeight = 104.sp,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            KanaAssetImage(
                                drawableName = tokenDrawable,
                                contentDescription = "Mastery level $level",
                                modifier = Modifier.size(28.dp),
                                contentScale = ContentScale.Fit,
                                cornerRadius = 8.dp,
                            )
                            Text(
                                text = "L$level · ${kana.romaji}",
                                color = palette.inkPrimary,
                                style = KanaType.title2.tabular(),
                            )
                        }
                        Text(
                            text = if (totalShown == 0) {
                                "Not seen yet"
                            } else {
                                "$totalCorrect/$totalShown right · $medianLabel median · $totalWrong misses"
                            },
                            color = palette.inkSecondary,
                            style = KanaType.footnote.copy(fontWeight = FontWeight.Normal).tabular(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AudioChip(label = "Play", isSlow = false) { onPlayAudio(kana.id, false) }
                            AudioChip(label = "0.75x", isSlow = true) { onPlayAudio(kana.id, true) }
                        }
                    }
                }
            }

            // Live LookalikeStrokeCanvas comparing this kana against its top lookalike
            if (comparedTwin != null) {
                StudyPlate(elevated = false, cornerRadius = 20.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Stroke contrast",
                                color = palette.inkPrimary,
                                style = KanaType.headline,
                            )
                            Text(
                                text = "${kana.glyph} vs ${comparedTwin.glyph}",
                                color = palette.inkSecondary,
                                style = KanaType.footnote,
                            )
                        }

                        LookalikeStrokeCanvas(
                            leftGlyph = kana.glyph,
                            rightGlyph = comparedTwin.glyph,
                            accentLeft = palette.vermilion,
                            accentRight = palette.ankiNewBlue,
                            highlightCue = kana.socratic.visualCue,
                            height = 148.dp,
                        )

                        if (lookalikes.size > 1) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                lookalikes.forEach { twin ->
                                    val selected = twin.id == comparedTwin.id
                                    Row(
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) palette.ankiNewBlueSoft else palette.canvasAlt)
                                            .clickable(role = Role.Tab) { comparedTwinId = twin.id }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = twin.glyph,
                                            color = if (selected) palette.ankiNewBlue else palette.inkPrimary,
                                            fontFamily = glyphFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 22.sp,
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
                    }
                }
            } else {
                StudyPlate(elevated = false, cornerRadius = 20.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "What to look for",
                            color = palette.ankiNewBlue,
                            style = KanaType.footnote,
                        )
                        Text(
                            text = kana.socratic.visualCue,
                            color = palette.inkPrimary,
                            style = KanaType.subhead,
                        )
                    }
                }
            }

            StudyPlate(elevated = false, cornerRadius = 20.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Your personal note",
                            color = palette.inkPrimary,
                            style = KanaType.headline,
                        )
                        when {
                            hasUnsavedChanges -> Text(
                                text = "Unsaved",
                                color = palette.amber,
                                style = KanaType.footnote,
                            )
                            savedFlash -> Text(
                                text = "Saved",
                                color = palette.ankiReviewGreen,
                                style = KanaType.footnote,
                            )
                        }
                    }
                    OutlinedTextField(
                        value = mnemonicText,
                        onValueChange = {
                            mnemonicText = it
                            savedFlash = false
                        },
                        maxLines = 3,
                        textStyle = KanaType.body.copy(color = palette.inkPrimary),
                        placeholder = {
                            Text(
                                text = "Write your own memory hook for ${kana.glyph}...",
                                color = palette.inkMuted,
                                style = KanaType.subhead,
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = palette.canvasAlt,
                            unfocusedContainerColor = palette.canvasAlt,
                            focusedBorderColor = palette.vermilion,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = palette.inkPrimary,
                            unfocusedTextColor = palette.inkPrimary,
                            cursorColor = palette.vermilion,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val saveTextColor = if (hasUnsavedChanges) {
                            palette.inkPrimary
                        } else {
                            palette.inkMuted.copy(alpha = 0.55f)
                        }
                        SpringKeycap(
                            onClick = {
                                onSaveMnemonic(kana.id, mnemonicText.trim())
                                savedFlash = true
                            },
                            enabled = hasUnsavedChanges,
                            containerColor = palette.canvasAlt,
                            contentColor = saveTextColor,
                            borderColor = Color.Transparent,
                            cornerRadius = 16.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                        ) {
                            Text(
                                text = "Save note",
                                color = saveTextColor,
                                style = KanaType.subhead.copy(
                                    fontFamily = ZenMaruFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                        SpringKeycap(
                            onClick = {
                                if (hasUnsavedChanges) {
                                    onSaveMnemonic(kana.id, mnemonicText.trim())
                                }
                                onDismiss()
                                onDrillLookalikes(kana.id)
                            },
                            containerColor = palette.vermilion,
                            contentColor = Color.White,
                            borderColor = Color.Transparent,
                            cornerRadius = 16.dp,
                            modifier = Modifier
                                .weight(1.3f)
                                .height(52.dp),
                        ) {
                            Text(
                                text = "Drill lookalikes",
                                color = Color.White,
                                style = KanaType.subhead.copy(
                                    fontFamily = ZenMaruFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = palette.studyPlateElevated,
            titleContentColor = palette.inkPrimary,
            textContentColor = palette.inkSecondary,
            title = {
                Text(
                    text = "Discard unsaved mnemonic?",
                    style = KanaType.headline,
                )
            },
            text = {
                Text(
                    text = "Your memory note for ${kana.glyph} has unsaved edits.",
                    style = KanaType.subhead,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onDismiss()
                    },
                ) {
                    Text(
                        text = "Discard",
                        color = palette.ankiLearnRed,
                        style = KanaType.headline,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDiscardDialog = false },
                ) {
                    Text(
                        text = "Keep editing",
                        color = palette.ankiNewBlue,
                        style = KanaType.headline,
                    )
                }
            },
        )
    }
}

@Composable
private fun AudioChip(
    label: String,
    isSlow: Boolean,
    onClick: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    Row(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CircleShape)
            .background(if (isSlow) palette.canvasAlt else palette.vermilionSoft)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = KanaIcons.Speaker,
            contentDescription = "Play $label audio",
            tint = if (isSlow) palette.inkPrimary else palette.vermilion,
            modifier = Modifier.size(17.dp),
        )
        Text(
            text = label,
            color = if (isSlow) palette.inkPrimary else palette.vermilion,
            style = KanaType.footnote.tabular(),
        )
    }
}
