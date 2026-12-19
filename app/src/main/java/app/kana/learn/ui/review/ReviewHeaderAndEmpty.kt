package app.kana.learn.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.CardFlag
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.ReviewUiState
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.glass.LiquidGlassHeaderPill
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily

@Composable
internal fun ReviewStudioHeader(
    state: ReviewUiState,
    activeDeckTitle: String,
    slowMode: Boolean,
    onSelectDeck: (String) -> Unit,
    onOpenStats: () -> Unit,
    onUndo: () -> Unit,
    onToggleFurigana: () -> Unit,
    onToggleSlow: () -> Unit,
    onBuryCard: () -> Unit,
    onSuspendCard: () -> Unit,
    onSetFlag: (CardFlag) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val tnum = TextStyle(fontFeatureSettings = "tnum")
    var showDeckMenu by remember { mutableStateOf(false) }
    var showActionsMenu by remember { mutableStateOf(false) }
    val card = state.currentCard

    Row(
        modifier = Modifier.fillMaxWidth().height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box {
            LiquidGlassHeaderPill(
                onClick = { showDeckMenu = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    text = activeDeckTitle,
                    color = palette.inkPrimary,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (state.dueRemaining > 0) {
                    Text(
                        text = "${state.dueRemaining}",
                        color = palette.vermilion,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.5.sp,
                        style = tnum,
                    )
                }
                Icon(KanaIcons.ChevronDown, "Switch deck", tint = palette.inkSecondary, modifier = Modifier.size(16.dp))
            }

            DropdownMenu(
                expanded = showDeckMenu,
                onDismissRequest = { showDeckMenu = false },
                containerColor = palette.studyPlate,
            ) {
                state.decks.forEach { deck ->
                    val selected = deck.id == state.activeDeckId
                    DropdownMenuItem(
                        text = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = deck.title,
                                    color = if (selected) palette.vermilion else palette.inkPrimary,
                                    fontFamily = ZenMaruFamily,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 14.sp,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "${deck.dueCount} due",
                                    color = palette.inkMuted,
                                    fontFamily = ZenMaruFamily,
                                    fontSize = 12.sp,
                                    style = tnum,
                                )
                            }
                        },
                        onClick = {
                            showDeckMenu = false
                            onSelectDeck(deck.id)
                        },
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        HeaderIconAction(KanaIcons.ChartBars, "Review stats", true, onOpenStats)

        HeaderIconAction(KanaIcons.Undo, "Undo last grade", state.canUndo, onUndo)

        Box {
            HeaderIconAction(KanaIcons.More, "Card actions", card != null) { showActionsMenu = true }
            DropdownMenu(
                expanded = showActionsMenu,
                onDismissRequest = { showActionsMenu = false },
                containerColor = palette.studyPlate,
            ) {
                DropdownMenuItem(
                    text = { Text(if (state.showFurigana) "Hide furigana" else "Show furigana", color = palette.inkPrimary, fontFamily = ZenKakuFamily) },
                    onClick = { showActionsMenu = false; onToggleFurigana() },
                )
                DropdownMenuItem(
                    text = { Text(if (slowMode) "Normal speed (1.0x)" else "Slow audio (0.75x)", color = palette.inkPrimary, fontFamily = ZenKakuFamily) },
                    onClick = { showActionsMenu = false; onToggleSlow() },
                )
                HorizontalDivider(color = palette.divider)
                DropdownMenuItem(
                    text = { Text("Bury until tomorrow", color = palette.inkPrimary, fontFamily = ZenKakuFamily) },
                    onClick = { showActionsMenu = false; onBuryCard() },
                )
                DropdownMenuItem(
                    text = { Text("Suspend card", color = palette.vermilion, fontFamily = ZenKakuFamily) },
                    onClick = { showActionsMenu = false; onSuspendCard() },
                )
                HorizontalDivider(color = palette.divider)
                CardFlag.entries.forEach { flag ->
                    val active = card?.flag == flag.code
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(flagTintColor(flag, palette)))
                                Text(
                                    text = if (flag == CardFlag.NONE) "Clear flag" else "Flag ${flag.label}",
                                    color = if (active) palette.vermilion else palette.inkPrimary,
                                    fontFamily = ZenKakuFamily,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                )
                            }
                        },
                        onClick = { showActionsMenu = false; onSetFlag(flag) },
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderIconAction(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(palette.studyPlate)
            .border(1.dp, palette.studyPlateBorder, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) palette.inkPrimary else palette.inkMuted.copy(alpha = 0.4f),
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
internal fun ReviewEmptyState(
    onOpenPath: () -> Unit,
    onStartSpeedRound: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        StudyPlate(
            elevated = true,
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(22.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KanaAssetImage(
                    drawableName = KanaAssets.EMPTY_REVIEWS,
                    contentDescription = "Koko resting with cleared review queue",
                    contentScale = ContentScale.Crop,
                    cornerRadius = 18.dp,
                    fallbackLabel = "Koko sleeping",
                    modifier = Modifier.fillMaxWidth().height(176.dp),
                )
                Text("Nothing due", color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Black, fontSize = 21.sp)
                Text(
                    text = "All scheduled cards are caught up. Next reviews surface as memory fades.",
                    color = palette.inkSecondary,
                    fontFamily = ZenKakuFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center,
                )
                Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SpringKeycap(
                        onClick = onStartSpeedRound,
                        containerColor = palette.canvasAlt,
                        contentColor = palette.inkPrimary,
                        borderColor = palette.studyPlateBorder,
                        modifier = Modifier.weight(1f).height(50.dp),
                    ) {
                        Text("60s Sprint", color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    SpringKeycap(
                        onClick = onOpenPath,
                        containerColor = palette.vermilion,
                        contentColor = Color.White,
                        borderColor = palette.vermilion,
                        modifier = Modifier.weight(1f).height(50.dp),
                    ) {
                        Text("Open Path", color = Color.White, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}
