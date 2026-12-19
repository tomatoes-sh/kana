package app.kana.learn.ui.glass

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.NavTab
import app.kana.learn.ui.components.KanaSprings
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.ZenMaruFamily
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Floating iOS 26 Liquid Glass navigation dock for Home, Path, Review, and Library (4 tabs <= 5).
 * Features a velocity-stretched sliding crystal lens pill behind the active destination,
 * >= 48dp touch targets per tab, true OLED charcoal dark chrome, and an opaque semantic
 * fallback when LocalReduceMotion == true.
 */
@Composable
fun LiquidGlassNavPill(
    activeTab: NavTab,
    onSelectTab: (NavTab) -> Unit,
    reviewBadgeCount: Int = 0,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val isInspection = LocalInspectionMode.current
    val useAgsl = isAgslSupportedRuntime(isInspection, reduceMotion)
    val density = LocalDensity.current
    val tabs = NavTab.entries

    val pillIndex = remember { Animatable(activeTab.ordinal.toFloat()) }
    var velocityMagnitude by remember { mutableFloatStateOf(0f) }
    var trackWidthPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(activeTab, reduceMotion) {
        val target = activeTab.ordinal.toFloat()
        if (reduceMotion) {
            velocityMagnitude = 0f
            pillIndex.snapTo(target)
        } else {
            pillIndex.animateTo(
                targetValue = target,
                animationSpec = KanaSprings.snappy,
            ) {
                velocityMagnitude = abs(velocity)
            }
            velocityMagnitude = 0f
        }
    }

    val scrollEdgeModifier = if (reduceMotion) {
        Modifier.background(palette.canvas)
    } else {
        Modifier.background(
            Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.42f to palette.canvas.copy(alpha = 0.84f),
                0.78f to palette.canvas.copy(alpha = 0.96f),
                1.0f to palette.canvas,
            ),
        )
    }

    val navHeight = if (density.fontScale >= 1.25f) 78.dp else 66.dp
    val navCorner = navHeight * 0.5f
    val pillCorner = (navHeight - 12.dp) * 0.5f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(scrollEdgeModifier)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 18.dp, bottom = 10.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(navHeight),
            cornerRadius = navCorner,
            bezelWidthDp = 14.dp,
            refractStrength = 0.74f,
            dispersion = 0.50f,
            elevation = 12.dp,
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { trackWidthPx = it.width.toFloat() },
            ) {
                if (trackWidthPx > 1f) {
                    val slotW = trackWidthPx / tabs.size
                    val stretch = if (reduceMotion) 1f else 1f + (velocityMagnitude * 0.045f).coerceAtMost(0.24f)
                    val pillW = (slotW * 0.94f * stretch).coerceAtMost(slotW * 1.16f)
                    val centerX = (pillIndex.value + 0.5f) * slotW
                    val pillLeftPx = (centerX - pillW * 0.5f).coerceIn(0f, (trackWidthPx - pillW).coerceAtLeast(0f))
                    val pillWidthDp = with(density) { pillW.toDp() }
                    val pillCornerPx = with(density) { pillCorner.toPx() }
                    val pillBezelPx = with(density) { 9.dp.toPx() }

                    if (reduceMotion) {
                        val activeOpaqueFill = if (palette.isDark) palette.elevatedL3 else palette.canvasAlt
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(pillLeftPx.roundToInt(), 0) }
                                .width(pillWidthDp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(pillCorner))
                                .background(activeOpaqueFill),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(pillLeftPx.roundToInt(), 0) }
                                .width(pillWidthDp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(pillCorner))
                                .drawWithCache {
                                    val lensBrush = if (useAgsl && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        createSpecularRimBrush(
                                            widthPx = size.width,
                                            heightPx = size.height,
                                            radiusPx = pillCornerPx,
                                            bezelWidthPx = pillBezelPx,
                                            dispersion = 0.58f,
                                            isDark = palette.isDark,
                                            tintColor = palette.vermilion,
                                            pressBoost = (velocityMagnitude * 0.12f).coerceIn(0f, 0.9f),
                                        )
                                    } else {
                                        null
                                    }
                                    val bodyFill = if (palette.isDark) {
                                        Brush.verticalGradient(listOf(Color(0xFF3A3A3C), Color(0xFF2C2C2E)))
                                    } else {
                                        Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xEBEDE8DF)))
                                    }
                                    val borderBrush = Brush.linearGradient(
                                        listOf(
                                            if (palette.isDark) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.95f),
                                            palette.vermilion.copy(alpha = if (palette.isDark) 0.28f else 0.18f),
                                        ),
                                    )
                                    val r = CornerRadius(pillCornerPx)
                                    onDrawBehind {
                                        drawRoundRect(brush = bodyFill, cornerRadius = r)
                                        if (lensBrush != null) {
                                            drawRoundRect(brush = lensBrush, cornerRadius = r)
                                        }
                                        drawRoundRect(
                                            brush = borderBrush,
                                            cornerRadius = r,
                                            style = Stroke(width = 1.dp.toPx()),
                                        )
                                    }
                                },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabs.forEach { tab ->
                        val isSelected = tab == activeTab
                        val icon = when (tab) {
                            NavTab.HOME -> KanaIcons.Home
                            NavTab.PATH -> KanaIcons.Path
                            NavTab.REVIEW -> KanaIcons.Review
                            NavTab.LIBRARY -> KanaIcons.Library
                        }
                        val tint = if (isSelected) palette.vermilion else palette.inkSecondary
                        val interaction = remember { MutableInteractionSource() }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(pillCorner))
                                .semantics { selected = isSelected }
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = { onSelectTab(tab) },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Box(
                                    modifier = Modifier.padding(top = 2.dp),
                                    contentAlignment = Alignment.TopEnd,
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = tab.label,
                                        tint = tint,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    if (tab == NavTab.REVIEW && reviewBadgeCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .offset(x = 5.dp, y = (-1).dp)
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(palette.vermilion),
                                        )
                                    }
                                }
                                Text(
                                    text = tab.label,
                                    color = tint,
                                    fontFamily = ZenMaruFamily,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
