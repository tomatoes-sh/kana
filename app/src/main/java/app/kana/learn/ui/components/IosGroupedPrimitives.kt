package app.kana.learn.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.tabular
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/**
 * Apple HIG collapsing navigation bar driven by a [LazyListState].
 * Smoothly transitions a left-aligned 34.sp Large Title into a centered 17.sp Semibold/Bold
 * inline title over a soft scroll-edge fade (opaque fallback under Reduce Motion).
 */
@Composable
fun CollapsingLargeTitleHeader(
    title: String,
    listState: LazyListState,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    includeStatusBarPadding: Boolean = false,
    leadingAction: (@Composable () -> Unit)? = null,
    trailingActions: (@Composable RowScope.() -> Unit)? = null,
) {
    val collapseFraction by remember(listState) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / 120f).coerceIn(0f, 1f)
            }
        }
    }
    CollapsingLargeTitleHeader(
        title = title,
        modifier = modifier,
        subtitle = subtitle,
        collapseFraction = collapseFraction,
        includeStatusBarPadding = includeStatusBarPadding,
        leadingAction = leadingAction,
        trailingActions = trailingActions,
    )
}

/**
 * Apple HIG collapsing navigation bar driven by a [ScrollState].
 */
@Composable
fun CollapsingLargeTitleHeader(
    title: String,
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    includeStatusBarPadding: Boolean = false,
    leadingAction: (@Composable () -> Unit)? = null,
    trailingActions: (@Composable RowScope.() -> Unit)? = null,
) {
    val collapseFraction by remember(scrollState) {
        derivedStateOf {
            (scrollState.value / 120f).coerceIn(0f, 1f)
        }
    }
    CollapsingLargeTitleHeader(
        title = title,
        modifier = modifier,
        subtitle = subtitle,
        collapseFraction = collapseFraction,
        includeStatusBarPadding = includeStatusBarPadding,
        leadingAction = leadingAction,
        trailingActions = trailingActions,
    )
}

/**
 * Apple HIG collapsing navigation bar driven by raw firstVisibleItemIndex / scroll offset.
 */
@Composable
fun CollapsingLargeTitleHeader(
    title: String,
    firstVisibleItemIndex: Int,
    modifier: Modifier = Modifier,
    firstVisibleItemScrollOffset: Int = 0,
    subtitle: String? = null,
    includeStatusBarPadding: Boolean = false,
    leadingAction: (@Composable () -> Unit)? = null,
    trailingActions: (@Composable RowScope.() -> Unit)? = null,
) {
    val collapseFraction = if (firstVisibleItemIndex > 0) {
        1f
    } else {
        (firstVisibleItemScrollOffset / 120f).coerceIn(0f, 1f)
    }
    CollapsingLargeTitleHeader(
        title = title,
        modifier = modifier,
        subtitle = subtitle,
        collapseFraction = collapseFraction,
        includeStatusBarPadding = includeStatusBarPadding,
        leadingAction = leadingAction,
        trailingActions = trailingActions,
    )
}

/**
 * Core Apple HIG collapsing Large Title header (34.sp left-aligned -> 17.sp centered inline).
 */
