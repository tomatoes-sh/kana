package app.kana.learn.ui.glass

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import app.kana.learn.model.NavTab
import app.kana.learn.ui.components.KanaSprings
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaMotion
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType

/**
 * Apple iOS-26 morphing Liquid Glass bottom dock:
 * - Collapsed: 4-tab Liquid Glass capsule + detached 48dp Search orb
 * - Expanded:  Full-width Liquid Glass Search pill (SearchFilled + brand cursor) + 48dp Close orb
 */
@Composable
fun GlassSearchMorphBar(
    activeTab: NavTab,
    onSelectTab: (NavTab) -> Unit,
    isSearchExpanded: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    reviewBadgeCount: Int = 0,
    placeholder: String = "Search kanji, grammar, kana, vocab",
    onSubmit: () -> Unit = {},
    onClearQuery: () -> Unit = { onQueryChange("") },
    focusRequester: FocusRequester = remember { FocusRequester() },
) {
    val reduceMotion = rememberEffectiveReduceMotion()
    val density = LocalDensity.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val navHeight = if (density.fontScale >= KanaAlphas.accessibilityFontScaleThreshold) {
        KanaSpacing.navBarHeightAx
    } else {
        KanaSpacing.navBarHeight
    }

    LaunchedEffect(isSearchExpanded) {
        if (isSearchExpanded) {
            runCatching { focusRequester.requestFocus() }
            keyboardController?.show()
        } else {
            focusManager.clearFocus(force = false)
            keyboardController?.hide()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .imePadding(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        ScrollEdgeFadeApron(
            edge = ScrollEdge.Bottom,
            height = navHeight + KanaSpacing.navScrollApronExtra,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        AnimatedContent(
            targetState = isSearchExpanded,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = KanaSpacing.lg)
                .padding(top = KanaSpacing.md, bottom = KanaSpacing.smPlus),
            transitionSpec = {
                if (reduceMotion) {
                    (fadeIn(tween(KanaMotion.REDUCE_MOTION_FADE_MS)) togetherWith fadeOut(tween(KanaMotion.REDUCE_MOTION_FADE_MS)))
                        .using(SizeTransform(clip = false))
                } else {
                    val enter = fadeIn(tween(KanaMotion.CROSS_FADE_MS)) + scaleIn(
                        initialScale = KanaMotion.SCALE_MORPH_PILL,
                        animationSpec = KanaSprings.navPill,
                    )
                    val exit = fadeOut(tween(KanaMotion.REDUCE_MOTION_FADE_MS)) + scaleOut(
                        targetScale = KanaMotion.SCALE_MORPH_PILL,
                        animationSpec = tween(KanaMotion.REDUCE_MOTION_FADE_MS),
                    )
                    (enter togetherWith exit).using(SizeTransform(clip = false))
                }
            },
            label = "glassSearchMorphBar",
        ) { expanded ->
            if (!expanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                    DetachedGlassCircleButton(
                        icon = KanaIcons.Search,
                        contentDescription = "Search",
                        onClick = { onToggleSearch(true) },
                    )
                }
            } else {
                GlassExpandedSearchRow(
                    query = query,
                    placeholder = placeholder,
                    onQueryChange = onQueryChange,
                    onClearQuery = {
                        onClearQuery()
                        runCatching { focusRequester.requestFocus() }
                        keyboardController?.show()
                    },
                    onSubmit = {
                        keyboardController?.hide()
                        onSubmit()
                    },
                    onClose = {
                        onClearQuery()
                        focusManager.clearFocus(force = false)
                        keyboardController?.hide()
                        onToggleSearch(false)
                    },
                    focusRequester = focusRequester,
                )
            }
        }
    }
}

@Composable
fun GlassExpandedSearchRow(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onSubmit: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() },
) {
    val palette = KanaThemeTokens.palette
    val keyboardController = LocalSoftwareKeyboardController.current
    val rowBlockerInteraction = remember { MutableInteractionSource() }
    val pillTapInteraction = remember { MutableInteractionSource() }

    val focusSearchInput = {
        runCatching { focusRequester.requestFocus() }
        keyboardController?.show()
        Unit
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = rowBlockerInteraction,
                indication = null,
                onClick = focusSearchInput,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = KanaSpacing.minTouchTarget)
                .clickable(
                    interactionSource = pillTapInteraction,
                    indication = null,
                    onClick = focusSearchInput,
                ),
            cornerRadius = KanaRadii.pill,
            bezelWidthDp = KanaSpacing.smPlus,
            refractStrength = 0.45f,
            dispersion = 0f,
            elevation = KanaSpacing.sm,
            contentPadding = PaddingValues(
                start = KanaSpacing.lg,
                end = KanaSpacing.xs,
                top = KanaSpacing.xxs,
                bottom = KanaSpacing.xxs,
            ),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = KanaSpacing.minTouchTarget),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
            ) {
                Icon(
                    imageVector = KanaIcons.SearchFilled,
                    contentDescription = null,
                    tint = palette.brandInk,
                    modifier = Modifier.size(KanaSpacing.inlineIconSize),
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = KanaSpacing.emblemTileSize),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = palette.inkMuted,
                            style = KanaType.body,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = KanaType.body.copy(color = palette.inkPrimary),
                        cursorBrush = SolidColor(palette.brandInk),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                    )
                }

                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(KanaSpacing.minTouchTarget)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onClearQuery),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(KanaSpacing.xxl)
                                .clip(CircleShape)
                                .background(palette.elevatedL2),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = KanaIcons.Close,
                                contentDescription = "Clear search",
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(KanaSpacing.md),
                            )
                        }
                    }
                }
            }
        }

        DetachedGlassCircleButton(
            icon = KanaIcons.Close,
            contentDescription = "Dismiss search",
            onClick = onClose,
        )
    }
}
