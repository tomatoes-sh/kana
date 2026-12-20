package app.kana.learn.ui.review

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import app.kana.learn.model.CardFlag
import app.kana.learn.model.ReviewUiState
import app.kana.learn.ui.components.KanaSprings
import app.kana.learn.ui.glass.LiquidGlassHeaderPill
import app.kana.learn.ui.icons.CandyEmblem
import app.kana.learn.ui.icons.CandyEmblemKind
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.KanaLottieAssets
import app.kana.learn.ui.lottie.MicroBurstLottieOverlay
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.motion.RollingNumberText
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaMotion
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.tabular

@Composable
internal fun ReviewStudioHeader(
    state: ReviewUiState,
    activeDeckTitle: String,
    slowMode: Boolean,
    reviewCombo: Int,
    streakBurstTrigger: Int,
    onOpenDeckPicker: () -> Unit,
    onOpenStats: () -> Unit,
    onUndo: () -> Unit,
    onToggleFurigana: () -> Unit,
    onToggleSlow: () -> Unit,
    onBuryCard: () -> Unit,
    onSuspendCard: () -> Unit,
    onSetFlag: (CardFlag) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    var showActionsMenu by remember { mutableStateOf(false) }
    val card = state.currentCard
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold

    Row(
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = KanaSpacing.minTouchTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            LiquidGlassHeaderPill(
                onClick = onOpenDeckPicker,
                contentPadding = PaddingValues(horizontal = KanaSpacing.md, vertical = KanaSpacing.sm),
            ) {
                Text(
                    text = activeDeckTitle,
                    color = palette.inkPrimary,
                    style = KanaType.subhead.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold),
                    maxLines = if (isAx) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Icon(KanaIcons.ChevronDown, "Switch deck", tint = palette.inkSecondary, modifier = Modifier.size(KanaSpacing.iconSm))
            }
        }

        if (reviewCombo >= 2 && card != null) {
            Box(contentAlignment = Alignment.Center) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (reviewCombo >= 5) palette.brandSoft else palette.elevatedL2)
                        .padding(horizontal = KanaSpacing.smPlus, vertical = KanaSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
                ) {
                    CandyEmblem(kind = CandyEmblemKind.FLAME, size = KanaSpacing.iconSm)
                    Text(
                        text = "${reviewCombo}x",
                        color = if (reviewCombo >= 5) palette.brandInk else palette.inkPrimary,
                        style = KanaType.footnote.copy(fontWeight = FontWeight.Bold).tabular(),
                    )
                }
                MicroBurstLottieOverlay(
                    assetName = KanaLottieAssets.STREAK_HALO_BURST,
                    triggerKey = streakBurstTrigger,
                    durationMs = KanaMotion.BURST_STREAK_MS,
                    modifier = Modifier.size(KanaSpacing.burstStreakSize),
                )
            }
        }

        HeaderIconAction(KanaIcons.ChartBars, "Review stats", true, onOpenStats)
        HeaderIconAction(KanaIcons.Undo, "Undo last grade", state.canUndo, onUndo)

        Box {
            HeaderIconAction(KanaIcons.More, "Card actions", card != null) { showActionsMenu = true }
            DropdownMenu(expanded = showActionsMenu, onDismissRequest = { showActionsMenu = false }, containerColor = palette.studyPlateElevated) {
                DropdownMenuItem(
                    text = { Text(if (state.showFurigana) "Hide furigana" else "Show furigana", color = palette.inkPrimary, style = KanaType.subhead) },
                    onClick = { showActionsMenu = false; onToggleFurigana() },
                )
                DropdownMenuItem(
                    text = { Text(if (slowMode) "Normal speed (1.0x)" else "Slow audio (0.75x)", color = palette.inkPrimary, style = KanaType.subhead) },
                    onClick = { showActionsMenu = false; onToggleSlow() },
                )
                HorizontalDivider(thickness = KanaSpacing.hairline, color = palette.divider)
                CardFlag.entries.forEach { flag ->
                    val active = card?.flag == flag.code
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm)) {
                                Box(Modifier.size(KanaSpacing.smPlus).clip(CircleShape).background(flagTintColor(flag, palette)))
                                Text(
                                    text = if (flag == CardFlag.NONE) "Clear flag" else "Flag ${flag.label}",
                                    color = if (active) palette.brandInk else palette.inkPrimary,
                                    style = KanaType.subhead.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Normal),
                                )
                            }
                        },
                        onClick = { showActionsMenu = false; onSetFlag(flag) },
                    )
                }
                HorizontalDivider(thickness = KanaSpacing.hairline, color = palette.divider)
                DropdownMenuItem(
                    text = { Text("Bury until tomorrow", color = palette.inkPrimary, style = KanaType.subhead) },
                    onClick = { showActionsMenu = false; onBuryCard() },
                )
                HorizontalDivider(Modifier.padding(top = KanaSpacing.xs), thickness = KanaSpacing.hairline, color = palette.divider)
                DropdownMenuItem(
                    text = { Text("Suspend card", color = palette.ankiLearnRed, style = KanaType.subhead.copy(fontWeight = FontWeight.Bold)) },
                    onClick = { showActionsMenu = false; onSuspendCard() },
                )
            }
        }
    }
}

