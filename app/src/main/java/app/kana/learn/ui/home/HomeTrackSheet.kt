package app.kana.learn.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.kana.learn.model.JlptTrackMeta
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.components.DarumaEyeCanvas
import app.kana.learn.ui.components.InsetGroupedRow
import app.kana.learn.ui.components.InsetGroupedSection
import app.kana.learn.ui.components.IosSheetGrabber
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.tabular

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackSwitcherSheet(
    activeTrackCode: String,
    jlptTracks: List<JlptTrackMeta>,
    completedByTrack: Map<String, Pair<Int, Int>>,
    onSelectTrack: (StudyTrack) -> Unit,
    onDismiss: () -> Unit,
    darumaEyesByTrack: Map<String, Int> = emptyMap(),
) {
    val palette = KanaThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val trackMetaByLevel = jlptTracks.associateBy { it.level }
    val tracks = StudyTrack.entries

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { IosSheetGrabber(verticalPadding = KanaSpacing.smPlus) },
        containerColor = palette.canvas,
        contentColor = palette.inkPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = KanaSpacing.lg)
                .padding(bottom = KanaSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = KanaSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs),
            ) {
                Text(
                    text = "Study tracks",
                    color = palette.inkPrimary,
                    style = KanaType.title2,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = "Your unit progress and Daruma eyes stay saved across every track.",
                    color = palette.inkSecondary,
                    style = KanaType.subhead,
                )
            }

            InsetGroupedSection(
                cornerRadius = KanaRadii.card,
                footer = "1 eye painted on track start. Both eyes painted when every unit finishes.",
            ) {
                tracks.forEachIndexed { idx, track ->
                    val selected = track.code == activeTrackCode
                    val (done, total) = completedByTrack[track.code]
                        ?: (0 to if (track == StudyTrack.KANA) 38 else 16)
                    val eyes = (darumaEyesByTrack[track.code]
                        ?: when {
                            total > 0 && done >= total -> 2
                            done > 0 || selected -> 1
                            else -> 0
                        }).coerceIn(0, 2)
                    val meta = trackMetaByLevel[track.code]
                    val subtitle = if (track == StudyTrack.KANA) {
                        "$done of $total units · Hiragana, Katakana, Cross-Script"
                    } else {
                        val kanji = meta?.kanjiCount ?: 0
                        val grammar = meta?.grammarCount ?: 0
                        "$done of $total units · $kanji kanji · $grammar grammar"
                    }

                    InsetGroupedRow(
                        title = if (track == StudyTrack.KANA) "Kana foundations" else track.label,
                        subtitle = subtitle,
                        titleColor = if (selected) palette.brandInk else palette.inkPrimary,
                        showDivider = idx < tracks.lastIndex,
                        dividerLeadingInset = KanaSpacing.trackDividerInset,
                        leading = {
                            DarumaEyeCanvas(
                                eyesPainted = eyes,
                                size = KanaSpacing.darumaTrackThumb,
                                animateLatestEye = false,
                            )
                        },
                        trailing = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(KanaRadii.pill))
                                        .background(
                                            when (eyes) {
                                                2 -> palette.matchaSoft
                                                1 -> palette.brandSoft
                                                else -> palette.elevatedL2
                                            },
                                        )
                                        .padding(horizontal = KanaSpacing.sm, vertical = KanaSpacing.xs),
                                ) {
                                    Text(
                                        text = "$eyes/2",
                                        color = when (eyes) {
                                            2 -> palette.matcha
                                            1 -> palette.brandInk
                                            else -> palette.inkMuted
                                        },
                                        style = KanaType.caption1.tabular(),
                                    )
                                }
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .size(KanaSpacing.iconStandard)
                                            .clip(CircleShape)
                                            .background(palette.brandFill),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = KanaIcons.Check,
                                            contentDescription = "Active track",
                                            tint = palette.brandOnFill,
                                            modifier = Modifier.size(KanaSpacing.iconSm),
                                        )
                                    }
                                }
                            }
                        },
                        onClick = {
                            onSelectTrack(track)
                            onDismiss()
                        },
                    )
                }
            }
        }
    }
}
