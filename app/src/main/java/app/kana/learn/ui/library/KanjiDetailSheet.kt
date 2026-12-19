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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.JlptKanji
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily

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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StudyPlate(elevated = true, cornerRadius = 24.dp) {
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
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.indigoSoft)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "${kanji.level} kanji · ${kanji.strokes} strokes",
                                color = palette.indigo,
                                fontFamily = ZenMaruFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                            )
                        }
                        Text(kanji.meaning, color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Black, fontSize = 20.sp)
                        if (kanji.radicalHint.isNotBlank()) {
                            Text(kanji.radicalHint, color = palette.inkSecondary, fontFamily = ZenKakuFamily, fontSize = 13.sp)
                        }
                    }
                }
            }

            StudyPlate(elevated = false, cornerRadius = 18.dp) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ReadingCol("Onyomi", kanji.onyomi, Modifier.weight(1f))
                    ReadingCol("Kunyomi", kanji.kunyomi, Modifier.weight(1f))
                }
            }

            if (kanji.examples.isNotEmpty()) {
                StudyPlate(elevated = false, cornerRadius = 18.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Compounds (${kanji.examples.size})", color = palette.inkSecondary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        kanji.examples.forEach { ex ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.canvasAlt)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${ex.word} (${ex.reading})", color = palette.inkPrimary, fontFamily = ZenKakuFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text(ex.meaning, color = palette.inkSecondary, fontFamily = ZenKakuFamily, fontSize = 13.sp)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(palette.vermilionSoft)
                                        .clickable { onPlayAudio(ex.audioMp3 ?: ex.word, slowAudioDefault) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(KanaIcons.Speaker, "Play compound audio", tint = palette.vermilion, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            SpringKeycap(
                onClick = { onAddToReview(kanji) },
                enabled = !inReview,
                containerColor = if (inReview) palette.matchaSoft else palette.vermilion,
                contentColor = if (inReview) palette.matcha else Color.White,
                borderColor = if (inReview) palette.matcha.copy(alpha = 0.4f) else palette.vermilion,
                modifier = Modifier.fillMaxWidth().height(54.dp),
            ) {
                Text(
                    text = if (inReview) "In review" else "Add to review",
                    color = if (inReview) palette.matcha else Color.White,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }
        }
    }
}

@Composable
private fun ReadingCol(label: String, items: List<String>, modifier: Modifier) {
    val palette = KanaThemeTokens.palette
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = palette.inkMuted, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
        Text(
            text = if (items.isEmpty()) "None common" else items.joinToString(" · "),
            color = palette.inkPrimary,
            fontFamily = ZenKakuFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.5.sp,
        )
    }
}
