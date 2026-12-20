package app.kana.learn.ui.lesson

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import app.kana.learn.data.CurriculumRepository
import app.kana.learn.engine.SmartStudyPlanner
import app.kana.learn.model.CompanionProfile
import app.kana.learn.model.ConfusionEntry
import app.kana.learn.model.KanaAssets
import app.kana.learn.model.LessonMode
import app.kana.learn.model.LessonSessionState
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.HankoStamp
import app.kana.learn.ui.components.InsetGroupedRow
import app.kana.learn.ui.components.InsetGroupedSection
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.components.WashiBackground
import app.kana.learn.ui.components.WashiPattern
import app.kana.learn.ui.lottie.CastMember
import app.kana.learn.ui.lottie.CastReaction
import app.kana.learn.ui.lottie.CastStageView
import app.kana.learn.ui.lottie.KanaLottieAssets
import app.kana.learn.ui.lottie.KanaLottieView
import app.kana.learn.ui.lottie.rememberEffectiveReduceMotion
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaMotion
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.tabular
import kotlinx.coroutines.delay

/**
 * Lesson completion view combining the open Reward Treasure Chest Lottie, cheering CastStageView,
 * vermilion Hanko stamp, SmartStudyPlanner FSRS-5 graduation summary, and immediate Continue CTA.
 */
