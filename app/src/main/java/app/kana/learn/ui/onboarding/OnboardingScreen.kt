package app.kana.learn.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import app.kana.learn.model.JlptTrackMeta
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.components.KanaWordmark
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.components.WashiBackground
import app.kana.learn.ui.components.WashiPattern
import app.kana.learn.ui.glass.LiquidGlassHeaderPill
import app.kana.learn.ui.glass.ScrollEdge
import app.kana.learn.ui.glass.ScrollEdgeFadeApron
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.CastMember
import app.kana.learn.ui.lottie.CastReaction
import app.kana.learn.ui.lottie.CastStageView
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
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
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = KanaSpacing.lg)
                        .padding(top = KanaSpacing.sm, bottom = KanaSpacing.section),
                    verticalArrangement = Arrangement.spacedBy(KanaSpacing.lg),
                ) {
                    // Brand wordmark + live studio audio greeting pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        KanaWordmark(compact = true, showSubtitle = false)
                        LiquidGlassHeaderPill(
                            onClick = { onPlayAudio("こんにちは") },
                            contentPadding = PaddingValues(horizontal = KanaSpacing.md, vertical = KanaSpacing.smPlus),
                        ) {
                            Icon(
                                imageVector = KanaIcons.Speaker,
                                contentDescription = "Play Japanese greeting audio",
                                tint = palette.brandInk,
                                modifier = Modifier.size(KanaSpacing.iconSm),
                            )
                            Text(
                                text = "こんにちは",
                                color = palette.inkPrimary,
                                style = KanaType.headline,
                                maxLines = 1,
                            )
                        }
                    }

                    // Flagship Sunny Yuzu Hachi cast stage + calm Apple-style welcome headline
                    Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus)) {
                        CastStageView(
                            member = CastMember.HACHI,
                            reaction = CastReaction.IDLE,
                            modifier = Modifier.size(KanaSpacing.castAvatarCard),
                            contentDescription = "Hachi the Shiba study guide",
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
                            Text(
                                text = "Read Japanese at sight speed",
                                color = palette.inkPrimary,
                                style = KanaType.largeTitle,
                                modifier = Modifier.semantics { heading() },
                            )
                            Text(
                                text = "Drill lookalike kana, themed JLPT N5 to N2 units, and real FSRS-5 reviews offline.",
                                color = palette.inkSecondary,
                                style = KanaType.subhead,
                            )
                        }
                    }

                    // 3 left-aligned CandyEmblem feature rows separated by 56dp text-aligned hairlines
                    OnboardingValueRowsGroup()

                    // .insetGrouped 5-track selector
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

                ScrollEdgeFadeApron(
                    edge = ScrollEdge.Bottom,
                    height = KanaSpacing.searchIconBox,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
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
    val reduceMotion = rememberEffectiveReduceMotion()
    val primaryLabel = if (selectedTrack == StudyTrack.KANA) {
        "Test kana speed"
    } else {
        "Start ${selectedTrack.label}"
    }
    val secondaryLabel = if (selectedTrack == StudyTrack.KANA) {
        "Skip to Path"
    } else {
        "Test kana speed"
    }

    val secondaryInteraction = remember { MutableInteractionSource() }
    val secondaryPressed by secondaryInteraction.collectIsPressedAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.canvas)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = KanaSpacing.hairline, color = palette.divider)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TactileBevelTextButton(
                text = primaryLabel,
                tone = KanaButtonTone.BRAND_YUZU,
                onClick = onPrimaryAction,
                modifier = Modifier.fillMaxWidth(),
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = KanaSpacing.minTouchTarget)
                    .iosPressScale(pressed = secondaryPressed, reduceMotion = reduceMotion)
                    .clip(RoundedCornerShape(KanaRadii.pill))
                    .clickable(
                        interactionSource = secondaryInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = onSecondaryAction,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = secondaryLabel,
                    color = palette.brandInk,
                    style = KanaType.headline.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}
