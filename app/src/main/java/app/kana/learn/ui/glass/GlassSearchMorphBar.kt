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
import androidx.compose.ui.unit.dp
import app.kana.learn.model.NavTab
import app.kana.learn.ui.components.KanaSprings
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalReduceMotion

/**
 * Apple iOS-26 morphing bottom dock transitioning cleanly between:
 * - Collapsed: [4-Tab Liquid Glass Capsule (Today, Path, Review, Library)] + 10dp + (48dp Search circle)
 * - Expanded:  [Full-width Liquid Glass Search pill + inline Clear] + 10dp + (48dp Close X circle)
 *
 * Docked above the soft keyboard via [imePadding] and [navigationBarsPadding]. The ENTIRE search pill
 * intercepts pointer clicks and routes focus directly to [focusRequester] with zero click-through leaks.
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
    val reduceMotion = LocalReduceMotion.current
    val density = LocalDensity.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val navHeight = if (density.fontScale >= 1.25f) 72.dp else 60.dp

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
            height = navHeight + 38.dp,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        AnimatedContent(
            targetState = isSearchExpanded,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 10.dp),
            transitionSpec = {
                if (reduceMotion) {
                    (fadeIn(tween(180)) togetherWith fadeOut(tween(140)))
                        .using(SizeTransform(clip = false))
                } else {
                    val enter = fadeIn(tween(160)) + scaleIn(
                        initialScale = 0.96f,
                        animationSpec = KanaSprings.navPill,
                    )
                    val exit = fadeOut(tween(120)) + scaleOut(
                        targetScale = 0.96f,
                        animationSpec = tween(120),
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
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

/**
 * Standalone expanded iOS-26 Liquid Glass search row:
 * [Full-width Search pill + inline Clear] + 10dp + (48dp Close X circle).
 * Intercepts all pointer events across the entire search pill and focuses [focusRequester].
 */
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
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .clickable(
                    interactionSource = pillTapInteraction,
                    indication = null,
                    onClick = focusSearchInput,
                ),
            cornerRadius = 999.dp,
            bezelWidthDp = 10.dp,
            refractStrength = 0.45f,
            dispersion = 0f,
            elevation = 8.dp,
            contentPadding = PaddingValues(start = 16.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = KanaIcons.Search,
                    contentDescription = null,
                    tint = palette.inkSecondary,
                    modifier = Modifier.size(18.dp),
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 44.dp),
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
                        cursorBrush = SolidColor(palette.vermilion),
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
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onClearQuery),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(palette.elevatedL2),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = KanaIcons.Close,
                                contentDescription = "Clear search",
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(12.dp),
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