@Composable
fun LessonCompleteView(
    session: LessonSessionState,
    companion: CompanionProfile,
    onDone: () -> Unit,
    onRetry: (() -> Unit)? = null,
    repo: CurriculumRepository? = null,
    confusions: List<ConfusionEntry> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = rememberEffectiveReduceMotion()
    val scrollState = rememberScrollState()
    val graduation = remember(session, repo, confusions) { SmartStudyPlanner.buildGraduationSummary(session, repo, confusions) }
    val totalAnswered = (session.correctCount + session.wrongCount).coerceAtLeast(1)
    val accuracyPct = graduation.accuracyPct
    val earnedXp = session.correctCount * 10 + 25
    val bestCombo = maxOf(session.maxCombo, session.comboStreak, session.combo)
    val innerRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)

    var shownXp by remember(session.unitId, session.finished) { mutableIntStateOf(if (reduceMotion) earnedXp else 0) }
    var shownAcc by remember(session.unitId, session.finished) { mutableIntStateOf(if (reduceMotion) accuracyPct else 0) }
    var shownCombo by remember(session.unitId, session.finished) { mutableIntStateOf(if (reduceMotion) bestCombo else 0) }

    LaunchedEffect(session.unitId, session.finished, reduceMotion) {
        scrollState.scrollTo(0)
        if (reduceMotion) {
            shownXp = earnedXp; shownAcc = accuracyPct; shownCombo = bestCombo
        } else {
            delay(KanaMotion.COMPLETE_XP_DELAY_MS); shownXp = earnedXp
            delay(KanaMotion.COMPLETE_METRIC_STEP_MS); shownAcc = accuracyPct
            delay(KanaMotion.COMPLETE_METRIC_STEP_MS); shownCombo = bestCombo
        }
    }

    val gateFailed = session.mode == LessonMode.KATAKANA_GATE && session.gatePassed == false
    val headingText = when {
        session.mode == LessonMode.DIAGNOSTIC -> "Baseline complete"
        session.mode == LessonMode.KATAKANA_GATE && session.gatePassed == true -> "Gate cleared"
        gateFailed -> "Not quite yet"
        session.mode == LessonMode.SPEED_ROUND -> "Time is up"
        else -> "Lesson done"
    }
    val stamp = when {
        session.mode == LessonMode.KATAKANA_GATE && session.gatePassed == true -> "合格"
        gateFailed -> "再"
        else -> "済"
    }
    val quip = remember(companion.id, accuracyPct, gateFailed) {
        val pool = when {
            gateFailed -> listOf("Needs 95%+ accuracy under 3.0s. Your misses went back to review.")
            accuracyPct >= 90 -> companion.voice.finishQuips.strong
            accuracyPct >= 70 -> companion.voice.finishQuips.steady
            else -> companion.voice.finishQuips.rough
        }
        pool.firstOrNull() ?: "Session recorded."
    }
    val earnedBadges = remember(session.newlyUnlockedBadgeIds) {
        val ids = session.newlyUnlockedBadgeIds.toSet()
        KanaAssets.BADGES.filter { it.id in ids }
    }
    val castMember = CastMember.fromId(companion.id)

    WashiBackground(modifier = modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
                ) {
                    StudyPlate(
                        elevated = false,
                        cornerRadius = KanaRadii.card,
                        contentPadding = PaddingValues(KanaSpacing.lg),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
                        ) {
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md)) {
                                    CastStageView(
                                        member = castMember,
                                        reaction = if (gateFailed) CastReaction.MISS else CastReaction.CELEBRATE,
                                        modifier = Modifier.size(KanaSpacing.castAvatarHero),
                                        contentDescription = "${castMember.displayName} lesson celebration",
                                    )
                                    KanaLottieView(
                                        assetName = KanaLottieAssets.REWARD_TREASURE_CHEST,
                                        marker = if (gateFailed) KanaLottieAssets.MARKER_IDLE else KanaLottieAssets.MARKER_CELEBRATE,
                                        reduceMotionProgress = if (gateFailed) 0f else KanaLottieAssets.REWARD_CHEST_OPEN_PROGRESS,
                                        accessibilityLabel = "Reward chest",
                                        modifier = Modifier.size(KanaSpacing.castAvatarHero),
                                    )
                                }
                                HankoStamp(
                                    text = stamp,
                                    size = KanaSpacing.hankoDefaultSize,
                                    animateIn = true,
                                    rotationDeg = -10f,
                                    modifier = Modifier.align(Alignment.TopEnd),
                                )
                            }
                            Text(headingText, color = palette.inkPrimary, style = KanaType.largeTitle, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
                            Text(session.title, color = palette.inkSecondary, style = KanaType.subhead, textAlign = TextAlign.Center)
                        }
                    }

                    StudyPlate(
                        elevated = false,
                        cornerRadius = KanaRadii.card,
                        contentPadding = PaddingValues(KanaSpacing.md),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.md)) {
                            Text(quip, color = palette.inkPrimary, style = KanaType.subhead)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm)) {
                                RollingMetricTile("XP", shownXp, "Earned", palette.brandInk, innerRadius, Modifier.weight(1f), prefix = "+")
                                RollingMetricTile("Accuracy", shownAcc, "${session.correctCount}/$totalAnswered", if (accuracyPct >= 80) palette.ankiReviewGreen else palette.amber, innerRadius, Modifier.weight(1f), suffix = "%")
                                RollingMetricTile("Pace", shownCombo, graduation.medianSecondsLabel, palette.ankiNewBlue, innerRadius, Modifier.weight(1f), suffix = "x")
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(innerRadius)).background(palette.elevatedL2).padding(KanaSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs),
                            ) {
                                val cardWord = if (graduation.newlyQueuedCount == 1) "card" else "cards"
                                Text(
                                    text = if (graduation.newlyQueuedCount > 0) "${graduation.newlyQueuedCount} review $cardWord · Next check: ${graduation.nextCheckLabel}" else "Next check: ${graduation.nextCheckLabel}",
                                    color = palette.inkPrimary,
                                    style = KanaType.footnote.copy(fontWeight = FontWeight.Bold).tabular(),
                                )
                                Text(graduation.graduationNote, color = palette.inkSecondary, style = KanaType.footnote)
                            }
                        }
                    }

                    session.newlyUnlockedSticker?.takeIf { it.isNotBlank() }?.let { sticker ->
                        StudyPlate(elevated = false, cornerRadius = KanaRadii.card, contentPadding = PaddingValues(KanaSpacing.md), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md)) {
                                KanaAssetImage(drawableName = sticker, contentDescription = "Chapter sticker earned", modifier = Modifier.size(KanaSpacing.badgeHeroWell), contentScale = ContentScale.Fit, cornerRadius = innerRadius, fallbackLabel = "Sticker")
                                Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
                                    Text("Chapter sticker earned", color = palette.brandInk, style = KanaType.headline)
                                    Text("Added to your Keepsakes shelf.", color = palette.inkSecondary, style = KanaType.subhead)
                                }
                            }
                        }
                    }

                    if (earnedBadges.isNotEmpty()) {
                        InsetGroupedSection(
                            header = "New keepsakes",
                            cornerRadius = KanaRadii.card,
                            headerTrailing = { Text("${earnedBadges.size}", color = palette.inkMuted, style = KanaType.footnote.tabular()) },
                        ) {
                            earnedBadges.forEachIndexed { idx, badge ->
                                InsetGroupedRow(
                                    title = badge.title,
                                    subtitle = badge.requirement,
                                    leading = { KanaAssetImage(drawableName = badge.drawableName, contentDescription = badge.title, modifier = Modifier.size(KanaSpacing.searchIconBox), contentScale = ContentScale.Fit, cornerRadius = KanaRadii.badge, fallbackLabel = badge.title.take(2)) },
                                    showDivider = idx < earnedBadges.lastIndex,
                                    dividerLeadingInset = KanaSpacing.hairlineTextInset,
                                )
                            }
                        }
                    }

                    if (session.missesSummary.isNotEmpty()) {
                        EnrolledCardSummarySection("Back in review", session.missesSummary.size, "Missed cards reset to intraday Learning steps so they stick.", palette.ankiLearnRed, session.missesSummary)
                    }
                    if (session.enrolledCardLabels.isNotEmpty()) {
                        EnrolledCardSummarySection("Added to review", session.enrolledCardLabels.size, "Queued in your Review tab under bidirectional FSRS-5 scheduling.", palette.ankiNewBlue, session.enrolledCardLabels)
                    }
                    Spacer(modifier = Modifier.height(KanaSpacing.md))
                }

                Box(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(KanaSpacing.xxl).background(Brush.verticalGradient(listOf(Color.Transparent, palette.canvas))))
            }

            Column(modifier = Modifier.fillMaxWidth().background(palette.canvas)) {
                HorizontalDivider(thickness = KanaSpacing.hairline, color = palette.divider)
                val doneText = if (session.mode == LessonMode.DIAGNOSTIC) "Open Home" else "Continue"
                if (gateFailed && onRetry != null) {
                    AdaptiveAccessibilityRow(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.md),
                        horizontalSpacing = KanaSpacing.smPlus,
                        verticalSpacing = KanaSpacing.sm,
                        leadingWeight = 1f,
                        trailingWeight = 1.3f,
                        leadingContent = { TactileBevelTextButton("Try again", onRetry, Modifier.fillMaxWidth(), KanaButtonTone.SURFACE_ELEVATED) },
                        trailingContent = { TactileBevelTextButton(doneText, onDone, Modifier.fillMaxWidth(), KanaButtonTone.BRAND_YUZU) },
                    )
                } else {
                    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.md)) {
                        TactileBevelTextButton(doneText, onDone, Modifier.fillMaxWidth(), KanaButtonTone.BRAND_YUZU)
                    }
                }
            }
        }
    }
}
