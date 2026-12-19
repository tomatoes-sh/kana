package app.kana.learn.ui.path

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.kana.learn.model.GateProgressStatus
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.CollapsingLargeTitleHeader
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.WakeBars
import app.kana.learn.ui.glass.LiquidGlassHeaderPill
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.tabular

enum class PathGateKind {
    KATAKANA,
    CROSS_SCRIPT,
}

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
    val listState = rememberLazyListState()
    var inspectGateKind by remember { mutableStateOf<PathGateKind?>(null) }
    val trackLabel = if (activeTrack == StudyTrack.KANA) "Kana" else activeTrack.code
    val progress = if (totalUnitsInTrack > 0) {
        completedUnitsInTrack.toFloat() / totalUnitsInTrack.toFloat()
    } else {
        0f
    }

    Column(modifier = modifier.fillMaxSize()) {
        CollapsingLargeTitleHeader(
            title = "Path",
            subtitle = "$completedUnitsInTrack of $totalUnitsInTrack units",
            listState = listState,
            includeStatusBarPadding = true,
            trailingActions = {
                LiquidGlassHeaderPill(
                    onClick = onOpenTrackSwitcher,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = trackLabel,
                        color = palette.inkPrimary,
                        style = KanaType.subhead.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = KanaIcons.ChevronDown,
                        contentDescription = "Switch study track",
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                }
            },
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 124.dp),
            verticalArrangement = Arrangement.Top,
        ) {
            item(key = "path_progress_summary") {
                StudyPlate(
                    modifier = Modifier.fillMaxWidth(),
                    elevated = false,
                    borderColor = Color.Transparent,
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AdaptiveAccessibilityRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalSpacing = 8.dp,
                            verticalSpacing = 2.dp,
                            leadingContent = {
                                Text(
                                    text = "Route covered",
                                    color = palette.inkSecondary,
                                    style = KanaType.footnote,
                                )
                            },
                            trailingContent = {
                                Text(
                                    text = "$completedUnitsInTrack of $totalUnitsInTrack units",
                                    color = palette.inkPrimary,
                                    style = KanaType.footnote.tabular(),
                                )
                            },
                        )
                        WakeBars(
                            progress = progress,
                            bars = totalUnitsInTrack.coerceIn(10, 38),
                            height = 18.dp,
                            onTickHaptic = onTickHaptic,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            chapters.forEachIndexed { chIdx, chapter ->
                if (chapter.gateBeforeChapter != null) {
                    item(key = "gate_${chapter.gateBeforeChapter.name}_${chapter.id}") {
                        if (chIdx > 0) Spacer(modifier = Modifier.height(14.dp))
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
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }

                item(key = "chapter_header_${chapter.id}") {
                    if (chIdx > 0 && chapter.gateBeforeChapter == null) {
                        Spacer(modifier = Modifier.height(18.dp))
                    }
                    ChapterTrailheadBanner(
                        chapter = chapter,
                        revealIndex = chIdx,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                itemsIndexed(
                    items = chapter.units,
                    key = { _, unit -> unit.id },
                ) { unitIdx, unit ->
                    WindingTrailUnitRow(
                        unit = unit,
                        rowIndex = unitIdx,
                        isFirstInChapter = unitIdx == 0,
                        isLastInChapter = unitIdx == chapter.units.lastIndex,
                        onUnitClick = {
                            if (unit.isLocked && unit.lockedGate != null) {
                                inspectGateKind = unit.lockedGate
                            } else {
                                onStartUnit(unit.id)
                            }
                        },
                    )
                }
            }
        }
    }

    inspectGateKind?.let { kind ->
        ToriiGateDetailSheet(
            gateKind = kind,
            gateStatus = gateStatus,
            onStartGate = {
                inspectGateKind = null
                onStartKatakanaGate()
            },
            onStartSkipCheck = {
                inspectGateKind = null
                onStartDiagnosticSkipCheck()
            },
            onDismiss = { inspectGateKind = null },
        )
    }
}
