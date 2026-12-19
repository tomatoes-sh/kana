package app.kana.learn.ui.home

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.kana.learn.model.AppUiState
import app.kana.learn.model.HomeUnitPreviewItem
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.components.DarumaEyeCanvas
import app.kana.learn.ui.glass.LiquidGlassHeaderPill
import app.kana.learn.ui.glass.ScrollEdge
import app.kana.learn.ui.glass.ScrollEdgeFadeApron
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.RollingNumberText
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalReduceMotion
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
    onOpenCoreDeck: () -> Unit = onOpenReview,
    onTickHaptic: (() -> Unit)? = null,
    hourOfDay: Int = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) },
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val density = LocalDensity.current
    val scrollState = rememberScrollState()
    val activeTrack = StudyTrack.fromCode(state.settings.activeTrack)
    val trackShortLabel = if (activeTrack == StudyTrack.KANA) "Kana" else activeTrack.code
    val trackEyes = state.settings.darumaEyesByTrack[activeTrack.code]
        ?: if (todayUnit.totalUnitsInTrack > 0 && todayUnit.completedUnitsInTrack >= todayUnit.totalUnitsInTrack) 2 else 1

    val collapseThresholdPx = with(density) { 44.dp.toPx() }
    val collapseFraction by remember(scrollState, collapseThresholdPx) {
        derivedStateOf { (scrollState.value / collapseThresholdPx).coerceIn(0f, 1f) }
    }
    val inlineAlpha = ((collapseFraction - 0.35f) / 0.65f).coerceIn(0f, 1f)
    val largeAlpha = (1f - collapseFraction * 1.15f).coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxSize()) {
        // Content scrolls edge-to-edge under floating top chrome with zero layout feedback jitter
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 60.dp, bottom = 124.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Today",
                color = palette.inkPrimary,
                style = KanaType.largeTitle,
                modifier = Modifier
                    .padding(top = 2.dp, bottom = 2.dp)
                    .graphicsLayer { alpha = largeAlpha }
                    .semantics { heading() },
            )

            TodayUnitCard(
                todayUnit = todayUnit,
                activeTrack = activeTrack,
                activeCompanion = state.settings.activeCompanion,
                hourOfDay = hourOfDay,
                onPlayAudio = onPlayAudio,
                onStartUnit = { onStartTodayUnit(todayUnit.unitId) },
                onTickHaptic = onTickHaptic,
            )

            AnkiQueueSummaryCard(
                reviewState = state.reviewState,
                onOpenReview = onOpenReview,
                onOpenCoreDeck = onOpenCoreDeck,
            )

            QuickPracticeShelf(
                leechCount = state.leechCharIds.size,
                onOpenKanjiLibrary = onOpenKanjiLibrary,
                onOpenGrammarLibrary = onOpenGrammarLibrary,
                onStartSpeedRound = onStartSpeedRound,
                onStartLeechDrill = onStartLeechDrill,
            )
        }

        // Pinned top bar strictly below statusBarsPadding() over ScrollEdgeFadeApron(Top)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
        ) {
            ScrollEdgeFadeApron(
                edge = ScrollEdge.Top,
                height = 116.dp,
                modifier = Modifier.graphicsLayer { alpha = collapseFraction },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    LiquidGlassHeaderPill(
                        onClick = onOpenTrackSwitcher,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.align(Alignment.CenterStart),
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

                    if (inlineAlpha > 0.01f) {
                        Text(
                            text = "Today",
                            color = palette.inkPrimary,
                            style = KanaType.headline,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .graphicsLayer {
                                    alpha = inlineAlpha
                                    if (!reduceMotion) {
                                        translationY = (1f - inlineAlpha) * with(density) { 5.dp.toPx() }
                                    }
                                }
                                .semantics { heading() },
                        )
                    }

                    Row(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LiquidGlassHeaderPill(
                            onClick = onOpenCapsules,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = KanaIcons.Flame,
                                contentDescription = "Study streak and keepsakes",
                                tint = if (state.settings.streakDays > 0) palette.vermilion else palette.inkSecondary,
                                modifier = Modifier.size(17.dp),
                            )
                            RollingNumberText(
                                value = state.settings.streakDays,
                                color = palette.inkPrimary,
                                style = KanaType.footnote,
                            )
                            Icon(
                                imageVector = KanaIcons.Capsule,
                                contentDescription = null,
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(15.dp),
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
                    }
                }

                if (inlineAlpha > 0.2f) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = palette.divider.copy(alpha = inlineAlpha * 0.7f),
                    )
                } else {
                    Spacer(modifier = Modifier.height(0.5.dp))
                }
            }
        }
    }
}
