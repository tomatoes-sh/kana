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
import app.kana.learn.model.NavTab
import app.kana.learn.ui.components.KanaSprings
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.motion.iosPressScale
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalReduceTransparency
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Global iOS-26 Liquid Glass floating bottom dock:
 * 4-tab capsule (Today, Path, Review, Library) with Outlined -> Filled optical icon morph,
 * Sunny Yuzu brand active tint, spring-sliding tonal pill, and detached 48dp Search orb.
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
    val navHeight = if (density.fontScale >= KanaAlphas.accessibilityFontScaleThreshold) {
        KanaSpacing.navBarHeightAx
    } else {
        KanaSpacing.navBarHeight
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        ScrollEdgeFadeApron(
            edge = ScrollEdge.Bottom,
            height = navHeight + KanaSpacing.navScrollApronExtra,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = KanaSpacing.lg)
                .padding(top = KanaSpacing.md, bottom = KanaSpacing.smPlus),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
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

@Composable
internal fun LiquidGlassTabCapsule(
    activeTab: NavTab,
    onSelectTab: (NavTab) -> Unit,
    reviewBadgeCount: Int,
    navHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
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
    val pillCorner = (navHeight - KanaSpacing.smPlus) * 0.5f
    val blockerInteraction = remember { MutableInteractionSource() }

    LiquidGlassSurface(
        modifier = modifier
            .height(navHeight)
            .clickable(interactionSource = blockerInteraction, indication = null, onClick = {}),
        cornerRadius = navCorner,
        bezelWidthDp = KanaSpacing.md,
        refractStrength = 0.45f,
        dispersion = 0f,
        elevation = KanaSpacing.sm,
        contentPadding = PaddingValues(horizontal = KanaSpacing.navInsetPad, vertical = KanaSpacing.navInsetPad),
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

                val activePillColor = when {
                    reduceMotion || reduceTransparency -> if (palette.isDark) palette.elevatedL3 else palette.canvasAlt
                    else -> palette.navPillActiveTint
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
                        NavTab.HOME -> if (isSelected) KanaIcons.HomeFilled else KanaIcons.Home
                        NavTab.PATH -> if (isSelected) KanaIcons.PathFilled else KanaIcons.Path
                        NavTab.REVIEW -> if (isSelected) KanaIcons.ReviewFilled else KanaIcons.Review
                        NavTab.LIBRARY -> if (isSelected) KanaIcons.LibraryFilled else KanaIcons.Library
                    }
                    val tint = if (isSelected) palette.brandInk else palette.inkSecondary
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minWidth = KanaSpacing.minTouchTarget, minHeight = KanaSpacing.minTouchTarget)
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
                            modifier = Modifier.padding(horizontal = KanaSpacing.xxs),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = displayLabel,
                                    tint = tint,
                                    modifier = Modifier.size(KanaSpacing.iconNav),
                                )
                                if (tab == NavTab.REVIEW && reviewBadgeCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = KanaSpacing.xs, y = -KanaSpacing.xxs)
                                            .size(KanaSpacing.dotBadgeSize)
                                            .clip(CircleShape)
                                            .background(palette.brandFill),
                                    )
                                }
                            }
                            Text(
                                text = displayLabel,
                                color = tint,
                                style = KanaType.caption1.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                ),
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
 * Detached 48dp circular Liquid Glass action button (Search / Close X).
 */
@Composable
internal fun DetachedGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = KanaSpacing.minTouchTarget,
    iconTint: Color = KanaThemeTokens.palette.inkPrimary,
) {
    val reduceMotion = rememberEffectiveReduceMotion()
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
        bezelWidthDp = KanaSpacing.smPlus,
        refractStrength = 0.45f,
        dispersion = 0f,
        pressBoost = if (pressed) 0.7f else 0f,
        elevation = KanaSpacing.sm,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(KanaSpacing.inlineIconSize),
        )
    }
}
