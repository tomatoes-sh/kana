package app.kana.learn.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import app.kana.learn.model.JlptKanji
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.InsetGroupedSection
import app.kana.learn.ui.components.IosSheetGrabber
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaStudyGlyphType
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.tabular

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KanjiDetailSheet(
    kanji: JlptKanji,
    slowAudioDefault: Boolean,
    inReview: Boolean,
    onDismiss: () -> Unit,
    onPlayAudio: (audioKey: String, slow: Boolean) -> Unit,
    onAddToReview: (JlptKanji) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var enrolled by remember(kanji.id, inReview) { mutableStateOf(inReview) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                .padding(horizontal = KanaSpacing.lg)
                .padding(bottom = KanaSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.lg),
        ) {
            IosSheetGrabber()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.ankiNewBlueSoft)
                        .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.xs),
                ) {
                    val strokeLabel = if (kanji.strokes == 1) "1 stroke" else "${kanji.strokes} strokes"
                    Text(
                        text = "${kanji.level} kanji · $strokeLabel",
                        color = palette.ankiNewBlue,
                        style = KanaType.footnote.tabular(),
                    )
                }
                val closeInt = remember { MutableInteractionSource() }
                val closePressed by closeInt.collectIsPressedAsState()
                Box(
                    modifier = Modifier
                        .size(KanaSpacing.minTouchTarget)
                        .iosPressScale(pressed = closePressed)
                        .clip(CircleShape)
                        .background(palette.studyPlate)
                        .clickable(interactionSource = closeInt, indication = null, role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = KanaIcons.Close,
                        contentDescription = "Close kanji detail",
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(KanaSpacing.closeGlyphSize),
                    )
                }
            }

            StudyPlate(elevated = false, cornerRadius = KanaRadii.card) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(KanaSpacing.lg),
                ) {
                    Text(
                        text = kanji.kanji,
                        color = palette.inkPrimary,
                        style = KanaStudyGlyphType.hero.copy(fontFamily = ZenKakuFamily),
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
                        Text(kanji.meaning, color = palette.inkPrimary, style = KanaType.title2)
                        if (kanji.radicalHint.isNotBlank()) {
                            Text(kanji.radicalHint, color = palette.inkSecondary, style = KanaType.subhead)
                        }
                    }
                }
            }

            InsetGroupedSection(header = "Readings") {
                ReadingGroupedRow("Onyomi", kanji.onyomi, showDivider = true)
                ReadingGroupedRow("Kunyomi", kanji.kunyomi, showDivider = false)
            }

            if (kanji.examples.isNotEmpty()) {
                InsetGroupedSection(
                    header = "Compounds",
                    headerTrailing = {
                        Text("${kanji.examples.size}", color = palette.inkMuted, style = KanaType.footnote.tabular())
                    },
                ) {
                    kanji.examples.forEachIndexed { idx, ex ->
                        val spkInt = remember { MutableInteractionSource() }
                        val spkPressed by spkInt.collectIsPressedAsState()
                        Column(Modifier.fillMaxWidth()) {
                            AdaptiveAccessibilityRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.md),
                                horizontalSpacing = KanaSpacing.smPlus,
                                verticalSpacing = KanaSpacing.sm,
                                leadingContent = {
                                    Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
                                        Text("${ex.word} (${ex.reading})", color = palette.inkPrimary, style = KanaType.headline)
                                        Text(ex.meaning, color = palette.inkSecondary, style = KanaType.subhead)
                                    }
                                },
                                trailingContent = {
                                    Box(
                                        modifier = Modifier
                                            .size(KanaSpacing.minTouchTarget)
                                            .iosPressScale(pressed = spkPressed)
                                            .clip(CircleShape)
                                            .background(palette.brandSoft)
                                            .clickable(interactionSource = spkInt, indication = null, role = Role.Button) {
                                                onPlayAudio(ex.audioMp3 ?: ex.word, slowAudioDefault)
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = KanaIcons.Speaker,
                                            contentDescription = "Play compound audio",
                                            tint = palette.brandInk,
                                            modifier = Modifier.size(KanaSpacing.inlineIconSize),
                                        )
                                    }
                                },
                            )
                            if (idx < kanji.examples.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = KanaSpacing.lg),
                                    thickness = KanaSpacing.hairline,
                                    color = palette.divider,
                                )
                            }
                        }
                    }
                }
            }

            TactileBevelTextButton(
                text = if (enrolled) "In review" else "Add to review",
                onClick = {
                    enrolled = true
                    onAddToReview(kanji)
                },
                tone = if (enrolled) KanaButtonTone.GOOD_GREEN else KanaButtonTone.BRAND_YUZU,
                enabled = !enrolled,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ReadingGroupedRow(label: String, items: List<String>, showDivider: Boolean) {
    val palette = KanaThemeTokens.palette
    Column(Modifier.fillMaxWidth()) {
        AdaptiveAccessibilityRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.md),
            horizontalSpacing = KanaSpacing.md,
            verticalSpacing = KanaSpacing.xs,
            leadingContent = { Text(label, color = palette.inkSecondary, style = KanaType.subhead) },
            trailingContent = {
                Text(
                    text = if (items.isEmpty()) "None common" else items.joinToString(" · "),
                    color = palette.inkPrimary,
                    style = KanaType.body.copy(fontWeight = FontWeight.Medium),
                )
            },
        )
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = KanaSpacing.lg),
                thickness = KanaSpacing.hairline,
                color = palette.divider,
            )
        }
    }
}
