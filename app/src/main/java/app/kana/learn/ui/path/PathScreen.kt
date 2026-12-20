package app.kana.learn.ui.path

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import app.kana.learn.model.GateProgressStatus
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.WakeBars
import app.kana.learn.ui.glass.LiquidGlassHeaderPill
import app.kana.learn.ui.glass.ScrollEdge
import app.kana.learn.ui.glass.ScrollEdgeFadeApron
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.motion.RollingNumberText
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.tabular

enum class PathGateKind { KATAKANA, CROSS_SCRIPT }

data class PathUnitNodeUi(
    val id: String,
    val number: Int,
    val title: String,
    val focusLabel: String,
    val estimatedMinutes: Int,
    val completed: Boolean,
    val isActive: Boolean,
    val isLocked: Boolean,
    val lockedGate: PathGateKind? = null,
)

data class PathChapterUi(
    val id: String,
    val chapterIndex: Int,
    val title: String,
    val subtitle: String,
    val companionId: String,
    val companionName: String,
    val trailheadTip: String,
    val gateBeforeChapter: PathGateKind? = null,
    val units: List<PathUnitNodeUi>,
)

@Composable
fun PathScreen(
    activeTrack: StudyTrack,
    chapters: List<PathChapterUi>,
    completedUnitsInTrack: Int,
    totalUnitsInTrack: Int,
    gateStatus: GateProgressStatus,
    onOpenTrackSwitcher: () -> Unit,
    onStartUnit: (String) -> Unit,
    onStartKatakanaGate: () -> Unit,
    onStartDiagnosticSkipCheck: () -> Unit,
    onTickHaptic: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val density = LocalDensity.current
    val isAx = density.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    val listState = rememberLazyListState()
    var inspectGateKind by remember { mutableStateOf<PathGateKind?>(null) }
    var inspectChapterGuide by remember { mutableStateOf<PathChapterUi?>(null) }

    val trackLabel = if (activeTrack == StudyTrack.KANA) "Kana" else activeTrack.code
    val progress = if (totalUnitsInTrack > 0) completedUnitsInTrack.toFloat() / totalUnitsInTrack.toFloat() else 0f
    val unitsWord = if (totalUnitsInTrack == 1) "unit" else "units"

    val collapseThresholdPx = with(density) { KanaSpacing.minTouchTarget.toPx() }
    val collapseFraction by remember(listState, collapseThresholdPx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / collapseThresholdPx).coerceIn(0f, 1f)
        }
    }
    val inlineAlpha = ((collapseFraction - 0.35f) / 0.65f).coerceIn(0f, 1f)
    val largeAlpha = (1f - collapseFraction * 1.15f).coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(
                start = KanaSpacing.lg,
                end = KanaSpacing.lg,
                top = KanaSpacing.topHeaderClearance,
                bottom = KanaSpacing.navBottomClearance,
            ),
            verticalArrangement = Arrangement.Top,
        ) {
            item(key = "path_large_title") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = KanaSpacing.xxs, bottom = KanaSpacing.md)
                        .graphicsLayer { alpha = largeAlpha },
                    verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs),
                ) {
                    Text("Path", color = palette.inkPrimary, style = KanaType.largeTitle, modifier = Modifier.semantics { heading() })
                    Text("$completedUnitsInTrack of $totalUnitsInTrack $unitsWord", color = palette.inkSecondary, style = KanaType.subhead.tabular())
                }
            }

            item(key = "path_progress_summary") {
                StudyPlate(
                    modifier = Modifier.fillMaxWidth(),
                    elevated = false,
                    borderColor = Color.Transparent,
                    cornerRadius = KanaRadii.card,
                    contentPadding = PaddingValues(horizontal = KanaSpacing.lg, vertical = KanaSpacing.md),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
                        AdaptiveAccessibilityRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalSpacing = KanaSpacing.sm,
                            verticalSpacing = KanaSpacing.xxs,
                            leadingContent = { Text("Route covered", color = palette.inkSecondary, style = KanaType.footnote) },
                            trailingContent = {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
                                    RollingNumberText(completedUnitsInTrack, color = palette.inkPrimary, style = KanaType.footnote)
                                    Text(" of $totalUnitsInTrack $unitsWord", color = palette.inkSecondary, style = KanaType.footnote.tabular())
                                }
                            },
                        )
                        WakeBars(
                            progress = progress,
                            bars = totalUnitsInTrack.coerceIn(10, 38),
                            accentColor = palette.brandFill,
                            height = KanaSpacing.wakeBarHeightHome,
                            onTickHaptic = onTickHaptic,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(KanaSpacing.md))
            }

            chapters.forEachIndexed { chIdx, chapter ->
                if (chapter.gateBeforeChapter != null) {
                    item(key = "gate_${chapter.gateBeforeChapter.name}_${chapter.id}") {
                        if (chIdx > 0) Spacer(modifier = Modifier.height(KanaSpacing.md))
                        ToriiProgressionGateCard(
                            gateKind = chapter.gateBeforeChapter,
                            gateStatus = gateStatus,
                            revealIndex = chIdx,
                            onStartGate = {
                                if (chapter.gateBeforeChapter == PathGateKind.KATAKANA && gateStatus.canAttemptGateNow) {
                                    onStartKatakanaGate()
                                } else {
                                    inspectGateKind = chapter.gateBeforeChapter
                                }
                            },
                            onStartSkipCheck = onStartDiagnosticSkipCheck,
                        )
                        Spacer(modifier = Modifier.height(KanaSpacing.md))
                    }
                }

                item(key = "chapter_header_${chapter.id}") {
                    if (chIdx > 0 && chapter.gateBeforeChapter == null) Spacer(modifier = Modifier.height(KanaSpacing.xl))
                    ChapterTrailheadBanner(chapter = chapter, revealIndex = chIdx, onOpenGuide = { inspectChapterGuide = chapter })
                    Spacer(modifier = Modifier.height(KanaSpacing.sm))
                }

                itemsIndexed(items = chapter.units, key = { _, unit -> unit.id }) { unitIdx, unit ->
                    WindingTrailUnitRow(
                        unit = unit,
                        rowIndex = unitIdx,
                        isFirstInChapter = unitIdx == 0,
                        isLastInChapter = unitIdx == chapter.units.lastIndex,
                        onUnitClick = {
                            if (unit.isLocked && unit.lockedGate != null) inspectGateKind = unit.lockedGate
                            else onStartUnit(unit.id)
                        },
                    )
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)) {
            ScrollEdgeFadeApron(
                edge = ScrollEdge.Top,
                height = KanaSpacing.topScrollApron,
                modifier = Modifier.graphicsLayer { alpha = collapseFraction },
            )
            Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = KanaSpacing.topHeaderBarHeight)
                        .padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.xs),
                ) {
                    if (inlineAlpha > 0.01f) {
                        Text(
                            text = "Path",
                            color = palette.inkPrimary,
                            style = KanaType.headline,
                            maxLines = if (isAx) Int.MAX_VALUE else 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .graphicsLayer {
                                    alpha = inlineAlpha
                                    if (!reduceMotion) translationY = (1f - inlineAlpha) * with(density) { KanaSpacing.xs.toPx() }
                                }
                                .semantics { heading() },
                        )
                    }
                    LiquidGlassHeaderPill(
                        onClick = onOpenTrackSwitcher,
                        contentPadding = PaddingValues(horizontal = KanaSpacing.md, vertical = KanaSpacing.smPlus),
                        modifier = Modifier.align(Alignment.CenterEnd),
                    ) {
                        Text(
                            text = trackLabel,
                            color = palette.inkPrimary,
                            style = KanaType.subhead.copy(fontWeight = FontWeight.Bold),
                            maxLines = if (isAx) Int.MAX_VALUE else 1,
                        )
                        Icon(
                            imageVector = KanaIcons.ChevronDown,
                            contentDescription = "Switch study track",
                            tint = palette.inkSecondary,
                            modifier = Modifier.size(KanaSpacing.iconSm),
                        )
                    }
                }
                if (inlineAlpha > 0.2f) {
                    HorizontalDivider(
                        thickness = KanaSpacing.hairline,
                        color = palette.divider.copy(alpha = inlineAlpha * KanaAlphas.dividerScrollFactor),
                    )
                }
            }
        }

        ScrollEdgeFadeApron(
            edge = ScrollEdge.Bottom,
            height = KanaSpacing.castAvatarCard,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }

    inspectGateKind?.let { kind ->
        ToriiGateDetailSheet(
            gateKind = kind,
            gateStatus = gateStatus,
            onStartGate = { inspectGateKind = null; onStartKatakanaGate() },
            onStartSkipCheck = { inspectGateKind = null; onStartDiagnosticSkipCheck() },
            onDismiss = { inspectGateKind = null },
        )
    }

    inspectChapterGuide?.let { chapter ->
        ChapterGuideSheet(
            chapter = chapter,
            onStartUnit = { unitId -> inspectChapterGuide = null; onStartUnit(unitId) },
            onInspectGate = { gate -> inspectChapterGuide = null; inspectGateKind = gate },
            onDismiss = { inspectChapterGuide = null },
        )
    }
}
