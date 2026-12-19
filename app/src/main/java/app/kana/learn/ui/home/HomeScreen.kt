package app.kana.learn.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.kana.learn.model.AppUiState
import app.kana.learn.model.HomeUnitPreviewItem
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.components.CollapsingLargeTitleHeader
import app.kana.learn.ui.components.DarumaEyeCanvas
import app.kana.learn.ui.components.RollingCounterText
import app.kana.learn.ui.glass.LiquidGlassHeaderPill
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import java.util.Calendar

data class HomeTodayUnitUi(
    val unitId: String,
    val unitNumber: Int,
    val title: String,
    val subtitle: String,
    val estimatedMinutes: Int,
    val completedUnitsInTrack: Int,
    val totalUnitsInTrack: Int,
    val previewItems: List<HomeUnitPreviewItem>,
)

@Composable
fun HomeScreen(
    state: AppUiState,
    todayUnit: HomeTodayUnitUi,
    onOpenTrackSwitcher: () -> Unit,
    onOpenCapsules: () -> Unit,
    onOpenSettings: () -> Unit,
    onStartTodayUnit: (String) -> Unit,
    onPlayAudio: (String) -> Unit,
    onOpenReview: () -> Unit,
    onOpenKanjiLibrary: () -> Unit,
    onOpenGrammarLibrary: () -> Unit,
    onStartSpeedRound: () -> Unit,
    onStartLeechDrill: () -> Unit,
    onTickHaptic: (() -> Unit)? = null,
    hourOfDay: Int = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) },
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val scrollState = rememberScrollState()
    val activeTrack = StudyTrack.entries.firstOrNull { it.code == state.settings.activeTrack }
        ?: StudyTrack.KANA
    val trackShortLabel = if (activeTrack == StudyTrack.KANA) "Kana" else activeTrack.code
    val trackEyes = state.settings.darumaEyesByTrack[activeTrack.code]
        ?: if (todayUnit.totalUnitsInTrack > 0 && todayUnit.completedUnitsInTrack >= todayUnit.totalUnitsInTrack) {
            2
        } else {
            1
        }

    Column(modifier = modifier.fillMaxSize()) {
        CollapsingLargeTitleHeader(
            title = "Today",
            scrollState = scrollState,
            includeStatusBarPadding = true,
            leadingAction = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LiquidGlassHeaderPill(
                        onClick = onOpenTrackSwitcher,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = trackShortLabel,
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

                    LiquidGlassHeaderPill(
                        onClick = onOpenCapsules,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        DarumaEyeCanvas(
                            eyesPainted = trackEyes,
                            size = 20.dp,
                            animateLatestEye = false,
                        )
                        RollingCounterText(
                            count = state.settings.streakDays,
                            color = palette.inkPrimary,
                            style = KanaType.footnote,
                        )
                    }
                }
            },
            trailingActions = {
                LiquidGlassHeaderPill(
                    onClick = onOpenCapsules,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Icon(
                        imageVector = KanaIcons.Capsule,
                        contentDescription = "Open keepsakes and Daruma shelf",
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                LiquidGlassHeaderPill(
                    onClick = onOpenSettings,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Icon(
                        imageVector = KanaIcons.Settings,
                        contentDescription = "Open settings",
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp)
                .padding(top = 0.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TodayUnitCard(
                todayUnit = todayUnit,
                hourOfDay = hourOfDay,
                onPlayAudio = onPlayAudio,
                onStartUnit = { onStartTodayUnit(todayUnit.unitId) },
                onTickHaptic = onTickHaptic,
            )

            AnkiQueueSummaryCard(
                reviewState = state.reviewState,
                onOpenReview = onOpenReview,
            )

            QuickPracticeShelf(
                leechCount = state.leechCharIds.size,
                onOpenKanjiLibrary = onOpenKanjiLibrary,
                onOpenGrammarLibrary = onOpenGrammarLibrary,
                onStartSpeedRound = onStartSpeedRound,
                onStartLeechDrill = onStartLeechDrill,
            )
        }
    }
}
