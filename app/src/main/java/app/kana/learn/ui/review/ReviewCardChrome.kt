package app.kana.learn.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import app.kana.learn.model.CardFlag
import app.kana.learn.model.SrsCard
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.CastMember
import app.kana.learn.ui.lottie.CastReaction
import app.kana.learn.ui.lottie.CastStageView
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaPalette
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.tabular

internal data class CardFaceChrome(
    val card: SrsCard,
    val plainFront: String,
    val isRecall: Boolean,
    val glyphFont: FontFamily,
    val flag: CardFlag,
    val stageBadge: String,
    val badgeBg: Color,
    val badgeFg: Color,
    val audioPillLabel: String,
    val slowMode: Boolean,
    val castReaction: CastReaction,
    val castReactionKey: Int,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CardTopChrome(chrome: CardFaceChrome, palette: KanaPalette, showCastCompanion: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = KanaSpacing.lg, end = KanaSpacing.lg, top = KanaSpacing.md),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        FlowRow(
            modifier = Modifier.weight(1f).padding(end = KanaSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
        ) {
            if (chrome.stageBadge.isNotBlank()) MetaPill(chrome.stageBadge, chrome.badgeBg, chrome.badgeFg)
            MetaPill(
                text = if (chrome.isRecall) "Recall · EN to JP" else "Recognition · JP to EN",
                bg = if (chrome.isRecall) palette.indigoSoft else palette.canvasAlt,
                fg = if (chrome.isRecall) palette.indigo else palette.inkSecondary,
            )
            if (chrome.card.isLeech) MetaPill("Leech", palette.ankiLearnRedSoft, palette.ankiLearnRed)
        }
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
            if (showCastCompanion) {
                CastStageView(
                    member = CastMember.HACHI,
                    reaction = chrome.castReaction,
                    reactionKey = chrome.castReactionKey,
                    decorative = true,
                    modifier = Modifier.size(KanaSpacing.darumaTrackThumb),
                )
            }
            if (chrome.flag != CardFlag.NONE) {
                Box(
                    modifier = Modifier
                        .size(width = KanaSpacing.flagRibbonWidth, height = KanaSpacing.flagRibbonHeight)
                        .clip(RoundedCornerShape(bottomStart = KanaSpacing.flagRibbonRadius, bottomEnd = KanaSpacing.flagRibbonRadius))
                        .background(flagTintColor(chrome.flag, palette)),
                )
            }
        }
    }
}

@Composable
internal fun MetaPill(text: String, bg: Color, fg: Color) {
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = KanaSpacing.smPlus, vertical = KanaSpacing.xs),
    ) {
        Text(
            text = text,
            color = fg,
            style = KanaType.caption1.copy(fontWeight = FontWeight.Bold).tabular(),
            maxLines = if (isAx) Int.MAX_VALUE else 1,
        )
    }
}

@Composable
internal fun WordAudioControlsRow(
    pillLabel: String,
    slowMode: Boolean,
    onPlayWordAudio: () -> Unit,
    onToggleSlow: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val playInt = remember { MutableInteractionSource() }
    val playPressed by playInt.collectIsPressedAsState()
    val slowInt = remember { MutableInteractionSource() }
    val slowPressed by slowInt.collectIsPressedAsState()

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus)) {
        Row(
            modifier = Modifier
                .defaultMinSize(minWidth = KanaSpacing.minTouchTarget, minHeight = KanaSpacing.minTouchTarget)
                .iosPressScale(pressed = playPressed)
                .clip(CircleShape)
                .background(palette.brandSoft)
                .clickable(interactionSource = playInt, indication = null, role = Role.Button, onClick = onPlayWordAudio)
                .semantics(mergeDescendants = true) { contentDescription = "$pillLabel audio" }
                .padding(horizontal = KanaSpacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
        ) {
            Icon(KanaIcons.Speaker, null, tint = palette.brandInk, modifier = Modifier.size(KanaSpacing.inlineIconSize))
            Text(pillLabel, color = palette.brandInk, style = KanaType.footnote.copy(fontWeight = FontWeight.Bold))
        }
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = KanaSpacing.minTouchTarget, minHeight = KanaSpacing.minTouchTarget)
                .iosPressScale(pressed = slowPressed)
                .clip(CircleShape)
                .background(if (slowMode) palette.brandSoft else palette.canvasAlt)
                .clickable(interactionSource = slowInt, indication = null, role = Role.Button, onClick = onToggleSlow)
                .semantics(mergeDescendants = true) {
                    contentDescription = if (slowMode) "Slow audio 0.75x, on" else "Slow audio 0.75x, off"
                }
                .padding(horizontal = KanaSpacing.md),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "0.75x",
                color = if (slowMode) palette.brandInk else palette.inkSecondary,
                style = KanaType.footnote.copy(fontWeight = FontWeight.Bold).tabular(),
            )
        }
    }
}

internal fun flagTintColor(flag: CardFlag, palette: KanaPalette): Color = when (flag) {
    CardFlag.RED -> palette.ankiLearnRed
    CardFlag.ORANGE -> palette.amber
    CardFlag.GREEN -> palette.ankiReviewGreen
    CardFlag.BLUE -> palette.ankiNewBlue
    CardFlag.NONE -> palette.inkMuted.copy(alpha = KanaAlphas.flagInactive)
}
