package app.kana.learn.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import app.kana.learn.ui.components.InsetGroupedRow
import app.kana.learn.ui.components.InsetGroupedSection
import app.kana.learn.ui.motion.RollingNumberText
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.tabular

@Composable
internal fun RollingMetricTile(
    label: String,
    value: Int,
    sub: String,
    accent: Color,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    prefix: String = "",
    suffix: String = "",
) {
    val palette = KanaThemeTokens.palette
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(palette.elevatedL2)
            .padding(KanaSpacing.smPlus),
        verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs),
    ) {
        Text(label, color = palette.inkSecondary, style = KanaType.caption1, maxLines = if (isAx) Int.MAX_VALUE else 1)
        RollingNumberText(
            value = value,
            prefix = prefix,
            suffix = suffix,
            color = accent,
            style = KanaType.title2.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Black),
        )
        Text(sub, color = palette.inkSecondary, style = KanaType.caption1.tabular(), maxLines = if (isAx) Int.MAX_VALUE else 1)
    }
}

@Composable
internal fun EnrolledCardSummarySection(
    header: String,
    count: Int,
    footer: String,
    accentColor: Color,
    items: List<Pair<String, String>>,
) {
    val palette = KanaThemeTokens.palette
    val visible = items.take(8)
    val overflow = (items.size - visible.size).coerceAtLeast(0)
    val overflowWord = if (overflow == 1) "card" else "cards"

    InsetGroupedSection(
        header = header,
        cornerRadius = KanaRadii.card,
        headerTrailing = {
            Text("$count · FSRS-5", color = accentColor, style = KanaType.caption1.copy(fontWeight = FontWeight.Bold).tabular())
        },
        footer = if (overflow > 0) "+$overflow more $overflowWord enrolled. $footer" else footer,
    ) {
        visible.forEachIndexed { idx, (front, meaning) ->
            InsetGroupedRow(
                title = front,
                trailing = { Text(meaning, color = palette.inkSecondary, style = KanaType.subhead) },
                showDivider = idx < visible.lastIndex,
                dividerLeadingInset = KanaSpacing.lg,
            )
        }
    }
}