@Composable
fun CollapsingLargeTitleHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    collapseFraction: Float = 0f,
    includeStatusBarPadding: Boolean = false,
    leadingAction: (@Composable () -> Unit)? = null,
    trailingActions: (@Composable RowScope.() -> Unit)? = null,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val density = LocalDensity.current

    val clamped = collapseFraction.coerceIn(0f, 1f)
    val smoothFraction by animateFloatAsState(
        targetValue = clamped,
        animationSpec = if (reduceMotion) tween(durationMillis = 150) else KanaSprings.smooth,
        label = "largeTitleCollapse",
    )

    val inlineAlpha = ((smoothFraction - 0.52f) / 0.48f).coerceIn(0f, 1f)
    val largeAlpha = (1f - smoothFraction * 1.45f).coerceIn(0f, 1f)
    val dividerAlpha = ((smoothFraction - 0.78f) / 0.22f).coerceIn(0f, 1f)

    val backdropModifier = if (reduceMotion) {
        Modifier.background(
            if (smoothFraction > 0.5f) palette.studyPlate else palette.canvas,
        )
    } else {
        val edgeAlpha = (smoothFraction * 0.94f).coerceIn(0f, 0.94f)
        Modifier.background(
            Brush.verticalGradient(
                0.0f to palette.canvas.copy(alpha = edgeAlpha),
                0.82f to palette.canvas.copy(alpha = edgeAlpha * 0.92f),
                1.0f to palette.canvas.copy(alpha = edgeAlpha * 0.72f),
            ),
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(backdropModifier)
            .then(if (includeStatusBarPadding) Modifier.statusBarsPadding() else Modifier),
    ) {
        // Inline bar (always >= 48dp touch height for actions; centers 17.sp title on scroll)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            if (leadingAction != null) {
                Box(modifier = Modifier.align(Alignment.CenterStart)) {
                    leadingAction()
                }
            }

            if (inlineAlpha > 0.01f) {
                Text(
                    text = title,
                    color = palette.inkPrimary,
                    style = KanaType.headline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 56.dp)
                        .graphicsLayer {
                            alpha = inlineAlpha
                            if (!reduceMotion) {
                                translationY = (1f - inlineAlpha) * with(density) { 6.dp.toPx() }
                            }
                        }
                        .semantics { heading() },
                )
            }

            if (trailingActions != null) {
                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = trailingActions,
                )
            }
        }

        // Collapsible left-aligned 34.sp Large Title + optional subtitle
        if (smoothFraction < 0.995f) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clipToBounds()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val collapsedH = (placeable.height * (1f - smoothFraction)).roundToInt().coerceAtLeast(0)
                        layout(placeable.width, collapsedH) {
                            placeable.placeRelative(0, collapsedH - placeable.height)
                        }
                    }
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 10.dp)
                    .graphicsLayer {
                        alpha = largeAlpha
                    },
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    color = palette.inkPrimary,
                    style = KanaType.largeTitle,
                    modifier = Modifier.semantics { heading() },
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = palette.inkSecondary,
                        style = KanaType.subhead,
                    )
                }
            }
        }

        if (dividerAlpha > 0.01f) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = palette.divider.copy(alpha = dividerAlpha),
            )
        }
    }
}

/**
 * Authentic iOS .insetGrouped list container: single 18.dp-radius tonal card (palette.studyPlate)
 * with optional 13.sp section header and 13.sp footer copy. Zero outer borders or drop shadows.
 */
@Composable
fun InsetGroupedSection(
    modifier: Modifier = Modifier,
    header: String? = null,
    headerTrailing: (@Composable () -> Unit)? = null,
    footer: String? = null,
    uppercaseHeader: Boolean = false,
    cornerRadius: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val shape = RoundedCornerShape(cornerRadius)

    Column(modifier = modifier.fillMaxWidth()) {
        if (!header.isNullOrBlank() || headerTrailing != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (!header.isNullOrBlank()) {
                    Text(
                        text = if (uppercaseHeader) header.uppercase() else header,
                        color = palette.inkSecondary,
                        style = KanaType.footnote.copy(
                            letterSpacing = if (uppercaseHeader) 0.5.sp else 0.sp,
                        ),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .semantics { heading() },
                    )
                }
                if (headerTrailing != null) {
                    headerTrailing()
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(palette.studyPlate),
            content = content,
        )

        if (!footer.isNullOrBlank()) {
            Text(
                text = footer,
                color = palette.inkMuted,
                style = KanaType.footnote.copy(fontWeight = FontWeight.Normal),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
            )
        }
    }
}

/**
 * Crisp 32.dp concentric squircle icon badge for [InsetGroupedRow] leading icons.
 */
@Composable
fun InsetGroupedIconBadge(
    icon: ImageVector,
    containerColor: Color,
    modifier: Modifier = Modifier,
    iconTint: Color = Color.White,
    size: Dp = 32.dp,
    contentDescription: String? = null,
) {
    val radius = (size * 0.25f).coerceAtLeast(8.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(size * 0.56f),
        )
    }
}

/**
 * Authentic iOS .insetGrouped list row (>= 52.dp touch height, 17.sp Body title, 15.sp Subhead subtitle)
 * with 0.5.dp hairline inset strictly to the primary text leading edge (56.dp with 32.dp leading icon,
 * 16.dp text-only, never cutting underneath leading graphics). Reflows automatically at AX fontScale >= 1.3f.
 */
