package app.kana.learn.ui.glass

import androidx.compose.animation.core.Animatable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.NavTab
import app.kana.learn.ui.components.KanaSprings
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.LocalReduceTransparency
import app.kana.learn.ui.theme.ZenMaruFamily
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Global iOS-26 bottom navigation chrome:
 * 4-tab Liquid Glass capsule (Today, Path, Review, Library) with a spring-sliding tonal active pill
 * (stiffness = 420f, dampingRatio = 0.78f + subtle velocity stretch, zero pink/neon double-ring)
 * paired with a detached 48dp circular Search Liquid Glass button (10dp gap) over a soft canvas apron.
 */
@Composable
fun LiquidGlassNavPill(
    activeTab: NavTab,
    onSelectTab: (NavTab) -> Unit,
    reviewBadgeCount: Int = 0,
    modifier: Modifier = Modifier,
    onOpenGlobalSearch: (() -> Unit)? = null,
    showSearchButton: Boolean = true,
) {
    val density = LocalDensity.current
    val navHeight = if (density.fontScale >= 1.25f) 72.dp else 60.dp

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        ScrollEdgeFadeApron(
            edge = ScrollEdge.Bottom,
            height = navHeight + 38.dp,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LiquidGlassTabCapsule(
                activeTab = activeTab,
                onSelectTab = onSelectTab,
                reviewBadgeCount = reviewBadgeCount,
                navHeight = navHeight,
                modifier = Modifier.weight(1f),
            )

            if (showSearchButton) {
                DetachedGlassCircleButton(
                    icon = KanaIcons.Search,
                    contentDescription = "Search",
                    onClick = {
                        if (onOpenGlobalSearch != null) {
                            onOpenGlobalSearch()
                        } else {
                            onSelectTab(NavTab.LIBRARY)
                        }
                    },
                )
            }
        }
    }
}

/**
 * Shared 4-tab Liquid Glass capsule (Today, Path, Review, Library) with spring-sliding active pill.
 */
@Composable
internal fun LiquidGlassTabCapsule(
    activeTab: NavTab,
    onSelectTab: (NavTab) -> Unit,
    reviewBadgeCount: Int,
    navHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val reduceTransparency = LocalReduceTransparency.current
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
                animationSpec = KanaSprings.navPill,
            ) {
                velocityMagnitude = abs(velocity)
            }
            velocityMagnitude = 0f
        }
    }

    val navCorner = navHeight * 0.5f
    val pillCorner = (navHeight - 10.dp) * 0.5f
    val blockerInteraction = remember { MutableInteractionSource() }

    LiquidGlassSurface(
        modifier = modifier
            .height(navHeight)
            .clickable(interactionSource = blockerInteraction, indication = null, onClick = {}),
        cornerRadius = navCorner,
        bezelWidthDp = 12.dp,
        refractStrength = 0.45f,
        dispersion = 0f,
        elevation = 8.dp,
        contentPadding = PaddingValues(horizontal = 5.dp, vertical = 5.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { trackWidthPx = it.width.toFloat() },
        ) {
            if (trackWidthPx > 1f) {
                val slotW = trackWidthPx / tabs.size
                val stretch = if (reduceMotion) 1f else 1f + (velocityMagnitude * 0.032f).coerceAtMost(0.15f)
                val pillW = (slotW * 0.94f * stretch).coerceAtMost(slotW * 1.12f)
                val centerX = (pillIndex.value + 0.5f) * slotW
                val pillLeftPx = (centerX - pillW * 0.5f).coerceIn(0f, (trackWidthPx - pillW).coerceAtLeast(0f))
                val pillWidthDp = with(density) { pillW.toDp() }

                // Clean tonal active indicator (zero neon/pink double-ring)
                val activePillColor = when {
                    reduceMotion || reduceTransparency -> if (palette.isDark) palette.elevatedL3 else palette.canvasAlt
                    palette.isDark -> Color.White.copy(alpha = 0.13f)
                    else -> Color(0xFF111114).copy(alpha = 0.065f)
                }

                Box(
                    modifier = Modifier
                        .offset { IntOffset(pillLeftPx.roundToInt(), 0) }
                        .width(pillWidthDp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(pillCorner))
                        .background(activePillColor),
                )
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val isSelected = tab == activeTab
                    val displayLabel = if (tab == NavTab.HOME) "Today" else tab.label
                    val icon = when (tab) {
                        NavTab.HOME -> KanaIcons.Home
                        NavTab.PATH -> KanaIcons.Path
                        NavTab.REVIEW -> KanaIcons.Review
                        NavTab.LIBRARY -> KanaIcons.Library
                    }
                    val tint = if (isSelected) palette.vermilion else palette.inkSecondary
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .fillMaxHeight()
                            .iosPressScale(pressed = pressed, reduceMotion = reduceMotion)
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
                                modifier = Modifier.padding(top = 1.dp),
                                contentAlignment = Alignment.TopEnd,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = displayLabel,
                                    tint = tint,
                                    modifier = Modifier.size(21.dp),
                                )
                                if (tab == NavTab.REVIEW && reviewBadgeCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = 5.dp, y = (-1).dp)
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(palette.vermilion),
                                    )
                                }
                            }
                            Text(
                                text = displayLabel,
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

/**
 * Detached 48dp circular Liquid Glass action button (Search / Close X) with 120fps press spring.
 */
@Composable
internal fun DetachedGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconTint: Color = KanaThemeTokens.palette.inkPrimary,
) {
    val reduceMotion = LocalReduceMotion.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    LiquidGlassSurface(
        modifier = modifier
            .size(size)
            .iosPressScale(pressed = pressed, reduceMotion = reduceMotion)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        cornerRadius = size * 0.5f,
        bezelWidthDp = 10.dp,
        refractStrength = 0.45f,
        dispersion = 0f,
        pressBoost = if (pressed) 0.7f else 0f,
        elevation = 8.dp,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(20.dp),
        )
    }
}
