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
import app.kana.learn.engine.DailyFocusPlan
import app.kana.learn.engine.FocusAction
import app.kana.learn.model.AppUiState
import app.kana.learn.model.HomeUnitPreviewItem
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.glass.LiquidGlassHeaderPill
import app.kana.learn.ui.glass.ScrollEdge
import app.kana.learn.ui.glass.ScrollEdgeFadeApron
import app.kana.learn.ui.icons.CandyEmblem
import app.kana.learn.ui.icons.CandyEmblemKind
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.motion.RollingNumberText
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaSpacing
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
    onOpenCoreDeck: () -> Unit = onOpenReview,
    onTickHaptic: (() -> Unit)? = null,
    hourOfDay: Int = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) },
    focusPlan: DailyFocusPlan? = null,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val density = LocalDensity.current
    val scrollState = rememberScrollState()
    val activeTrack = StudyTrack.fromCode(state.settings.activeTrack)
    val trackShortLabel = if (activeTrack == StudyTrack.KANA) "Kana" else activeTrack.code

    val collapseThresholdPx = with(density) { KanaSpacing.emblemTileSize.toPx() }
    val collapseFraction by remember(scrollState, collapseThresholdPx) {
        derivedStateOf { (scrollState.value / collapseThresholdPx).coerceIn(0f, 1f) }
    }
    val inlineAlpha = ((collapseFraction - 0.35f) / 0.65f).coerceIn(0f, 1f)
    val largeAlpha = (1f - collapseFraction * 1.15f).coerceIn(0f, 1f)
    val inlineLiftPx = with(density) { KanaSpacing.navInsetPad.toPx() }

    val onPrimaryFocusClick: () -> Unit = {
        when (focusPlan?.action) {
            FocusAction.REVIEW_FIRST -> onOpenReview()
            FocusAction.TAME_LEECH -> onStartLeechDrill()
            else -> onStartTodayUnit(todayUnit.unitId)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .statusBarsPadding()
                .padding(horizontal = KanaSpacing.lg)
                .padding(top = KanaSpacing.topHeaderClearance, bottom = KanaSpacing.navBottomClearance),
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
        ) {
            Text(
                text = "Today",
                color = palette.inkPrimary,
                style = KanaType.largeTitle,
                modifier = Modifier
                    .padding(vertical = KanaSpacing.xxs)
                    .graphicsLayer { alpha = largeAlpha }
                    .semantics { heading() },
            )

            TodayUnitCard(
                todayUnit = todayUnit,
                activeCompanion = focusPlan?.speakerId ?: state.settings.activeCompanion,
                hourOfDay = hourOfDay,
                focusPlan = focusPlan,
                onPlayAudio = onPlayAudio,
                onPrimaryAction = onPrimaryFocusClick,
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

        // Floating top bar below statusBarsPadding() over top scroll-edge apron
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
        ) {
            ScrollEdgeFadeApron(
                edge = ScrollEdge.Top,
                height = KanaSpacing.topScrollApron,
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
                        .defaultMinSize(minHeight = KanaSpacing.topHeaderBarHeight)
                        .padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.xs),
                ) {
                    LiquidGlassHeaderPill(
                        onClick = onOpenTrackSwitcher,
                        contentPadding = PaddingValues(horizontal = KanaSpacing.md, vertical = KanaSpacing.smPlus),
                        modifier = Modifier.align(Alignment.CenterStart),
                    ) {
                        Text(
                            text = trackShortLabel,
                            color = palette.inkPrimary,
                            style = KanaType.headline,
                            maxLines = 1,
                        )
                        Icon(
                            imageVector = KanaIcons.ChevronDown,
                            contentDescription = "Switch study track",
                            tint = palette.inkSecondary,
                            modifier = Modifier.size(KanaSpacing.iconSm),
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
                                    if (!reduceMotion) translationY = (1f - inlineAlpha) * inlineLiftPx
                                }
                                .semantics { heading() },
                        )
                    }

                    Row(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
                    ) {
                        LiquidGlassHeaderPill(
                            onClick = onOpenCapsules,
                            contentPadding = PaddingValues(horizontal = KanaSpacing.md, vertical = KanaSpacing.sm),
                        ) {
                            CandyEmblem(
                                kind = CandyEmblemKind.FLAME,
                                size = KanaSpacing.inlineIconSize,
                                contentDescription = "Study streak and keepsakes",
                            )
                            RollingNumberText(
                                value = state.settings.streakDays,
                                color = palette.inkPrimary,
                                style = KanaType.footnote.copy(fontWeight = FontWeight.Bold),
                            )
                            CandyEmblem(
                                kind = CandyEmblemKind.CHEST,
                                size = KanaSpacing.iconSm,
                            )
                        }
                        LiquidGlassHeaderPill(
                            onClick = onOpenSettings,
                            contentPadding = PaddingValues(KanaSpacing.none),
                        ) {
                            Icon(
                                imageVector = KanaIcons.Settings,
                                contentDescription = "Open settings",
                                tint = palette.inkPrimary,
                                modifier = Modifier.size(KanaSpacing.inlineIconSize),
                            )
                        }
                    }
                }

                if (inlineAlpha > 0.2f) {
                    HorizontalDivider(
                        thickness = KanaSpacing.hairline,
                        color = palette.divider.copy(alpha = inlineAlpha * KanaAlphas.dividerScrollFactor),
                    )
                } else {
                    Spacer(modifier = Modifier.height(KanaSpacing.hairline))
                }
            }
        }
    }
}