@Composable
fun InsetGroupedRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    showChevron: Boolean = false,
    showDivider: Boolean = true,
    dividerLeadingInset: Dp? = null,
    titleColor: Color = KanaThemeTokens.palette.inkPrimary,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val palette = KanaThemeTokens.palette
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val resolvedDividerInset = dividerLeadingInset ?: if (leading != null) 56.dp else 16.dp
    val startPad = if (leading != null) 12.dp else 16.dp

    val pressFill = if (pressed && enabled && onClick != null) {
        palette.canvasAlt.copy(alpha = 0.65f)
    } else {
        Color.Transparent
    }

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            role = Role.Button,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(pressFill)
            .then(clickMod),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .padding(start = startPad, end = 16.dp, top = 11.dp, bottom = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (leading != null) {
                Box(
                    modifier = Modifier.defaultMinSize(minWidth = 32.dp, minHeight = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    leading()
                }
            }

            AdaptiveAccessibilityRow(
                modifier = Modifier.weight(1f),
                horizontalSpacing = 12.dp,
                verticalSpacing = 6.dp,
                leadingContent = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = title,
                            color = if (enabled) titleColor else palette.inkMuted,
                            style = KanaType.body,
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                color = palette.inkSecondary,
                                style = KanaType.subhead.tabular(),
                            )
                        }
                    }
                },
                trailingContent = {
                    if (trailing != null || showChevron) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (trailing != null) {
                                trailing()
                            }
                            if (showChevron) {
                                Icon(
                                    imageVector = KanaIcons.ChevronRight,
                                    contentDescription = null,
                                    tint = palette.inkMuted.copy(alpha = 0.72f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                },
            )
        }

        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = resolvedDividerInset),
                thickness = 0.5.dp,
                color = palette.divider,
            )
        }
    }
}

/**
 * Apple HIG Segmented Control: <= 5 equal-width text-only segments, >= 44.dp touch height,
 * concentric animated sliding pill thumb driven by spring(dampingRatio = 0.82f, stiffness = 420f).
 */
@Composable
fun IosSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = KanaRadii.control,
) {
    val cappedOptions = remember(options) { options.take(5) }
    if (cappedOptions.isEmpty()) return

    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val safeIndex = selectedIndex.coerceIn(0, cappedOptions.lastIndex)

    val outerRadius = cornerRadius
    val trackInset = 3.dp
    val thumbRadius = if (outerRadius >= KanaRadii.pill) KanaRadii.pill else concentricRadius(outerRadius, trackInset)

    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    var trackHeightPx by remember { mutableFloatStateOf(0f) }
    val thumbPosition = remember { Animatable(safeIndex.toFloat()) }

    LaunchedEffect(safeIndex, reduceMotion) {
        if (reduceMotion) {
            thumbPosition.snapTo(safeIndex.toFloat())
        } else {
            thumbPosition.animateTo(
                targetValue = safeIndex.toFloat(),
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .clip(RoundedCornerShape(outerRadius))
            .background(palette.canvasAlt)
            .padding(trackInset)
            .onSizeChanged {
                trackWidthPx = it.width.toFloat()
                trackHeightPx = it.height.toFloat()
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        if (trackWidthPx > 1f && trackHeightPx > 1f) {
            val slotW = trackWidthPx / cappedOptions.size
            val thumbWidthDp = with(density) { slotW.toDp() }
            val thumbHeightDp = with(density) { trackHeightPx.toDp() }
            val offsetPx = (thumbPosition.value * slotW).coerceIn(0f, (trackWidthPx - slotW).coerceAtLeast(0f))
            val thumbColor = if (palette.isDark) palette.elevatedL3 else palette.studyPlate

            Box(
                modifier = Modifier
                    .offset { IntOffset(offsetPx.roundToInt(), 0) }
                    .size(width = thumbWidthDp, height = thumbHeightDp)
                    .then(
                        if (!palette.isDark) {
                            Modifier.shadow(
                                elevation = 1.5.dp,
                                shape = RoundedCornerShape(thumbRadius),
                                ambientColor = Color(0x1A14161C),
                                spotColor = Color(0x1A14161C),
                            )
                        } else {
                            Modifier
                        },
                    )
                    .clip(RoundedCornerShape(thumbRadius))
                    .background(thumbColor),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 38.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            cappedOptions.forEachIndexed { idx, label ->
                val isSelected = idx == safeIndex
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 38.dp)
                        .clip(RoundedCornerShape(thumbRadius))
                        .semantics { selected = isSelected }
                        .clickable(
                            enabled = enabled,
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                if (idx != safeIndex) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(idx)
                                }
                            },
                        )
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) palette.inkPrimary else palette.inkSecondary,
                        fontFamily = ZenMaruFamily,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Crisp Apple HIG centered 36.dp x 5.dp capsule drag handle for multi-detent modal sheets.
 */
@Composable
fun IosSheetGrabber(
    modifier: Modifier = Modifier,
    verticalPadding: Dp = 8.dp,
) {
    val palette = KanaThemeTokens.palette
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = verticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 36.dp, height = 5.dp)
                .clip(CircleShape)
                .background(palette.inkMuted.copy(alpha = if (palette.isDark) 0.48f else 0.36f)),
        )
    }
}

/**
 * Reflows horizontal label + control rows into clean vertical stacks whenever Dynamic Type
 * font scale reaches Accessibility sizes (fontScale >= 1.3f, AX1-AX5).
 */
@Composable
fun AdaptiveAccessibilityRow(
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = 12.dp,
    verticalSpacing: Dp = 8.dp,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    fontScaleThreshold: Float = 1.3f,
    leadingWeight: Float = 1f,
    trailingWeight: Float? = null,
    leadingContent: @Composable () -> Unit,
    trailingContent: @Composable () -> Unit,
) {
    val isAccessibilityScale = LocalDensity.current.fontScale >= fontScaleThreshold
    if (isAccessibilityScale) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
            horizontalAlignment = Alignment.Start,
        ) {
            leadingContent()
            trailingContent()
        }
    } else {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
            verticalAlignment = verticalAlignment,
        ) {
            if (leadingWeight > 0f) {
                Box(modifier = Modifier.weight(leadingWeight)) {
                    leadingContent()
                }
            } else {
                leadingContent()
            }
            if (trailingWeight != null && trailingWeight > 0f) {
                Box(modifier = Modifier.weight(trailingWeight)) {
                    trailingContent()
                }
            } else {
                trailingContent()
            }
        }
    }
}

