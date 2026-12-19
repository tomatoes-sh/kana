package app.kana.learn.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.JlptTrackMeta
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily

@Composable
fun TrackSwitcherSheet(
    activeTrackCode: String,
    jlptTracks: List<JlptTrackMeta>,
    completedByTrack: Map<String, Pair<Int, Int>>,
    onSelectTrack: (StudyTrack) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val trackMetaByLevel = jlptTracks.associateBy { it.level }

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
                .padding(horizontal = 18.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Switch study track",
                color = palette.inkPrimary,
                fontFamily = ZenMaruFamily,
                fontWeight = FontWeight.Black,
                fontSize = 19.sp,
            )
            Text(
                text = "Your progress stays saved across every track.",
                color = palette.inkSecondary,
                fontFamily = ZenKakuFamily,
                fontSize = 13.sp,
            )

            StudyTrack.entries.forEach { track ->
                val selected = track.code == activeTrackCode
                val (done, total) = completedByTrack[track.code] ?: (0 to if (track == StudyTrack.KANA) 38 else 16)
                val meta = trackMetaByLevel[track.code]
                val sub = if (track == StudyTrack.KANA) {
                    "$done of $total units · Hiragana, Katakana, Cross-Script"
                } else {
                    val kanji = meta?.kanjiCount ?: 0
                    val grammar = meta?.grammarCount ?: 0
                    "$done of $total units · $kanji kanji · $grammar grammar"
                }

                TrackSheetRow(
                    title = if (track == StudyTrack.KANA) "Kana Foundations" else track.label,
                    subtitle = sub,
                    badge = if (track == StudyTrack.KANA) "あ" else track.code,
                    emblem = KanaAssets.TRACK_EMBLEMS[track.code],
                    selected = selected,
                    onClick = {
                        onSelectTrack(track)
                        onDismiss()
                    },
                )
            }
        }
    }
}

@Composable
private fun TrackSheetRow(
    title: String,
    subtitle: String,
    badge: String,
    emblem: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 58.dp)
            .clip(shape)
            .background(if (selected) palette.studyPlateElevated else palette.studyPlate)
            .border(if (selected) 1.75.dp else 1.dp, if (selected) palette.vermilion else palette.studyPlateBorder, shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (emblem != null) {
            KanaAssetImage(
                drawableName = emblem,
                contentDescription = title,
                contentScale = ContentScale.Fit,
                cornerRadius = 10.dp,
                fallbackLabel = badge,
                modifier = Modifier.size(36.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.vermilionSoft),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badge,
                    color = palette.vermilion,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 17.sp,
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                color = palette.inkPrimary,
                fontFamily = ZenMaruFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                color = palette.inkSecondary,
                fontFamily = ZenKakuFamily,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(palette.vermilion),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = KanaIcons.Check,
                    contentDescription = "Active track",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}
