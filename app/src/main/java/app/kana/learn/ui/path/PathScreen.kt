package app.kana.learn.ui.path

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.GateProgressStatus
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.components.WakeBars
import app.kana.learn.ui.glass.LiquidGlassHeaderPill
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenMaruFamily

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
    var inspectGateKind by remember { mutableStateOf<PathGateKind?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        // Compact sticky Route Covered summary header (no duplicated giant hero)
        RouteCoveredHeader(
            trackLabel = if (activeTrack == StudyTrack.KANA) "Kana" else activeTrack.code,
            completedUnits = completedUnitsInTrack,
            totalUnits = totalUnitsInTrack,
            onOpenTrackSwitcher = onOpenTrackSwitcher,
            onTickHaptic = onTickHaptic,
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp),
            verticalArrangement = Arrangement.Top,
        ) {
            chapters.forEachIndexed { chIdx, chapter ->
                if (chapter.gateBeforeChapter != null) {
                    item(key = "gate_${chapter.gateBeforeChapter.name}_${chapter.id}") {
                        if (chIdx > 0) Spacer(modifier = Modifier.height(12.dp))
                        ToriiProgressionGateCard(
                            gateKind = chapter.gateBeforeChapter,
                            gateStatus = gateStatus,
                            onStartGate = {
                                if (chapter.gateBeforeChapter == PathGateKind.KATAKANA && gateStatus.canAttemptGateNow) {
                                    onStartKatakanaGate()
                                } else {
                                    inspectGateKind = chapter.gateBeforeChapter
                                }
                            },
                            onStartSkipCheck = onStartDiagnosticSkipCheck,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }

                item(key = "chapter_header_${chapter.id}") {
                    if (chIdx > 0 && chapter.gateBeforeChapter == null) Spacer(modifier = Modifier.height(14.dp))
                    ChapterTrailheadBanner(chapter = chapter)
                    Spacer(modifier = Modifier.height(6.dp))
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

@Composable
private fun RouteCoveredHeader(
    trackLabel: String,
    completedUnits: Int,
    totalUnits: Int,
    onOpenTrackSwitcher: () -> Unit,
    onTickHaptic: (() -> Unit)?,
) {
    val palette = KanaThemeTokens.palette
    val progress = if (totalUnits > 0) completedUnits.toFloat() / totalUnits.toFloat() else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.canvas)
            .border(width = 1.dp, color = palette.divider)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "Route covered",
                    color = palette.inkPrimary,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                )
                Text(
                    text = "$completedUnits of $totalUnits units stamped",
                    color = palette.inkSecondary,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
            LiquidGlassHeaderPill(
                onClick = onOpenTrackSwitcher,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    text = trackLabel,
                    color = palette.inkPrimary,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                )
                Icon(
                    imageVector = KanaIcons.ChevronDown,
                    contentDescription = "Switch route track",
                    tint = palette.inkSecondary,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
        WakeBars(
            progress = progress,
            bars = totalUnits.coerceIn(10, 38),
            height = 16.dp,
            onTickHaptic = onTickHaptic,
        )
    }
}
