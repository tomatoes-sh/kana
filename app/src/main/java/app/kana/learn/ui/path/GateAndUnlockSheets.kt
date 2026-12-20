package app.kana.learn.ui.path

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.kana.learn.model.GateProgressStatus
import app.kana.learn.model.KanaAssets
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.InsetGroupedRow
import app.kana.learn.ui.components.InsetGroupedSection
import app.kana.learn.ui.components.IosSheetGrabber
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.components.ToriiGateBadge
import app.kana.learn.ui.components.WakeBars
import app.kana.learn.ui.lottie.CastReaction
import app.kana.learn.ui.lottie.CastStageView
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.tabular

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToriiGateDetailSheet(
    gateKind: PathGateKind,
    gateStatus: GateProgressStatus,
    onStartGate: () -> Unit,
    onStartSkipCheck: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isKatakana = gateKind == PathGateKind.KATAKANA
    val unlocked = if (isKatakana) gateStatus.katakanaUnlocked else gateStatus.crossScriptUnlocked
    val readyRatio = (gateStatus.hiraganaReadyCount.toFloat() / gateStatus.hiraganaTotalRequired.coerceAtLeast(1)).coerceIn(0f, 1f)
    val canStart = isKatakana && gateStatus.canAttemptGateNow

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
                .padding(bottom = KanaSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
        ) {
            AdaptiveAccessibilityRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalSpacing = KanaSpacing.md,
                verticalSpacing = KanaSpacing.sm,
                leadingContent = {
                    Text(
                        text = if (isKatakana) "Katakana Torii gate" else "Cross-script Torii gate",
                        color = palette.inkPrimary,
                        style = KanaType.title2,
                        modifier = Modifier.semantics { heading() },
                    )
                },
                trailingContent = { ToriiGateBadge(unlocked = unlocked, label = if (unlocked) "Open" else "Locked") },
            )
            StudyPlate(
                elevated = false,
                borderColor = Color.Transparent,
                cornerRadius = KanaRadii.card,
                contentPadding = PaddingValues(KanaSpacing.lg),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus)) {
                    Text(
                        text = if (isKatakana) {
                            "${gateStatus.hiraganaReadyCount} of ${gateStatus.hiraganaTotalRequired} Hiragana at L4+"
                        } else {
                            "Requires Katakana open and mastered at L4+"
                        },
                        color = palette.inkPrimary,
                        style = KanaType.headline.tabular(),
                    )
                    if (isKatakana) {
                        WakeBars(
                            progress = readyRatio,
                            bars = 24,
                            accentColor = palette.brandFill,
                            height = KanaSpacing.wakeBarHeightHome,
                        )
                    }
                    Text(
                        text = "Gate rules: shuffled check across all 71 base and voiced glyphs, 95% accuracy or higher, median speed under 3.0s.",
                        color = palette.inkSecondary,
                        style = KanaType.subhead.tabular(),
                    )
                }
            }
            TactileBevelTextButton(
                text = "Start Katakana gate",
                onClick = onStartGate,
                tone = if (canStart) KanaButtonTone.BRAND_YUZU else KanaButtonTone.SURFACE_ELEVATED,
                enabled = canStart,
                modifier = Modifier.fillMaxWidth(),
            )
            TactileBevelTextButton(
                text = "Run skip check",
                onClick = onStartSkipCheck,
                tone = KanaButtonTone.SURFACE_NEUTRAL,
                lipDepth = KanaSpacing.bevelLipKeycap,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChapterGuideSheet(
    chapter: PathChapterUi,
    onStartUnit: (String) -> Unit,
    onInspectGate: (PathGateKind) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val member = chapterCastMemberFor(chapter.chapterIndex, chapter.companionId)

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
                .padding(bottom = KanaSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md),
            ) {
                ChapterCandyBadge(chapterIndex = chapter.chapterIndex, cornerRadius = KanaRadii.control)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
                    Text("Chapter ${chapter.chapterIndex} guide", color = palette.brandInk, style = KanaType.footnote.tabular())
                    Text(chapter.title, color = palette.inkPrimary, style = KanaType.title2, modifier = Modifier.semantics { heading() })
                }
                CastStageView(
                    member = member,
                    reaction = CastReaction.CELEBRATE,
                    modifier = Modifier.size(KanaSpacing.castAvatarCompact),
                    contentDescription = "${member.displayName} guide",
                )
            }
            StudyPlate(
                elevated = false,
                borderColor = Color.Transparent,
                cornerRadius = KanaRadii.card,
                contentPadding = PaddingValues(KanaSpacing.lg),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
                    Text("Study tip", color = palette.inkPrimary, style = KanaType.headline)
                    Text(chapter.trailheadTip, color = palette.inkSecondary, style = KanaType.subhead)
                }
            }
            InsetGroupedSection(header = "Units in this chapter", cornerRadius = KanaRadii.card) {
                chapter.units.forEachIndexed { idx, u ->
                    InsetGroupedRow(
                        title = "Unit ${u.number} · ${u.title}",
                        subtitle = "${u.focusLabel} · ${u.estimatedMinutes} min",
                        titleColor = if (u.isLocked) palette.inkMuted else palette.inkPrimary,
                        showChevron = !u.isLocked,
                        showDivider = idx < chapter.units.lastIndex,
                        trailing = if (u.completed) ({ Text("Done", color = palette.matcha, style = KanaType.footnote) }) else null,
                        onClick = {
                            if (u.isLocked && u.lockedGate != null) onInspectGate(u.lockedGate)
                            else onStartUnit(u.id)
                        },
                    )
                }
            }
        }
    }
}
