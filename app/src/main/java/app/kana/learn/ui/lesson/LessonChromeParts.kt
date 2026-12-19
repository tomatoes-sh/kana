package app.kana.learn.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.kana.learn.ui.glass.LiquidGlassHeaderPill
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.tabular

@Composable
internal fun UnifiedStudioAudioPill(
    slowMode: Boolean,
    onPlay: () -> Unit,
    onToggleSlow: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    LiquidGlassHeaderPill(contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onPlay)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = KanaIcons.Speaker,
                    contentDescription = "Play audio",
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Play",
                    color = palette.inkPrimary,
                    style = KanaType.footnote.copy(fontWeight = FontWeight.Bold),
                )
            }
            Box(
                modifier = Modifier
                    .width(0.5.dp)
                    .height(20.dp)
                    .background(palette.divider),
            )
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(CircleShape)
                    .background(if (slowMode) palette.vermilionSoft else Color.Transparent)
                    .clickable(role = Role.Button, onClick = onToggleSlow)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "0.75x",
                    color = if (slowMode) palette.vermilion else palette.inkSecondary,
                    style = KanaType.footnote.copy(fontWeight = FontWeight.Bold).tabular(),
                )
            }
        }
    }
}

@Composable
internal fun PromptHeaderTag(label: String, isReask: Boolean) {
    val palette = KanaThemeTokens.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            color = palette.inkSecondary,
            style = KanaType.subhead.copy(
                fontFamily = ZenMaruFamily,
                fontWeight = FontWeight.Bold,
            ),
        )
        if (isReask) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.amberSoft)
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "Retry",
                    color = palette.amber,
                    style = KanaType.caption1.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}
