package app.kana.learn.ui.review

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.model.CardFlag
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.ReviewUiState
import app.kana.learn.ui.components.InsetGroupedSection
import app.kana.learn.ui.components.IosSheetGrabber
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.KanaSprings
import app.kana.learn.ui.components.RollingCounterText
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.concentricRadius
import app.kana.learn.ui.glass.LiquidGlassHeaderPill
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.tabular
import kotlinx.coroutines.delay

@Composable
internal fun ReviewStudioHeader(
    state: ReviewUiState,
    activeDeckTitle: String,
    slowMode: Boolean,
    onSelectDeck: (String) -> Unit,
    onOpenStats: () -> Unit,
    onUndo: () -> Unit,
    onToggleFurigana: () -> Unit,
    onToggleSlow: () -> Unit,
    onBuryCard: () -> Unit,
    onSuspendCard: () -> Unit,
    onSetFlag: (CardFlag) -> Unit,
) {
    val palette = KanaThemeTokens.palette
    var showDeckMenu by remember { mutableStateOf(false) }
    var showActionsMenu by remember { mutableStateOf(false) }
    val card = state.currentCard

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            LiquidGlassHeaderPill(
                onClick = { showDeckMenu = true },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    text = activeDeckTitle,
                    color = palette.inkPrimary,
                    style = KanaType.subhead.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Icon(
                    imageVector = KanaIcons.ChevronDown,
                    contentDescription = "Switch deck",
                    tint = palette.inkSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }

            DropdownMenu(
                expanded = showDeckMenu,
                onDismissRequest = { showDeckMenu = false },
                containerColor = palette.studyPlateElevated,
            ) {
                state.decks.forEach { deck ->
                    val selected = deck.id == state.activeDeckId
                    val reviewBucket = if (deck.newCount + deck.learningCount + deck.reviewDueCount == 0 && deck.dueCount > 0) {
                        deck.dueCount
                    } else {
                        deck.reviewDueCount
                    }
                    DropdownMenuItem(
                        text = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = deck.title,
                                    color = if (selected) palette.vermilion else palette.inkPrimary,
                                    style = KanaType.subhead.copy(
                                        fontFamily = ZenMaruFamily,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${deck.newCount}",
                                        color = palette.ankiNewBlue,
                                        style = KanaType.footnote.tabular(),
                                    )
                                    Text(
                                        text = "${deck.learningCount}",
                                        color = palette.ankiLearnRed,
                                        style = KanaType.footnote.tabular(),
                                    )
                                    Text(
                                        text = "$reviewBucket",
                                        color = palette.ankiReviewGreen,
                                        style = KanaType.footnote.tabular(),
                                    )
                                }
                            }
                        },
                        onClick = {
                            showDeckMenu = false
                            onSelectDeck(deck.id)
                        },
                    )
                }
            }
        }

        HeaderIconAction(KanaIcons.ChartBars, "Review stats", true, onOpenStats)

        HeaderIconAction(KanaIcons.Undo, "Undo last grade", state.canUndo, onUndo)

        Box {
            HeaderIconAction(KanaIcons.More, "Card actions", card != null) { showActionsMenu = true }
            DropdownMenu(
                expanded = showActionsMenu,
                onDismissRequest = { showActionsMenu = false },
                containerColor = palette.studyPlateElevated,
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (state.showFurigana) "Hide furigana" else "Show furigana",
                            color = palette.inkPrimary,
                            style = KanaType.subhead,
                        )
                    },
                    onClick = {
                        showActionsMenu = false
                        onToggleFurigana()
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (slowMode) "Normal speed (1.0x)" else "Slow audio (0.75x)",
                            color = palette.inkPrimary,
                            style = KanaType.subhead,
                        )
                    },
                    onClick = {
                        showActionsMenu = false
                        onToggleSlow()
                    },
                )
                HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
                CardFlag.entries.forEach { flag ->
                    val active = card?.flag == flag.code
                    DropdownMenuItem(
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(flagTintColor(flag, palette)),
                                )
                                Text(
                                    text = if (flag == CardFlag.NONE) "Clear flag" else "Flag ${flag.label}",
                                    color = if (active) palette.vermilion else palette.inkPrimary,
                                    style = KanaType.subhead.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    ),
                                )
                            }
                        },
                        onClick = {
                            showActionsMenu = false
                            onSetFlag(flag)
                        },
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Bury until tomorrow",
                            color = palette.inkPrimary,
                            style = KanaType.subhead,
                        )
                    },
                    onClick = {
                        showActionsMenu = false
                        onBuryCard()
                    },
                )
                // Physically separate destructive action at bottom of menu with red semantic ink
                HorizontalDivider(
                    modifier = Modifier.padding(top = 4.dp),
                    thickness = 0.5.dp,
                    color = palette.divider,
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Suspend card",
                            color = palette.ankiLearnRed,
                            style = KanaType.subhead.copy(fontWeight = FontWeight.Bold),
                        )
                    },
                    onClick = {
                        showActionsMenu = false
                        onSuspendCard()
                    },
                )
            }
        }
    }
}

