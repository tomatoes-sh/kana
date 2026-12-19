package app.kana.learn.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.AppUiState
import app.kana.learn.model.HomeUnitPreviewItem
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.components.StreakLanternBadge
import app.kana.learn.ui.glass.LiquidGlassHeaderPill
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenMaruFamily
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
    val activeTrack = StudyTrack.entries.firstOrNull { it.code == state.settings.activeTrack }
        ?: StudyTrack.KANA
    val totalDue = state.dueKanaCount + state.dueDeckCount

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HomeTopBar(
            trackShortLabel = if (activeTrack == StudyTrack.KANA) "Kana" else activeTrack.code,
            streakDays = state.settings.streakDays,
            unlockedBadgeCount = state.unlockedBadgeIds.size,
            onOpenTrackSwitcher = onOpenTrackSwitcher,
            onOpenCapsules = onOpenCapsules,
            onOpenSettings = onOpenSettings,
        )

        TodayUnitCard(
            todayUnit = todayUnit,
            hourOfDay = hourOfDay,
            onPlayAudio = onPlayAudio,
            onStartUnit = { onStartTodayUnit(todayUnit.unitId) },
            onTickHaptic = onTickHaptic,
        )

        DueReviewsStrip(
            dueKanaCount = state.dueKanaCount,
            dueDeckCount = state.dueDeckCount,
            totalDue = totalDue,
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

@Composable
private fun HomeTopBar(
    trackShortLabel: String,
    streakDays: Int,
    unlockedBadgeCount: Int,
    onOpenTrackSwitcher: () -> Unit,
    onOpenCapsules: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        LiquidGlassHeaderPill(
            onClick = onOpenTrackSwitcher,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(
                text = trackShortLabel,
                color = palette.inkPrimary,
                fontFamily = ZenMaruFamily,
                fontWeight = FontWeight.Black,
                fontSize = 14.5.sp,
            )
            Icon(
                imageVector = KanaIcons.ChevronDown,
                contentDescription = "Switch study track",
                tint = palette.inkSecondary,
                modifier = Modifier.size(16.dp),
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StreakLanternBadge(
                streakDays = streakDays,
                onClick = onOpenCapsules,
            )
            TopBarIconButton(
                icon = KanaIcons.Capsule,
                contentDescription = "Open capsule shelf",
                showDot = unlockedBadgeCount > 0,
                onClick = onOpenCapsules,
            )
            TopBarIconButton(
                icon = KanaIcons.Settings,
                contentDescription = "Open settings",
                showDot = false,
                onClick = onOpenSettings,
            )
        }
    }
}

@Composable
private fun TopBarIconButton(
    icon: ImageVector,
    contentDescription: String,
    showDot: Boolean,
    onClick: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(palette.studyPlate)
            .border(1.dp, palette.studyPlateBorder, CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = palette.inkPrimary,
            modifier = Modifier.size(20.dp),
        )
        if (showDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 10.dp, end = 10.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(palette.vermilion),
            )
        }
    }
}
