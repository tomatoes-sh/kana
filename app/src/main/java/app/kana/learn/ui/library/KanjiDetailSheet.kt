package app.kana.learn.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.icons.KanaIcons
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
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
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "${kanji.level} kanji · ${kanji.strokes} strokes",
                        color = palette.ankiNewBlue,
                        style = KanaType.footnote.tabular(),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.studyPlate)
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = KanaIcons.Close,
                        contentDescription = "Close kanji detail",
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(18.dp),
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
                        text = kanji.kanji,
                        color = palette.inkPrimary,
                        fontFamily = ZenKakuFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 96.sp,
                        lineHeight = 104.sp,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = kanji.meaning,
                            color = palette.inkPrimary,
                            style = KanaType.title2,
                        )
                        if (kanji.radicalHint.isNotBlank()) {
                            Text(
                                text = kanji.radicalHint,
                                color = palette.inkSecondary,
                                style = KanaType.subhead,
                            )
                        }
                    }
                }
            }

            StudyPlate(elevated = false, cornerRadius = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ReadingCol("Onyomi", kanji.onyomi, Modifier.weight(1f))
                    ReadingCol("Kunyomi", kanji.kunyomi, Modifier.weight(1f))
                }
            }

            if (kanji.examples.isNotEmpty()) {
                InsetGroupedSection(
                    header = "Compounds (${kanji.examples.size})",
                ) {
                    kanji.examples.forEachIndexed { idx, ex ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "${ex.word} (${ex.reading})",
                                        color = palette.inkPrimary,
                                        style = KanaType.body.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = ex.meaning,
                                        color = palette.inkSecondary,
                                        style = KanaType.subhead,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(palette.vermilionSoft)
                                        .clickable(role = Role.Button) {
                                            onPlayAudio(ex.audioMp3 ?: ex.word, slowAudioDefault)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = KanaIcons.Speaker,
                                        contentDescription = "Play compound audio",
                                        tint = palette.vermilion,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            if (idx < kanji.examples.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 16.dp),
                                    thickness = 0.5.dp,
                                    color = palette.divider,
                                )
                            }
                        }
                    }
                }
            }

            SpringKeycap(
                onClick = { onAddToReview(kanji) },
                enabled = !inReview,
                containerColor = if (inReview) palette.ankiReviewGreenSoft else palette.vermilion,
                contentColor = if (inReview) palette.ankiReviewGreen else Color.White,
                borderColor = Color.Transparent,
                cornerRadius = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Text(
                    text = if (inReview) "In review" else "Add to review",
                    color = if (inReview) palette.ankiReviewGreen else Color.White,
                    style = KanaType.headline,
                )
            }
        }
    }
}

@Composable
private fun ReadingCol(label: String, items: List<String>, modifier: Modifier) {
    val palette = KanaThemeTokens.palette
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            color = palette.inkSecondary,
            style = KanaType.footnote,
        )
        Text(
            text = if (items.isEmpty()) "None common" else items.joinToString(" · "),
            color = palette.inkPrimary,
            style = KanaType.body,
        )
    }
}
