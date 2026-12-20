package app.kana.learn.ui.path

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.DarumaEyeCanvas
import app.kana.learn.ui.components.HankoStamp
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.lottie.CastMember
import app.kana.learn.ui.lottie.CastReaction
import app.kana.learn.ui.lottie.CastStageView
import app.kana.learn.ui.lottie.KanaLottieAssets
import app.kana.learn.ui.lottie.KanaLottieView
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType

@Suppress("UNUSED_PARAMETER")
@Composable
fun MilestoneUnlockDialog(
    drawableName: String,
    title: String,
    body: String,
    onDismiss: () -> Unit,
    trackCode: String = StudyTrack.KANA.code,
    initialDarumaEyes: Int = 1,
    onPaintRightEye: ((String) -> Unit)? = null,
) {
    val palette = KanaThemeTokens.palette
    val outerRadius = KanaRadii.sheet
    val innerRadius = KanaRadii.concentric(outerRadius, KanaSpacing.lg)
    val trackLabel = StudyTrack.fromCode(trackCode).label
    var paintedEyes by remember(trackCode, initialDarumaEyes) { mutableIntStateOf(initialDarumaEyes.coerceIn(1, 2)) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = KanaSpacing.lg), contentAlignment = Alignment.Center) {
            StudyPlate(
                modifier = Modifier.fillMaxWidth(),
                elevated = false,
                borderColor = Color.Transparent,
                cornerRadius = outerRadius,
                contentPadding = PaddingValues(KanaSpacing.none),
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(KanaSpacing.milestoneHeroHeight)
                            .background(palette.brandSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md),
                        ) {
                            CastStageView(
                                member = CastMember.HACHI,
                                reaction = CastReaction.CELEBRATE,
                                modifier = Modifier.size(KanaSpacing.castAvatarHero),
                                contentDescription = "Hachi celebrating milestone",
                            )
                            KanaLottieView(
                                assetName = KanaLottieAssets.REWARD_TREASURE_CHEST,
                                marker = KanaLottieAssets.MARKER_CELEBRATE,
                                reduceMotionProgress = KanaLottieAssets.REWARD_CHEST_OPEN_PROGRESS,
                                accessibilityLabel = title,
                                modifier = Modifier.size(KanaSpacing.castAvatarHero),
                            )
                        }
                        HankoStamp(
                            text = "合格",
                            size = KanaSpacing.hankoDefaultSize,
                            animateIn = true,
                            rotationDeg = -10f,
                            modifier = Modifier.align(Alignment.BottomEnd).padding(KanaSpacing.md),
                        )
                    }
                    Column(
                        modifier = Modifier.padding(KanaSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs)) {
                            Text(title, color = palette.inkPrimary, style = KanaType.title2, modifier = Modifier.semantics { heading() })
                            Text(body, color = palette.inkSecondary, style = KanaType.subhead)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(innerRadius))
                                .background(palette.elevatedL2)
                                .padding(KanaSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(KanaSpacing.md),
                        ) {
                            AdaptiveAccessibilityRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalSpacing = KanaSpacing.md,
                                verticalSpacing = KanaSpacing.smPlus,
                                leadingContent = {
                                    Column(verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
                                        Text(
                                            text = if (paintedEyes >= 2) "Daruma complete" else "Paint the right eye",
                                            color = if (paintedEyes >= 2) palette.matcha else palette.inkPrimary,
                                            style = KanaType.headline,
                                        )
                                        Text(
                                            text = if (paintedEyes >= 2) {
                                                "Both sumi eyes are sealed for $trackLabel."
                                            } else {
                                                "Brush the second sumi eye to seal your $trackLabel milestone."
                                            },
                                            color = palette.inkSecondary,
                                            style = KanaType.subhead,
                                        )
                                    }
                                },
                                trailingContent = {
                                    DarumaEyeCanvas(
                                        eyesPainted = paintedEyes,
                                        trackLabel = trackLabel,
                                        size = KanaSpacing.castAvatarCard,
                                        animateLatestEye = true,
                                    )
                                },
                            )
                            if (paintedEyes < 2 && onPaintRightEye != null) {
                                TactileBevelTextButton(
                                    text = "Paint right eye",
                                    onClick = {
                                        paintedEyes = 2
                                        onPaintRightEye(trackCode)
                                    },
                                    tone = KanaButtonTone.BRAND_YUZU,
                                    cornerRadius = KanaRadii.pill,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        val donePrimary = paintedEyes >= 2 || onPaintRightEye == null
                        TactileBevelTextButton(
                            text = "Continue",
                            onClick = onDismiss,
                            tone = if (donePrimary) KanaButtonTone.BRAND_YUZU else KanaButtonTone.SURFACE_ELEVATED,
                            cornerRadius = innerRadius,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}
