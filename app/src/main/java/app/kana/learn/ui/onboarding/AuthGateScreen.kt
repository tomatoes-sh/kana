package app.kana.learn.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import app.kana.learn.sync.CloudSyncUiState
import app.kana.learn.sync.SyncStatus
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.KanaDangerBanner
import app.kana.learn.ui.components.KanaWordmark
import app.kana.learn.ui.components.TactileBevelButton
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.components.WashiBackground
import app.kana.learn.ui.components.WashiPattern
import app.kana.learn.ui.components.staggeredSpringReveal
import app.kana.learn.ui.glass.ScrollEdge
import app.kana.learn.ui.glass.ScrollEdgeFadeApron
import app.kana.learn.ui.icons.CandyEmblem
import app.kana.learn.ui.icons.CandyEmblemKind
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.lottie.CastMember
import app.kana.learn.ui.lottie.CastReaction
import app.kana.learn.ui.lottie.CastStageView
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType

private data class SyncBenefitSpec(
    val emblem: CandyEmblemKind,
    val title: String,
    val body: String,
)

private val AUTH_SYNC_BENEFITS = listOf(
    SyncBenefitSpec(
        emblem = CandyEmblemKind.DECK_BOX,
        title = "FSRS-5 cards and custom decks",
        body = "Saves every review interval, lapse count, and imported .apkg deck.",
    ),
    SyncBenefitSpec(
        emblem = CandyEmblemKind.LOOKALIKE_MIRROR,
        title = "Kana mastery and personal notes",
        body = "Keeps L0 to L5 levels, mix-up heatmaps, and your own mnemonics safe.",
    ),
    SyncBenefitSpec(
        emblem = CandyEmblemKind.CHEST,
        title = "Offline study with auto sync",
        body = "Study anywhere with 2,005 bundled MP3s and sync whenever online.",
    ),
)

/**
 * Dedicated first-launch Google Sign-In screen with a zero-coercion "Continue offline" exit.
 * Obeys Gate 1-6 token discipline (4 UI sizes, exact V11 20-12=8dp concentric radii, >=48dp targets).
 */
@Composable
fun AuthGateScreen(
    cloudSync: CloudSyncUiState,
    onContinueWithGoogle: () -> Unit,
    onContinueOffline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    val innerTileRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)
    val isInitialSyncing = cloudSync.user != null && cloudSync.status == SyncStatus.SYNCING
    val isBusy = cloudSync.signInInProgress || isInitialSyncing
    val primaryLabel = when {
        isInitialSyncing -> "Syncing progress..."
        cloudSync.signInInProgress -> "Signing in..."
        else -> "Continue with Google"
    }

    WashiBackground(modifier = modifier.fillMaxSize(), pattern = WashiPattern.SEIGAIHA) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = KanaSpacing.lg)
                        .padding(top = KanaSpacing.sm, bottom = KanaSpacing.section),
                    verticalArrangement = Arrangement.spacedBy(KanaSpacing.lg),
                ) {
                    AdaptiveAccessibilityRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalSpacing = KanaSpacing.sm,
                        verticalSpacing = KanaSpacing.xs,
                        leadingContent = {
                            KanaWordmark(compact = true, showSubtitle = false)
                        },
                        trailingContent = {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.studyPlate)
                                    .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
                            ) {
                                Icon(
                                    imageVector = KanaIcons.CloudSync,
                                    contentDescription = null,
                                    tint = palette.brandInk,
                                    modifier = Modifier.size(KanaSpacing.iconSm),
                                )
                                Text(
                                    text = "Cloud sync",
                                    color = palette.inkSecondary,
                                    style = KanaType.footnote,
                                    maxLines = if (isAx) Int.MAX_VALUE else 1,
                                )
                            }
                        },
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus)) {
                        CastStageView(
                            member = CastMember.HACHI,
                            reaction = CastReaction.IDLE,
                            modifier = Modifier.size(KanaSpacing.castAvatarCard),
                            contentDescription = "Hachi the Shiba study guide",
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
                            Text(
                                text = "Save your Japanese progress",
                                color = palette.inkPrimary,
                                style = KanaType.largeTitle,
                                modifier = Modifier.semantics { heading() },
                            )
                            Text(
                                text = "Sign in with Google to back up FSRS cards, kana mastery, streaks, and notes across phones.",
                                color = palette.inkSecondary,
                                style = KanaType.subhead,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(KanaRadii.card))
                            .background(palette.studyPlate),
                    ) {
                        AUTH_SYNC_BENEFITS.forEachIndexed { idx, spec ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .staggeredSpringReveal(index = idx, key = "auth_benefit_${spec.title}")
                                    .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.md)
                                    .semantics(mergeDescendants = true) {},
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(KanaSpacing.emblemTileSize)
                                        .clip(RoundedCornerShape(innerTileRadius))
                                        .background(palette.elevatedL2),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CandyEmblem(kind = spec.emblem, size = KanaSpacing.section)
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs),
                                ) {
                                    Text(
                                        text = spec.title,
                                        color = palette.inkPrimary,
                                        style = KanaType.headline,
                                    )
                                    Text(
                                        text = spec.body,
                                        color = palette.inkSecondary,
                                        style = KanaType.subhead,
                                    )
                                }
                            }
                            if (idx < AUTH_SYNC_BENEFITS.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = KanaSpacing.hairlineEmblemInset),
                                    thickness = KanaSpacing.hairline,
                                    color = palette.divider,
                                )
                            }
                        }
                    }
                }

                ScrollEdgeFadeApron(
                    edge = ScrollEdge.Bottom,
                    height = KanaSpacing.searchIconBox,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.canvas)
                    .navigationBarsPadding(),
            ) {
                HorizontalDivider(thickness = KanaSpacing.hairline, color = palette.divider)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = KanaSpacing.lg, vertical = KanaSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(KanaSpacing.smPlus),
                ) {
                    cloudSync.errorMessage?.let { errorMsg ->
                        KanaDangerBanner(
                            message = errorMsg,
                            cornerRadius = KanaRadii.control,
                        )
                    }

                    TactileBevelButton(
                        onClick = onContinueWithGoogle,
                        tone = KanaButtonTone.BRAND_YUZU,
                        cornerRadius = KanaRadii.control,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = KanaSpacing.buttonTallHeight),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
                        ) {
                            Icon(
                                imageVector = KanaIcons.GoogleMark,
                                contentDescription = null,
                                tint = palette.brandOnFill,
                                modifier = Modifier.size(KanaSpacing.inlineIconSize),
                            )
                            Text(
                                text = primaryLabel,
                                color = palette.brandOnFill,
                                style = KanaType.headline.copy(fontWeight = FontWeight.Black),
                            )
                        }
                    }

                    TactileBevelTextButton(
                        text = "Continue offline",
                        onClick = onContinueOffline,
                        tone = KanaButtonTone.SURFACE_NEUTRAL,
                        cornerRadius = KanaRadii.control,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = KanaSpacing.minTouchTarget),
                    )

                    Text(
                        text = "Your Google name, email, and study progress stay private in your cloud backup and are never shared.",
                        color = palette.inkSecondary,
                        style = KanaType.footnote,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
