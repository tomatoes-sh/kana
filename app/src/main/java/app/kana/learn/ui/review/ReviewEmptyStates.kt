package app.kana.learn.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.lottie.CastMember
import app.kana.learn.ui.lottie.CastReaction
import app.kana.learn.ui.lottie.CastStageView
import app.kana.learn.ui.motion.RollingNumberText
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaMotion
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.ZenMaruFamily
import app.kana.learn.ui.theme.tabular
import kotlinx.coroutines.delay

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
            delay(KanaMotion.TIMER_TICK_MS)
        }
    }
    val sec = ((readyAtMs - nowMs).coerceAtLeast(0L) / 1000L).toInt()
    val mins = (sec / 60).coerceAtLeast(1)
    val countdown = "${sec / 60}:${(sec % 60).toString().padStart(2, '0')}"
    val cardWord = if (pendingCount == 1) "card" else "cards"
    val heading = if (sec <= 0) "Learning card ready now" else "Next learning card in ${mins}m"

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        StudyPlate(
            elevated = false,
            cornerRadius = KanaRadii.sheet,
            contentPadding = PaddingValues(KanaSpacing.xl),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
            ) {
                CastStageView(
                    member = CastMember.POKO,
                    reaction = CastReaction.IDLE,
                    contentDescription = "Poko waiting between review steps",
                    modifier = Modifier.size(KanaSpacing.castAvatarEmpty),
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.ankiLearnRedSoft)
                        .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.xs),
                ) {
                    Text(
                        text = if (sec <= 0) "$pendingCount learning $cardWord ready" else "$pendingCount learning $cardWord · $countdown",
                        color = palette.ankiLearnRed,
                        style = KanaType.subhead.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold).tabular(),
                    )
                }
                Text(
                    text = heading,
                    color = palette.inkPrimary,
                    style = KanaType.title2.tabular(),
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Short spacing lets your memory reset before you pull the reading back.",
                    color = palette.inkSecondary,
                    style = KanaType.subhead,
                    textAlign = TextAlign.Center,
                )
                TactileBevelTextButton(
                    text = "Review ahead",
                    onClick = onStudyAheadNow,
                    tone = KanaButtonTone.SURFACE_ELEVATED,
                    cornerRadius = KanaRadii.pill,
                    modifier = Modifier.fillMaxWidth(),
                )
                TactileBevelTextButton(
                    text = "Open Path",
                    onClick = onOpenPath,
                    tone = KanaButtonTone.SURFACE_NEUTRAL,
                    cornerRadius = KanaRadii.pill,
                    modifier = Modifier.fillMaxWidth(),
                )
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
    onOpenDeckPicker: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        StudyPlate(
            elevated = false,
            cornerRadius = KanaRadii.sheet,
            contentPadding = PaddingValues(KanaSpacing.xl),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
            ) {
                if (isEmptyDeck) {
                    CastStageView(
                        member = CastMember.POKO,
                        reaction = CastReaction.IDLE,
                        contentDescription = "Poko beside an empty deck box",
                        modifier = Modifier.size(KanaSpacing.castAvatarEmpty),
                    )
                } else {
                    CastStageView(
                        member = CastMember.HACHI,
                        reaction = CastReaction.CELEBRATE,
                        contentDescription = "Hachi celebrating clear review queue",
                        modifier = Modifier.size(KanaSpacing.castAvatarEmpty),
                    )
                }

                if (!isEmptyDeck && reviewsToday > 0) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.ankiReviewGreenSoft)
                            .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RollingNumberText(
                            value = reviewsToday,
                            color = palette.ankiReviewGreen,
                            style = KanaType.footnote,
                            suffix = " reviewed today",
                        )
                    }
                }

                Text(
                    text = if (isEmptyDeck) "Deck has no active cards" else "Reviews clear for today",
                    color = palette.inkPrimary,
                    style = KanaType.title2,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (isEmptyDeck) {
                        "$deckTitle is empty. Switch to another deck or import an .apkg file in Settings."
                    } else {
                        "Your FSRS queue is empty. Take a unit on the Path or rest until tomorrow."
                    },
                    color = palette.inkSecondary,
                    style = KanaType.subhead,
                    textAlign = TextAlign.Center,
                )

                if (isEmptyDeck) {
                    TactileBevelTextButton(
                        text = "Switch deck",
                        onClick = onOpenDeckPicker,
                        tone = KanaButtonTone.BRAND_YUZU,
                        cornerRadius = KanaRadii.pill,
                        modifier = Modifier.fillMaxWidth().padding(top = KanaSpacing.xs),
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = KanaSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
                    ) {
                        TactileBevelTextButton("Open Path", onOpenPath, Modifier.fillMaxWidth(), KanaButtonTone.BRAND_YUZU, cornerRadius = KanaRadii.pill)
                        TactileBevelTextButton("Run 60s sprint", onStartSpeedRound, Modifier.fillMaxWidth(), KanaButtonTone.SURFACE_ELEVATED, cornerRadius = KanaRadii.pill)
                    }
                }
            }
        }
    }
}
