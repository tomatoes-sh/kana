package app.kana.learn.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.KanaChar
import app.kana.learn.model.MasteryRecord
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.LocalHandwritingFont
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.studyGlyphFontFamily

@OptIn(ExperimentalLayoutApi::class)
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mnemonicText by remember(kana.id, record?.mnemonic) { mutableStateOf(record?.mnemonic.orEmpty()) }
    var savedFlash by remember { mutableStateOf(false) }

    val level = (record?.level ?: 0).coerceIn(0, 5)
    val tokenDrawable = KanaAssets.MASTERY_TOKENS[level]
    val totalShown = record?.totalShown ?: 0
    val totalCorrect = record?.totalCorrect ?: 0
    val totalWrong = record?.totalWrong ?: 0
    val medianLabel = record?.medianMs?.let { ms ->
        if (ms < 1000L) "${ms}ms" else String.format("%.1fs", ms / 1000.0)
    } ?: "New"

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
                        text = kana.glyph,
                        color = palette.inkPrimary,
                        fontFamily = glyphFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 96.sp,
                        lineHeight = 104.sp,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KanaAssetImage(tokenDrawable, "Mastery level $level", Modifier.size(28.dp), ContentScale.Fit, 8.dp)
                            Text("L$level · ${kana.romaji}", color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Black, fontSize = 22.sp)
                        }
                        Text(
                            text = if (totalShown == 0) {
                                "Not seen yet"
                            } else {
                                "$totalCorrect/$totalShown right · $medianLabel median · $totalWrong misses"
                            },
                            color = palette.inkSecondary,
                            fontFamily = ZenKakuFamily,
                            fontSize = 13.sp,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AudioChip("Play") { onPlayAudio(kana.id, false) }
                            AudioChip("0.75x") { onPlayAudio(kana.id, true) }
                        }
                    }
                }
            }

            StudyPlate(elevated = false, cornerRadius = 18.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("What to look for", color = palette.indigo, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    Text(kana.socratic.visualCue, color = palette.inkPrimary, fontFamily = ZenKakuFamily, fontSize = 14.sp, lineHeight = 20.sp)
                }
            }

            if (lookalikes.isNotEmpty()) {
                StudyPlate(elevated = false, cornerRadius = 18.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Mixed up with", color = palette.inkSecondary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            lookalikes.forEach { twin ->
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.canvasAlt)
                                        .border(1.dp, palette.studyPlateBorder, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(twin.glyph, color = palette.inkPrimary, fontFamily = glyphFont, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                                    Text(twin.romaji, color = palette.inkMuted, fontFamily = ZenMaruFamily, fontSize = 12.5.sp)
                                }
                            }
                        }
                    }
                }
            }

            StudyPlate(elevated = false, cornerRadius = 18.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Your personal note", color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        if (savedFlash) {
                            Text("Saved", color = palette.matcha, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                    OutlinedTextField(
                        value = mnemonicText,
                        onValueChange = { mnemonicText = it; savedFlash = false },
                        maxLines = 3,
                        placeholder = {
                            Text("Write your own memory hook for ${kana.glyph}...", color = palette.inkMuted, fontFamily = ZenKakuFamily, fontSize = 13.5.sp)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.vermilion,
                            unfocusedBorderColor = palette.studyPlateBorder,
                            focusedTextColor = palette.inkPrimary,
                            unfocusedTextColor = palette.inkPrimary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SpringKeycap(
                            onClick = { onSaveMnemonic(kana.id, mnemonicText.trim()); savedFlash = true },
                            containerColor = palette.canvasAlt,
                            contentColor = palette.inkPrimary,
                            borderColor = palette.studyPlateBorder,
                            modifier = Modifier.weight(1f).height(50.dp),
                        ) {
                            Text("Save note", color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        SpringKeycap(
                            onClick = { onDismiss(); onDrillLookalikes(kana.id) },
                            containerColor = palette.vermilion,
                            contentColor = Color.White,
                            borderColor = palette.vermilion,
                            modifier = Modifier.weight(1.3f).height(50.dp),
                        ) {
                            Text("Drill lookalikes", color = Color.White, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioChip(label: String, onClick: () -> Unit) {
    val palette = KanaThemeTokens.palette
    Row(
        modifier = Modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(palette.vermilionSoft)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(KanaIcons.Speaker, label, tint = palette.vermilion, modifier = Modifier.size(16.dp))
        Text(label, color = palette.vermilion, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}