@Composable
internal fun AnkiThreeCounterStrip(
    newCount: Int,
    learningCount: Int,
    reviewCount: Int,
    activeBucket: String,
    onOpenGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.studyPlate)
            .padding(start = 6.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AnkiBucketChip(
            label = "New",
            count = newCount,
            accentColor = palette.ankiNewBlue,
            softColor = palette.ankiNewBlueSoft,
            active = activeBucket == "new",
            modifier = Modifier.weight(1f),
        )
        AnkiBucketChip(
            label = "Learn",
            count = learningCount,
            accentColor = palette.ankiLearnRed,
            softColor = palette.ankiLearnRedSoft,
            active = activeBucket == "learning",
            modifier = Modifier.weight(1f),
        )
        AnkiBucketChip(
            label = "Due",
            count = reviewCount,
            accentColor = palette.ankiReviewGreen,
            softColor = palette.ankiReviewGreenSoft,
            active = activeBucket == "review",
            modifier = Modifier.weight(1f),
        )

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(palette.canvasAlt)
                .clickable(role = Role.Button, onClick = onOpenGuide)
                .semantics { contentDescription = "How Anki scheduling works" },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "?",
                color = palette.inkSecondary,
                style = KanaType.headline,
            )
        }
    }
}

@Composable
private fun AnkiBucketChip(
    label: String,
    count: Int,
    accentColor: Color,
    softColor: Color,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current

    val pillBg by animateColorAsState(
        targetValue = if (active) softColor else Color.Transparent,
        animationSpec = KanaSprings.snappyOrFade(reduceMotion),
        label = "ankiBucketBg",
    )
    val underlineWidth by animateDpAsState(
        targetValue = if (active) 28.dp else 0.dp,
        animationSpec = KanaSprings.snappyOrFade(reduceMotion),
        label = "ankiBucketUnderline",
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(pillBg)
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .semantics {
                contentDescription = if (active) {
                    "$label queue: $count, active card"
                } else {
                    "$label queue: $count"
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = label,
                color = if (active) accentColor else palette.inkSecondary,
                style = KanaType.caption1.copy(
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                ),
                maxLines = 1,
            )
            RollingCounterText(
                count = count,
                color = accentColor,
                style = KanaType.subhead.copy(
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Bold,
                ).tabular(),
            )
        }
        Box(
            modifier = Modifier
                .width(underlineWidth)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(accentColor),
        )
    }
}

