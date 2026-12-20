package app.kana.learn.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.kana.learn.model.KanaChar
import app.kana.learn.model.MasteryRecord
import app.kana.learn.ui.art.LookalikeHookArtForGlyph
import app.kana.learn.ui.art.lookalikeClusterForGlyph
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.InsetGroupedSection
import app.kana.learn.ui.components.IosSheetGrabber
import app.kana.learn.ui.components.LookalikeStrokeCanvas
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.icons.CandyEmblem
import app.kana.learn.ui.icons.CandyEmblemKind
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaStudyGlyphType
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.studyGlyphFontFamily
import app.kana.learn.ui.theme.tabular

@OptIn(ExperimentalMaterial3Api::class)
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
    inReview: Boolean = false,
    onAddToReview: ((KanaChar) -> Unit)? = null,
) {
    val palette = KanaThemeTokens.palette
    val glyphFont = studyGlyphFontFamily(LocalHandwritingFont.current)
    val savedBaseline = record?.mnemonic.orEmpty()
    var mnemonicText by remember(kana.id, savedBaseline) { mutableStateOf(savedBaseline) }
    var savedFlash by remember(kana.id) { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var comparedTwinId by remember(kana.id, lookalikes) { mutableStateOf(lookalikes.firstOrNull()?.id) }
    var enrolled by remember(kana.id, inReview) { mutableStateOf(inReview) }

    val hasUnsavedChanges = mnemonicText.trim() != savedBaseline.trim()
    val latestHasUnsaved by rememberUpdatedState(hasUnsavedChanges)
    val hookCluster = remember(kana.glyph) { lookalikeClusterForGlyph(kana.glyph) }

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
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
        if (hasUnsavedChanges) showDiscardDialog = true else onDismiss()
    }

    val level = (record?.level ?: 0).coerceIn(0, 5)
    val totalShown = record?.totalShown ?: 0
    val totalCorrect = record?.totalCorrect ?: 0
    val totalWrong = record?.totalWrong ?: 0
    val medianLabel = record?.medianMs?.let { ms -> if (ms < 1000L) "${ms}ms" else String.format("%.1fs", ms / 1000.0) } ?: "New"
    val comparedTwin = lookalikes.firstOrNull { it.id == comparedTwinId } ?: lookalikes.firstOrNull()
    val levelEmblem = when (level) {
        5 -> CandyEmblemKind.CROWN
        4 -> CandyEmblemKind.GEM
        3 -> CandyEmblemKind.FLAME
        else -> CandyEmblemKind.LOOKALIKE_MIRROR
    }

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
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KanaSpacing.lg)
                .padding(bottom = KanaSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
        ) {
            IosSheetGrabber()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = KanaSpacing.minTouchTarget, minHeight = KanaSpacing.minTouchTarget)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = { attemptDismiss() })
                        .padding(horizontal = KanaSpacing.sm),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(if (hasUnsavedChanges) "Cancel" else "Close", color = palette.inkSecondary, style = KanaType.body)
                }
                Text("Kana detail", color = palette.inkPrimary, style = KanaType.headline, modifier = Modifier.semantics { heading() })
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = KanaSpacing.minTouchTarget, minHeight = KanaSpacing.minTouchTarget)
                        .clip(CircleShape)
                        .clickable(enabled = hasUnsavedChanges, role = Role.Button) {
                            onSaveMnemonic(kana.id, mnemonicText.trim())
                            savedFlash = true
                        }
                        .padding(horizontal = KanaSpacing.sm),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Text(
                        text = "Save",
                        color = if (hasUnsavedChanges) palette.brandInk else palette.inkMuted.copy(alpha = KanaAlphas.disabledFill),
                        style = KanaType.headline,
                    )
                }
            }

            val missLabel = if (totalWrong == 1) "1 miss" else "$totalWrong misses"
            StudyPlate(elevated = false, cornerRadius = KanaRadii.card) {
                AdaptiveAccessibilityRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalSpacing = KanaSpacing.lg,
                    verticalSpacing = KanaSpacing.md,
                    leadingContent = {
                        Text(
                            text = kana.glyph,
                            color = palette.inkPrimary,
                            style = KanaStudyGlyphType.hero.copy(fontFamily = glyphFont),
                        )
                    },
                    trailingContent = {
                        Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
                            ) {
                                CandyEmblem(kind = levelEmblem, size = KanaSpacing.section, contentDescription = "Mastery level $level")
                                Text("L$level · ${kana.romaji}", color = palette.inkPrimary, style = KanaType.title2.tabular())
                            }
                            Text(
                                text = if (totalShown == 0) "Not seen yet" else "$totalCorrect/$totalShown right · $medianLabel · $missLabel",
                                color = palette.inkSecondary,
                                style = KanaType.footnote.tabular(),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm)) {
                                KanaAudioChip("Play sound", false) { onPlayAudio(kana.id, slowAudioDefault) }
                                KanaAudioChip("0.75x", true) { onPlayAudio(kana.id, true) }
                            }
                        }
                    },
                )
            }

            if (hookCluster != null) {
                InsetGroupedSection(header = "Lookalike memory hook", cornerRadius = KanaRadii.card) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(KanaSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
                    ) {
                        LookalikeHookArtForGlyph(glyph = kana.glyph, compact = false)
                        Text(kana.socratic.visualCue, color = palette.inkSecondary, style = KanaType.subhead)
                        if (lookalikes.size > 1) {
                            LookalikeTwinPickerRow(lookalikes, comparedTwin?.id, glyphFont) { comparedTwinId = it }
                        }
                    }
                }
            } else if (comparedTwin != null) {
                InsetGroupedSection(header = "Stroke contrast (${kana.glyph} vs ${comparedTwin.glyph})", cornerRadius = KanaRadii.card) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(KanaSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
                    ) {
                        LookalikeStrokeCanvas(
                            leftGlyph = kana.glyph,
                            rightGlyph = comparedTwin.glyph,
                            accentLeft = palette.brandInk,
                            accentRight = palette.ankiNewBlue,
                            highlightCue = kana.socratic.visualCue,
                            height = KanaSpacing.strokeCanvasHeight,
                        )
                        if (lookalikes.size > 1) {
                            LookalikeTwinPickerRow(lookalikes, comparedTwin.id, glyphFont) { comparedTwinId = it }
                        }
                    }
                }
            } else {
                InsetGroupedSection(header = "What to look for", cornerRadius = KanaRadii.card) {
                    Text(
                        text = kana.socratic.visualCue,
                        color = palette.inkPrimary,
                        style = KanaType.subhead,
                        modifier = Modifier.padding(KanaSpacing.lg),
                    )
                }
            }

            KanaMnemonicAndActionsSection(
                kana = kana,
                mnemonicText = mnemonicText,
                hasUnsavedChanges = hasUnsavedChanges,
                savedFlash = savedFlash,
                enrolled = enrolled,
                onMnemonicChange = { mnemonicText = it; savedFlash = false },
                onAddToReview = {
                    enrolled = true
                    onAddToReview?.invoke(kana)
                },
                onPracticeMixups = {
                    if (hasUnsavedChanges) onSaveMnemonic(kana.id, mnemonicText.trim())
                    onDismiss()
                    onDrillLookalikes(kana.id)
                },
            )
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = palette.studyPlateElevated,
            titleContentColor = palette.inkPrimary,
            textContentColor = palette.inkSecondary,
            title = { Text("Discard unsaved note?", style = KanaType.headline) },
            text = { Text("Your mnemonic for ${kana.glyph} has not been saved yet.", style = KanaType.subhead) },
            confirmButton = {
                TextButton(onClick = { showDiscardDialog = false; onDismiss() }) {
                    Text("Discard note", color = palette.ankiLearnRed, style = KanaType.headline)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Keep editing", color = palette.ankiNewBlue, style = KanaType.headline)
                }
            },
        )
    }
}
