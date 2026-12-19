package app.kana.learn.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.CompanionId
import app.kana.learn.model.KanaAssets
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenMaruFamily

@Composable
internal fun CompanionAndAvatarSection(
    activeCompanionId: String,
    activeAvatarId: String,
    onSelectCompanion: (CompanionId) -> Unit,
    onSelectAvatar: (String) -> Unit,
) {
    val palette = KanaThemeTokens.palette

    StudyPlate(elevated = false, cornerRadius = 22.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Study companion", color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompanionId.entries.forEach { companion ->
                    val selected = activeCompanionId == companion.id
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) palette.vermilionSoft else palette.canvasAlt)
                            .border(if (selected) 1.5.dp else 1.dp, if (selected) palette.vermilion else palette.studyPlateBorder, RoundedCornerShape(16.dp))
                            .clickable { onSelectCompanion(companion) }
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        KanaAssetImage(
                            drawableName = KanaAssets.companionDrawable(companion.id),
                            contentDescription = companion.displayName,
                            contentScale = ContentScale.Fit,
                            cornerRadius = 12.dp,
                            fallbackLabel = companion.displayName,
                            modifier = Modifier.size(56.dp),
                        )
                        Text(
                            text = companion.displayName,
                            color = palette.inkPrimary,
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(companion.role, color = palette.inkMuted, fontFamily = ZenMaruFamily, fontSize = 10.5.sp, maxLines = 1)
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(if (selected) palette.vermilion else Color.Transparent)
                                .border(1.dp, if (selected) palette.vermilion else palette.studyPlateBorder, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(KanaIcons.Check, "Selected companion", tint = Color.White, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Avatar medallion", color = palette.inkPrimary, fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Box(modifier = Modifier.fillMaxWidth()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(KanaAssets.AVATARS, key = { it.first }) { (avatarId, label) ->
                            val selected = activeAvatarId == avatarId
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.clickable { onSelectAvatar(avatarId) },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(CircleShape)
                                        .border(if (selected) 2.5.dp else 1.dp, if (selected) palette.vermilion else palette.studyPlateBorder, CircleShape)
                                        .padding(3.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    KanaAssetImage(
                                        drawableName = avatarId,
                                        contentDescription = label,
                                        contentScale = ContentScale.Crop,
                                        cornerRadius = 999.dp,
                                        fallbackLabel = label,
                                        modifier = Modifier.size(50.dp),
                                    )
                                }
                                Text(
                                    text = label,
                                    color = if (selected) palette.vermilion else palette.inkMuted,
                                    fontFamily = ZenMaruFamily,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.sp,
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(34.dp)
                            .height(82.dp)
                            .background(Brush.horizontalGradient(listOf(Color.Transparent, palette.studyPlate))),
                    )
                }
            }
        }
    }
}