@Composable
private fun HeaderIconAction(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(palette.studyPlate)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) palette.inkPrimary else palette.inkMuted.copy(alpha = 0.42f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
internal fun ReviewLearningCooldownState(
    readyAtMs: Long,
    pendingCount: Int,
    onStudyAheadNow: () -> Unit,
    onOpenPath: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    var nowMs by remember(readyAtMs) { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(readyAtMs) {
        while (true) {
            nowMs = System.currentTimeMillis()
            if (nowMs >= readyAtMs) break
            delay(1000L)
        }
    }

    val remainingSec = ((readyAtMs - nowMs).coerceAtLeast(0L) / 1000L).toInt()
    val minutes = remainingSec / 60
    val seconds = remainingSec % 60
    val countdownText = "$minutes:${seconds.toString().padStart(2, '0')}"
    val cardWord = if (pendingCount == 1) "card" else "cards"

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        StudyPlate(
            elevated = false,
            cornerRadius = 24.dp,
            contentPadding = PaddingValues(22.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.ankiLearnRedSoft)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = "$pendingCount learning $cardWord cooling down · $countdownText",
                        color = palette.ankiLearnRed,
                        style = KanaType.subhead.copy(
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Bold,
                        ).tabular(),
                    )
                }

                Text(
                    text = "Spacing strengthens recall",
                    color = palette.inkPrimary,
                    style = KanaType.title2,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = "Anki pauses briefly before repeating an intraday learning card so you retrieve it from real memory instead of echoing the answer you just saw.",
                    color = palette.inkSecondary,
                    style = KanaType.subhead,
                    textAlign = TextAlign.Center,
                )

                SpringKeycap(
                    onClick = onStudyAheadNow,
                    containerColor = palette.vermilion,
                    contentColor = Color.White,
                    borderColor = Color.Transparent,
                    cornerRadius = 999.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text(
                        text = "Study ahead now",
                        color = Color.White,
                        style = KanaType.headline,
                    )
                }

                SpringKeycap(
                    onClick = onOpenPath,
                    containerColor = palette.canvasAlt,
                    contentColor = palette.inkPrimary,
                    borderColor = Color.Transparent,
                    cornerRadius = 999.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Text(
                        text = "Open Path",
                        color = palette.inkPrimary,
                        style = KanaType.subhead.copy(
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
internal fun ReviewEmptyState(
    isEmptyDeck: Boolean,
    reviewsToday: Int,
    deckTitle: String,
    onOpenPath: () -> Unit,
    onStartSpeedRound: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val imageRadius = concentricRadius(24.dp, 8.dp)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        StudyPlate(
            elevated = false,
            cornerRadius = 24.dp,
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KanaAssetImage(
                    drawableName = if (isEmptyDeck) KanaAssets.ERR_EMPTY_DECK else KanaAssets.EMPTY_REVIEWS,
                    contentDescription = if (isEmptyDeck) {
                        "Empty deck box waiting for new study cards"
                    } else {
                        "Cleared wooden flashcard box and warm matcha cup"
                    },
                    contentScale = ContentScale.Crop,
                    cornerRadius = imageRadius,
                    fallbackLabel = if (isEmptyDeck) "Empty deck" else "Caught up",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp),
                )

                if (!isEmptyDeck && reviewsToday > 0) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.ankiReviewGreenSoft)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = "$reviewsToday reviewed today",
                            color = palette.ankiReviewGreen,
                            style = KanaType.footnote.tabular(),
                        )
                    }
                }

                Text(
                    text = if (isEmptyDeck) "No cards in $deckTitle yet" else "Caught up for today",
                    color = palette.inkPrimary,
                    style = KanaType.title2,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = if (isEmptyDeck) {
                        "Finish a lesson on Path or import an .apkg deck in Settings to fill this queue."
                    } else {
                        "All scheduled cards are complete. Next reviews surface right before memory fades."
                    },
                    color = palette.inkSecondary,
                    style = KanaType.subhead,
                    textAlign = TextAlign.Center,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (!isEmptyDeck) {
                        SpringKeycap(
                            onClick = onStartSpeedRound,
                            containerColor = palette.canvasAlt,
                            contentColor = palette.inkPrimary,
                            borderColor = Color.Transparent,
                            cornerRadius = 16.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                        ) {
                            Text(
                                text = "60s Sprint",
                                color = palette.inkPrimary,
                                style = KanaType.subhead.copy(
                                    fontFamily = ZenMaruFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }
                    SpringKeycap(
                        onClick = onOpenPath,
                        containerColor = palette.vermilion,
                        contentColor = Color.White,
                        borderColor = Color.Transparent,
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                    ) {
                        Text(
                            text = "Open Path",
                            color = Color.White,
                            style = KanaType.subhead.copy(
                                fontFamily = ZenMaruFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AnkiSchedulingGuideSheet(
    onDismiss: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = palette.canvas,
        contentColor = palette.inkPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            IosSheetGrabber()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "How Anki scheduling works",
                        color = palette.inkPrimary,
                        style = KanaType.title2,
                    )
                    Text(
                        text = "FSRS-5 spaced repetition with intraday learning steps",
                        color = palette.inkSecondary,
                        style = KanaType.footnote,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.studyPlate)
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = KanaIcons.Close,
                        contentDescription = "Close scheduling guide",
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            InsetGroupedSection(
                header = "The 3 queue counters",
                footer = "Cards move from New to Learning (1m, 10m), then Review (days), and Relearning after a miss.",
            ) {
                GuideBucketRow(
                    pill = "New",
                    accent = palette.ankiNewBlue,
                    soft = palette.ankiNewBlueSoft,
                    body = "Cards you have never graded before, capped daily so your queue stays calm.",
                    showDivider = true,
                )
                GuideBucketRow(
                    pill = "Learn",
                    accent = palette.ankiLearnRed,
                    soft = palette.ankiLearnRedSoft,
                    body = "Short-term intraday steps (1m, 10m) for brand-new cards and recently missed cards.",
                    showDivider = true,
                )
                GuideBucketRow(
                    pill = "Due",
                    accent = palette.ankiReviewGreen,
                    soft = palette.ankiReviewGreenSoft,
                    body = "Graduated cards scheduled days or weeks out at a 90% target recall rate.",
                    showDivider = false,
                )
            }

            InsetGroupedSection(
                header = "What each grade button does",
            ) {
                GuideBucketRow(
                    pill = "Again",
                    accent = palette.ankiLearnRed,
                    soft = palette.ankiLearnRedSoft,
                    body = "Resets to Step 1 (1m) or sends a review card to Relearning so you lock it in today.",
                    showDivider = true,
                )
                GuideBucketRow(
                    pill = "Hard",
                    accent = palette.amber,
                    soft = palette.amberSoft,
                    body = "Holds the current learning step (6m) or brings the next review closer than normal.",
                    showDivider = true,
                )
                GuideBucketRow(
                    pill = "Good",
                    accent = palette.ankiReviewGreen,
                    soft = palette.ankiReviewGreenSoft,
                    body = "Advances to Step 2 (10m), graduates into multi-day Review, or targets 90% recall.",
                    showDivider = true,
                )
                GuideBucketRow(
                    pill = "Easy",
                    accent = palette.ankiNewBlue,
                    soft = palette.ankiNewBlueSoft,
                    body = "Graduates immediately (4d) or boosts your next review interval further out.",
                    showDivider = false,
                )
            }
        }
    }
}

@Composable
private fun GuideBucketRow(
    pill: String,
    accent: Color,
    soft: Color,
    body: String,
    showDivider: Boolean,
) {
    val palette = KanaThemeTokens.palette
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 64.dp)
                    .clip(CircleShape)
                    .background(soft)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = pill,
                    color = accent,
                    style = KanaType.footnote.copy(fontWeight = FontWeight.Bold),
                )
            }
            Text(
                text = body,
                color = palette.inkPrimary,
                style = KanaType.subhead,
                modifier = Modifier.weight(1f),
            )
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 90.dp),
                thickness = 0.5.dp,
                color = palette.divider,
            )
        }
    }
}
