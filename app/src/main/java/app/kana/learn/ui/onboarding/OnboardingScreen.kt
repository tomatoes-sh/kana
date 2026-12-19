package app.kana.learn.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.JlptTrackMeta
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.components.KanaWordmark
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.WashiBackground
import app.kana.learn.ui.components.WashiPattern
import app.kana.learn.ui.glass.LiquidGlassHeaderPill
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily

@Composable
fun OnboardingScreen(
    jlptTracks: List<JlptTrackMeta>,
    kanjiCountByLevel: Map<String, Int>,
    onStartDiagnostic: () -> Unit,
    onSelectTrackDirect: (StudyTrack) -> Unit,
    onPlayAudio: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    var selectedTrack by remember { mutableStateOf(StudyTrack.KANA) }
    val trackByLevel = remember(jlptTracks) { jlptTracks.associateBy { it.level } }

    WashiBackground(modifier = modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 10.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        KanaWordmark(compact = false, showSubtitle = false)
                        LiquidGlassHeaderPill(
                            onClick = { onPlayAudio("こんにちは") },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = KanaIcons.Speaker,
                                contentDescription = "Play studio greeting audio",
                                tint = palette.vermilion,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "こんにちは",
                                color = palette.inkPrimary,
                                fontFamily = ZenMaruFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                            )
                        }
                    }
                    Text(
                        text = "Read real Japanese without wall posters or cramming.",
                        color = palette.inkSecondary,
                        fontFamily = ZenKakuFamily,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    )
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(ONBOARDING_PROMISES, key = { it.drawableName }) { spec ->
                        OnboardingPromiseCard(spec = spec)
                    }
                }

                Column(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Pick where to begin",
                        color = palette.inkPrimary,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                    )

                    OnboardingTrackRow(
                        title = "Start with Kana",
                        countsLine = "208 kana · 2-min placement check",
                        badgeText = "あ",
                        emblemDrawable = KanaAssets.FEAT_LOOKALIKE_MIRROR,
                        selected = selectedTrack == StudyTrack.KANA,
                        onClick = { selectedTrack = StudyTrack.KANA },
                    )

                    listOf(StudyTrack.N5, StudyTrack.N4, StudyTrack.N3, StudyTrack.N2).forEach { track ->
                        val meta = trackByLevel[track.code]
                        val kanjiCount = kanjiCountByLevel[track.code] ?: meta?.kanjiCount ?: 0
                        val grammarCount = meta?.grammarCount ?: 0
                        val coreCount = meta?.coreWordCount ?: 0
                        val countsLine = buildString {
                            append("$kanjiCount kanji")
                            if (grammarCount > 0) append(" · $grammarCount grammar")
                            if (coreCount > 0) append(" · $coreCount core")
                        }
                        OnboardingTrackRow(
                            title = "Jump to ${track.label}",
                            countsLine = countsLine,
                            badgeText = track.code,
                            emblemDrawable = KanaAssets.TRACK_EMBLEMS[track.code],
                            selected = selectedTrack == track,
                            onClick = { selectedTrack = track },
                        )
                    }
                }
            }

            OnboardingBottomDock(
                selectedTrack = selectedTrack,
                onStartDiagnostic = onStartDiagnostic,
                onSelectTrackDirect = onSelectTrackDirect,
            )
        }
    }
}

@Composable
private fun OnboardingBottomDock(
    selectedTrack: StudyTrack,
    onStartDiagnostic: () -> Unit,
    onSelectTrackDirect: (StudyTrack) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.canvas)
            .border(width = 1.dp, color = palette.divider)
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val primaryLabel = if (selectedTrack == StudyTrack.KANA) {
            "Start 2-min kana check"
        } else {
            "Start ${selectedTrack.label}"
        }
        SpringKeycap(
            onClick = {
                if (selectedTrack == StudyTrack.KANA) {
                    onStartDiagnostic()
                } else {
                    onSelectTrackDirect(selectedTrack)
                }
            },
            containerColor = palette.vermilion,
            contentColor = Color.White,
            borderColor = palette.vermilion,
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
        ) {
            Text(
                text = primaryLabel,
                color = Color.White,
                fontFamily = ZenMaruFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp,
            )
        }

        if (selectedTrack == StudyTrack.KANA) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(
                        role = Role.Button,
                        onClick = { onSelectTrackDirect(StudyTrack.KANA) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Brand new to kana? Begin at Hiragana Unit 1",
                    color = palette.inkSecondary,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                )
            }
        } else {
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
