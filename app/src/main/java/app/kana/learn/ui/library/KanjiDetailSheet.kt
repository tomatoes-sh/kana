package app.kana.learn.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.JlptKanji
import app.kana.learn.ui.components.InsetGroupedSection
import app.kana.learn.ui.components.IosSheetGrabber
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.*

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
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            IosSheetGrabber()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.clip(CircleShape).background(palette.ankiNewBlueSoft).padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text("${kanji.level} Kanji · ${kanji.strokes} strokes", color = palette.ankiNewBlue, style = KanaType.footnote.tabular())
                }
                val closeInt = remember { MutableInteractionSource() }
                val closePressed by closeInt.collectIsPressedAsState()
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .iosPressScale(pressed = closePressed)
                        .clip(CircleShape)
                        .background(palette.studyPlate)
                        .clickable(interactionSource = closeInt, indication = null, role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(KanaIcons.Close, contentDescription = "Close kanji detail", tint = palette.inkPrimary, modifier = Modifier.size(18.dp))
                }
            }

            StudyPlate(elevated = false, cornerRadius = 22.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = kanji.kanji,
                        color = palette.inkPrimary,
                        fontFamily = ZenKakuFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 96.sp,
                        lineHeight = 104.sp,
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                InsetGroupedSection(header = "Compounds (${kanji.examples.size})") {
                    kanji.examples.forEachIndexed { idx, ex ->
                        val spkInt = remember { MutableInteractionSource() }
                        val spkPressed by spkInt.collectIsPressedAsState()
                        Column(Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${ex.word} (${ex.reading})", color = palette.inkPrimary, style = KanaType.body.copy(fontWeight = FontWeight.Bold))
                                    Text(ex.meaning, color = palette.inkSecondary, style = KanaType.subhead)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .iosPressScale(pressed = spkPressed)
                                        .clip(CircleShape)
                                        .background(palette.vermilionSoft)
                                        .clickable(interactionSource = spkInt, indication = null, role = Role.Button) {
                                            onPlayAudio(ex.audioMp3 ?: ex.word, slowAudioDefault)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(KanaIcons.Speaker, contentDescription = "Play compound audio", tint = palette.vermilion, modifier = Modifier.size(20.dp))
                                }
                            }
                            if (idx < kanji.examples.lastIndex) {
                                HorizontalDivider(Modifier.padding(start = 16.dp), thickness = 0.5.dp, color = palette.divider)
                            }
                        }
                    }
                }
            }

            val reviewInt = remember { MutableInteractionSource() }
            val reviewPressed by reviewInt.collectIsPressedAsState()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .iosPressScale(pressed = reviewPressed && !enrolled)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (enrolled) palette.ankiReviewGreenSoft else palette.vermilion)
                    .clickable(enabled = !enrolled, interactionSource = reviewInt, indication = null, role = Role.Button) {
                        enrolled = true
                        onAddToReview(kanji)
                    },
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (enrolled) {
                    Icon(KanaIcons.Check, contentDescription = null, tint = palette.ankiReviewGreen, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = if (enrolled) "In Review" else "Add to Anki Review",
                    color = if (enrolled) palette.ankiReviewGreen else Color.White,
                    style = KanaType.headline,
                )
            }
        }
    }
}

@Composable
private fun ReadingGroupedRow(label: String, items: List<String>, showDivider: Boolean) {
    val palette = KanaThemeTokens.palette
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, color = palette.inkSecondary, style = KanaType.subhead)
            Spacer(Modifier.width(12.dp))
            Text(
                text = if (items.isEmpty()) "None common" else items.joinToString(" · "),
                color = palette.inkPrimary,
                style = KanaType.body.copy(fontWeight = FontWeight.Medium),
            )
        }
        if (showDivider) {
            HorizontalDivider(Modifier.padding(start = 16.dp), thickness = 0.5.dp, color = palette.divider)
        }
    }
}
