package app.kana.learn.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.kana.learn.model.JlptTrackMeta
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.components.KanaWordmark
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.WashiBackground
import app.kana.learn.ui.components.WashiPattern
import app.kana.learn.ui.glass.LiquidGlassHeaderPill
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType

@Composable
fun OnboardingScreen(
    jlptTracks: List<JlptTrackMeta>,
    kanjiCountByLevel: Map<String, Int>,
    onStartDiagnostic: () -> Unit,
    onSelectTrackDirect: (StudyTrack) -> Unit,
    onPlayAudio: (String) -> Unit,
    onPaintDarumaEye: (String, Int) -> Unit = { _, _ -> },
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
                    .padding(horizontal = 16.dp)
                    .padding(top = 10.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // Brand mark + live studio audio preview pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    KanaWordmark(compact = true, showSubtitle = false)
                    LiquidGlassHeaderPill(
                        onClick = { onPlayAudio("こんにちは") },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Icon(
                            imageVector = KanaIcons.Speaker,
                            contentDescription = "Play Japanese greeting audio",
                            tint = palette.vermilion,
                            modifier = Modifier.size(17.dp),
                        )
                        Text(
                            text = "こんにちは",
                            color = palette.inkPrimary,
                            style = KanaType.subhead.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                        )
                    }
                }

                // Left-aligned 34.sp Apple HIG Large Title
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Read Japanese at sight speed",
                        color = palette.inkPrimary,
                        style = KanaType.largeTitle,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = "Live stroke anatomy, studio recordings, and FSRS-5 review from Kana through JLPT N2.",
                        color = palette.inkSecondary,
                        style = KanaType.subhead,
                    )
                }

                // Live animated ぬ vs め stroke comparison right on Onboarding
                OnboardingLookalikeShowcaseCard()

                // 3 crisp left-aligned Apple Music style feature rows
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    ONBOARDING_FEATURES.forEachIndexed { idx, spec ->
                        OnboardingFeatureRow(spec = spec, index = idx)
                    }
                }

                // Goal Daruma eye-painting vow + .insetGrouped 5-track commitment selector
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Set your study vow",
                        color = palette.inkPrimary,
                        style = KanaType.title2,
                        modifier = Modifier.semantics { heading() },
                    )

                    OnboardingDarumaVowCard(selectedTrack = selectedTrack)

                    OnboardingTrackSelectorGroup(
                        selectedTrack = selectedTrack,
                        trackByLevel = trackByLevel,
                        kanjiCountByLevel = kanjiCountByLevel,
                        onSelectTrack = { track ->
                            selectedTrack = track
                            onPaintDarumaEye(track.code, 1)
                        },
                    )
                }
            }

            OnboardingBottomDock(
                selectedTrack = selectedTrack,
                onPrimaryAction = {
                    onPaintDarumaEye(selectedTrack.code, 1)
                    if (selectedTrack == StudyTrack.KANA) {
                        onStartDiagnostic()
                    } else {
                        onSelectTrackDirect(selectedTrack)
                    }
                },
                onSecondaryAction = {
                    onPaintDarumaEye(selectedTrack.code, 1)
                    if (selectedTrack == StudyTrack.KANA) {
                        onSelectTrackDirect(StudyTrack.KANA)
                    } else {
                        onStartDiagnostic()
                    }
                },
            )
        }
    }
}

@Composable
private fun OnboardingBottomDock(
    selectedTrack: StudyTrack,
    onPrimaryAction: () -> Unit,
    onSecondaryAction: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val primaryLabel = if (selectedTrack == StudyTrack.KANA) {
        "Run 2-min kana check"
    } else {
        "Start ${selectedTrack.label}"
    }
    val secondaryLabel = if (selectedTrack == StudyTrack.KANA) {
        "Start straight on Path"
    } else {
        "Run 2-min kana check"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.canvas)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SpringKeycap(
                onClick = onPrimaryAction,
                containerColor = palette.vermilion,
                contentColor = Color.White,
                borderColor = Color.Transparent,
                cornerRadius = 999.dp,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(
                    text = primaryLabel,
                    color = Color.White,
                    style = KanaType.headline,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(
                        role = Role.Button,
                        onClick = onSecondaryAction,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = secondaryLabel,
                    color = palette.vermilion,
                    style = KanaType.subhead.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}