/**
 * Non-blocking floating dark-tinted HUD capsule ("Graded Good (10m) · Undo") sliding up with
 * spring physics above bottom bars. Guarantees a >= 48.dp Undo tap target and supports swipe-down
 * dismissal and auto-dismiss. Uses clean opacity cross-fade under Reduce Motion.
 */
@Composable
fun NonBlockingUndoCapsule(
    label: String,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    undoText: String = "Undo",
    autoDismissMs: Long = 4500L,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()

    LaunchedEffect(visible, label, autoDismissMs) {
        if (visible && autoDismissMs > 0L) {
            delay(autoDismissMs)
            onDismiss()
        }
    }

    val capsuleBg = if (palette.isDark) Color(0xF52C2C2E) else Color(0xF21C1C1E)
    val capsuleBorder = if (palette.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.08f)
    val capsuleInk = Color(0xFFF5F3EE)
    val undoAccent = Color(0xFFFF7A6B) // >= 5.4:1 contrast on #1C1C1E and #2C2C2E

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (reduceMotion) {
            fadeIn(tween(180))
        } else {
            slideInVertically(animationSpec = KanaSprings.snappyIntOffset()) { it } + fadeIn(tween(160))
        },
        exit = if (reduceMotion) {
            fadeOut(tween(160))
        } else {
            slideOutVertically(animationSpec = KanaSprings.smoothIntOffset()) { it } + fadeOut(tween(140))
        },
    ) {
        Row(
            modifier = Modifier
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = Color(0x55000000),
                    spotColor = Color(0x55000000),
                )
                .clip(CircleShape)
                .background(capsuleBg)
                .border(0.5.dp, capsuleBorder, CircleShape)
                .pointerInput(onDismiss) {
                    var dragAccum = 0f
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, delta -> dragAccum += delta },
                        onDragEnd = {
                            if (dragAccum > 36f) onDismiss()
                            dragAccum = 0f
                        },
                        onDragCancel = { dragAccum = 0f },
                    )
                }
                .padding(start = 18.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = label,
                color = capsuleInk,
                style = KanaType.subhead.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(18.dp)
                    .background(Color.White.copy(alpha = 0.18f)),
            )

            Row(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClick = onUndo,
                    )
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = KanaIcons.Undo,
                    contentDescription = null,
                    tint = undoAccent,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = undoText,
                    color = undoAccent,
                    style = KanaType.subhead.copy(
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}
