package app.kana.learn.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.kana.learn.model.JlptTrackMeta
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.DarumaEyeCanvas
import app.kana.learn.ui.components.InsetGroupedRow
import app.kana.learn.ui.components.InsetGroupedSection
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.LookalikeStrokeCanvas
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.concentricRadius
import app.kana.learn.ui.components.staggeredSpringReveal
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType

internal data class OnboardingFeatureSpec(
    val drawableName: String,
    val title: String,
    val body: String,
    val fallbackLabel: String,
)

internal val ONBOARDING_FEATURES = listOf(
    OnboardingFeatureSpec(
        drawableName = KanaAssets.FEAT_LOOKALIKE_MIRROR,
        title = "Spot twins side by side",
        body = "Train ぬ vs め and シ vs ツ together before mix-ups turn into habits.",
        fallbackLabel = "Twins",
    ),
    OnboardingFeatureSpec(
        drawableName = KanaAssets.FEAT_DECK_BOX,
        title = "Shuffled recall, never chart order",
        body = "Every drill scrambles glyphs so you read shapes anywhere on sight.",
        fallbackLabel = "Shuffle",
    ),
    OnboardingFeatureSpec(
        drawableName = KanaAssets.FEAT_AUDIO_BELL,
        title = "Studio audio and FSRS-5 review",
        body = "Hear natural Japanese at full or 0.75x speed as reviews space out.",
        fallbackLabel = "Audio",
    ),
)

@Composable
internal fun OnboardingLookalikeShowcaseCard(
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    StudyPlate(
        modifier = modifier
            .fillMaxWidth()
            .staggeredSpringReveal(index = 0, key = "onboard_lookalike"),
        elevated = false,
        borderColor = Color.Transparent,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AdaptiveAccessibilityRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalSpacing = 10.dp,
                verticalSpacing = 6.dp,
                leadingContent = {
                    Text(
                        text = "Live stroke anatomy",
                        color = palette.inkPrimary,
                        style = KanaType.headline,
                    )
                },
                trailingContent = {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.vermilionSoft)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "ぬ vs め",
                            color = palette.vermilion,
                            style = KanaType.footnote,
                        )
                    }
                },
            )

            LookalikeStrokeCanvas(
                leftGlyph = "ぬ",
                rightGlyph = "め",
                accentLeft = palette.vermilion,
                accentRight = palette.ankiNewBlue,
                highlightCue = "ぬ ties a closed loop at the bottom. め sweeps open.",
                playAnimation = true,
                height = 148.dp,
            )
        }
    }
}

@Composable
internal fun OnboardingFeatureRow(
    spec: OnboardingFeatureSpec,
    index: Int,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .staggeredSpringReveal(index = index + 1, key = "onboard_feat_${spec.title}")
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(concentricRadius(18.dp, 6.dp)))
                .background(palette.studyPlate)
                .padding(5.dp),
            contentAlignment = Alignment.Center,
        ) {
            KanaAssetImage(
                drawableName = spec.drawableName,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                cornerRadius = 8.dp,
                fallbackLabel = spec.fallbackLabel,
                modifier = Modifier.size(34.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = spec.title,
                color = palette.inkPrimary,
                style = KanaType.headline,
            )
            Text(
                text = spec.body,
                color = palette.inkSecondary,
                style = KanaType.subhead,
            )
        }
    }
}

@Composable
internal fun OnboardingDarumaVowCard(
    selectedTrack: StudyTrack,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val vowTrackTitle = if (selectedTrack == StudyTrack.KANA) "Kana Foundations" else selectedTrack.label

    StudyPlate(
        modifier = modifier
            .fillMaxWidth()
            .staggeredSpringReveal(index = 4, key = "onboard_daruma_vow"),
        elevated = false,
        borderColor = Color.Transparent,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        AdaptiveAccessibilityRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalSpacing = 14.dp,
            verticalSpacing = 10.dp,
            leadingContent = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Left eye painted for $vowTrackTitle",
                        color = palette.inkPrimary,
                        style = KanaType.headline,
                    )
                    Text(
                        text = "Start a track to brush the left sumi eye. Finish every unit to paint the right eye in gold.",
                        color = palette.inkSecondary,
                        style = KanaType.subhead,
                    )
                }
            },
            trailingContent = {
                key(selectedTrack.code) {
                    DarumaEyeCanvas(
                        eyesPainted = 1,
                        trackLabel = if (selectedTrack == StudyTrack.KANA) "Kana" else selectedTrack.code,
                        size = 74.dp,
                        animateLatestEye = true,
                    )
                }
            },
        )
    }
}

@Composable
internal fun OnboardingTrackSelectorGroup(
    selectedTrack: StudyTrack,
    trackByLevel: Map<String, JlptTrackMeta>,
    kanjiCountByLevel: Map<String, Int>,
    onSelectTrack: (StudyTrack) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val tracks = StudyTrack.entries

    InsetGroupedSection(
        modifier = modifier.staggeredSpringReveal(index = 5, key = "onboard_tracks"),
        header = "Choose starting track",
        footer = "You can switch between Kana and JLPT tracks anytime without losing progress.",
        cornerRadius = 20.dp,
    ) {
        tracks.forEachIndexed { idx, track ->
            val selected = track == selectedTrack
            val meta = trackByLevel[track.code]
            val title = if (track == StudyTrack.KANA) "Start with Kana" else "Jump to ${track.label}"
            val subtitle = if (track == StudyTrack.KANA) {
                "208 kana · 2-min placement check"
            } else {
                val kanjiCount = kanjiCountByLevel[track.code] ?: meta?.kanjiCount ?: 0
                val grammarCount = meta?.grammarCount ?: 0
                val coreCount = meta?.coreWordCount ?: 0
                buildString {
                    append("$kanjiCount kanji")
                    if (grammarCount > 0) append(" · $grammarCount grammar")
                    if (coreCount > 0) append(" · $coreCount core")
                }
            }
            val emblemDrawable = if (track == StudyTrack.KANA) {
                KanaAssets.FEAT_LOOKALIKE_MIRROR
            } else {
                KanaAssets.TRACK_EMBLEMS[track.code]
            }

            InsetGroupedRow(
                title = title,
                subtitle = subtitle,
                showDivider = idx < tracks.lastIndex,
                dividerLeadingInset = 60.dp,
                titleColor = if (selected) palette.vermilion else palette.inkPrimary,
                leading = {
                    KanaAssetImage(
                        drawableName = emblemDrawable ?: KanaAssets.FEAT_LOOKALIKE_MIRROR,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        cornerRadius = 10.dp,
                        fallbackLabel = if (track == StudyTrack.KANA) "あ" else track.code,
                        modifier = Modifier.size(36.dp),
                    )
                },
                trailing = {
                    SelectionCheckCircle(selected = selected)
                },
                onClick = { onSelectTrack(track) },
            )
        }
    }
}

@Composable
private fun SelectionCheckCircle(selected: Boolean) {
    val palette = KanaThemeTokens.palette
    val fill by animateColorAsState(
        targetValue = if (selected) palette.vermilion else Color.Transparent,
        animationSpec = tween(durationMillis = 160),
        label = "trackCheckFill",
    )
    val rim by animateColorAsState(
        targetValue = if (selected) palette.vermilion else palette.divider,
        animationSpec = tween(durationMillis = 160),
        label = "trackCheckRim",
    )

    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(fill)
            .border(width = 1.6.dp, color = rim, shape = CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = KanaIcons.Check,
                contentDescription = "Selected",
                tint = Color.White,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}
