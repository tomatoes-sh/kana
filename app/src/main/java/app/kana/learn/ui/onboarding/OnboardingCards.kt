package app.kana.learn.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import app.kana.learn.model.JlptTrackMeta
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.components.InsetGroupedRow
import app.kana.learn.ui.components.InsetGroupedSection
import app.kana.learn.ui.components.staggeredSpringReveal
import app.kana.learn.ui.icons.CandyEmblem
import app.kana.learn.ui.icons.CandyEmblemKind
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaMotion
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType

internal data class OnboardingFeatureSpec(
    val emblem: CandyEmblemKind,
    val title: String,
    val body: String,
)

internal val ONBOARDING_FEATURES = listOf(
    OnboardingFeatureSpec(
        emblem = CandyEmblemKind.LOOKALIKE_MIRROR,
        title = "Spot lookalikes side by side",
        body = "Train ぬ vs め and シ vs ツ with visual stroke cues before mix-ups stick.",
    ),
    OnboardingFeatureSpec(
        emblem = CandyEmblemKind.SPEED_BELL,
        title = "Break chart-order recall",
        body = "Every drill shuffles away from a-i-u-e-o so characters read on sight.",
    ),
    OnboardingFeatureSpec(
        emblem = CandyEmblemKind.KANJI_BLOCK,
        title = "Full N5 to N2 FSRS-5 path",
        body = "Studio audio, 493 kanji, 124 grammar guides, and 5,999 Core cards.",
    ),
)

@Composable
internal fun OnboardingValueRowsGroup(
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val innerTileRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(KanaRadii.card))
            .background(palette.studyPlate),
    ) {
        ONBOARDING_FEATURES.forEachIndexed { idx, spec ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredSpringReveal(index = idx, key = "onboard_feat_${spec.title}")
                    .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.md)
                    .semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md),
            ) {
                Box(
                    modifier = Modifier
                        .size(KanaSpacing.emblemTileSize)
                        .clip(RoundedCornerShape(innerTileRadius))
                        .background(palette.elevatedL2),
                    contentAlignment = Alignment.Center,
                ) {
                    CandyEmblem(kind = spec.emblem, size = KanaSpacing.section)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs),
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
            if (idx < ONBOARDING_FEATURES.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = KanaSpacing.hairlineEmblemInset),
                    thickness = KanaSpacing.hairline,
                    color = palette.divider,
                )
            }
        }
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
        modifier = modifier.staggeredSpringReveal(index = 3, key = "onboard_tracks"),
        header = "Choose starting track",
        footer = "Switch between Kana and JLPT N5 to N2 anytime without losing progress.",
        cornerRadius = KanaRadii.card,
    ) {
        tracks.forEachIndexed { idx, track ->
            val selected = track == selectedTrack
            val meta = trackByLevel[track.code]
            val title = if (track == StudyTrack.KANA) "Start with Kana" else "Jump to ${track.label}"
            val subtitle = if (track == StudyTrack.KANA) {
                "208 kana · 2-min speed check"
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
            val emblemKind = when (track) {
                StudyTrack.KANA -> CandyEmblemKind.LOOKALIKE_MIRROR
                StudyTrack.N5 -> CandyEmblemKind.KANJI_BLOCK
                StudyTrack.N4 -> CandyEmblemKind.GRAMMAR_BRIDGE
                StudyTrack.N3 -> CandyEmblemKind.TORII_GATE
                StudyTrack.N2 -> CandyEmblemKind.CROWN
            }

            InsetGroupedRow(
                title = title,
                subtitle = subtitle,
                showDivider = idx < tracks.lastIndex,
                dividerLeadingInset = KanaSpacing.hairlineTextInset,
                titleColor = if (selected) palette.brandInk else palette.inkPrimary,
                leading = {
                    CandyEmblem(kind = emblemKind, size = KanaSpacing.emblemInlineSize)
                },
                trailing = { SelectionCheckCircle(selected = selected) },
                onClick = { onSelectTrack(track) },
            )
        }
    }
}

@Composable
private fun SelectionCheckCircle(selected: Boolean) {
    val palette = KanaThemeTokens.palette
    val fill by animateColorAsState(
        targetValue = if (selected) palette.brandFill else Color.Transparent,
        animationSpec = tween(durationMillis = KanaMotion.CROSS_FADE_MS),
        label = "trackCheckFill",
    )
    val rim by animateColorAsState(
        targetValue = if (selected) palette.brandLip else palette.divider,
        animationSpec = tween(durationMillis = KanaMotion.CROSS_FADE_MS),
        label = "trackCheckRim",
    )

    Box(
        modifier = Modifier
            .size(KanaSpacing.iconStandard)
            .clip(CircleShape)
            .background(fill)
            .border(width = KanaSpacing.strokeDangerBanner, color = rim, shape = CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = KanaIcons.Check,
                contentDescription = "Selected",
                tint = palette.brandOnFill,
                modifier = Modifier.size(KanaSpacing.iconSm),
            )
        }
    }
}