@Composable
internal fun AnkiThreeCounterStrip(
    newCount: Int,
    learningCount: Int,
    reviewCount: Int,
    activeBucket: String,
    onOpenGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val guideInt = remember { MutableInteractionSource() }
    val guidePressed by guideInt.collectIsPressedAsState()
    val chipRadius = KanaRadii.concentric(KanaRadii.keycap, KanaSpacing.xs)

    Row(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(KanaRadii.keycap)).background(palette.studyPlate).padding(KanaSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
    ) {
        AnkiBucketChip("New", newCount, palette.ankiNewBlue, palette.ankiNewBlueSoft, activeBucket == "new", chipRadius, Modifier.weight(1f))
        AnkiBucketChip("Learn", learningCount, palette.ankiLearnRed, palette.ankiLearnRedSoft, activeBucket == "learning", chipRadius, Modifier.weight(1f))
        AnkiBucketChip("Due", reviewCount, palette.ankiReviewGreen, palette.ankiReviewGreenSoft, activeBucket == "review", chipRadius, Modifier.weight(1f))
        Box(
            modifier = Modifier
                .size(KanaSpacing.minTouchTarget)
                .iosPressScale(pressed = guidePressed)
                .clip(CircleShape)
                .background(palette.canvasAlt)
                .clickable(interactionSource = guideInt, indication = null, role = Role.Button, onClick = onOpenGuide)
                .semantics { contentDescription = "How Anki scheduling works" },
            contentAlignment = Alignment.Center,
        ) {
            Text("?", color = palette.inkSecondary, style = KanaType.headline)
        }
    }
}

@Composable
private fun AnkiBucketChip(
    label: String,
    count: Int,
    accentColor: Color,
    softColor: Color,
    active: Boolean,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    val pillBg by animateColorAsState(if (active) softColor else Color.Transparent, KanaSprings.snappyOrFade(reduceMotion), label = "bucketBg")
    val underlineW by animateDpAsState(if (active) KanaSpacing.bucketUnderlineWidth else KanaSpacing.none, KanaSprings.snappyOrFade(reduceMotion), label = "bucketLine")

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(pillBg)
            .padding(horizontal = KanaSpacing.xs, vertical = KanaSpacing.xs)
            .semantics { contentDescription = "$label queue: $count" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
            Text(label, color = if (active) accentColor else palette.inkSecondary, style = KanaType.caption1.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium), maxLines = if (isAx) Int.MAX_VALUE else 1)
            RollingNumberText(value = count, color = accentColor, style = KanaType.subhead.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold))
        }
        Box(Modifier.width(underlineW).height(KanaSpacing.bucketUnderlineHeight).clip(CircleShape).background(accentColor))
    }
}

@Composable
private fun HeaderIconAction(icon: ImageVector, contentDescription: String, enabled: Boolean, onClick: () -> Unit) {
    val palette = KanaThemeTokens.palette
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = Modifier
            .size(KanaSpacing.minTouchTarget)
            .iosPressScale(pressed = pressed && enabled)
            .clip(CircleShape)
            .background(palette.studyPlate)
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = if (enabled) palette.inkPrimary else palette.inkMuted.copy(alpha = KanaAlphas.disabledFill), modifier = Modifier.size(KanaSpacing.inlineIconSize))
    }
}
