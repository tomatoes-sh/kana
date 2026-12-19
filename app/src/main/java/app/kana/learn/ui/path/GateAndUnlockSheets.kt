package app.kana.learn.ui.path

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.kana.learn.model.GateProgressStatus
import app.kana.learn.model.StudyTrack
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.DarumaEyeCanvas
import app.kana.learn.ui.components.HankoStamp
import app.kana.learn.ui.components.IosSheetGrabber
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.ToriiGateBadge
import app.kana.learn.ui.components.WakeBars
import app.kana.learn.ui.components.concentricRadius
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.tabular
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ToriiGateDetailSheet(
    gateKind: PathGateKind,
    gateStatus: GateProgressStatus,
    onStartGate: () -> Unit,
    onStartSkipCheck: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = KanaThemeTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val isKatakana = gateKind == PathGateKind.KATAKANA
    val unlocked = if (isKatakana) gateStatus.katakanaUnlocked else gateStatus.crossScriptUnlocked
    val readyRatio = (gateStatus.hiraganaReadyCount.toFloat() / gateStatus.hiraganaTotalRequired.coerceAtLeast(1))
        .coerceIn(0f, 1f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { IosSheetGrabber(verticalPadding = 10.dp) },
        containerColor = palette.canvas,
        contentColor = palette.inkPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AdaptiveAccessibilityRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalSpacing = 12.dp,
                verticalSpacing = 8.dp,
                leadingContent = {
                    Text(
                        text = if (isKatakana) "Katakana Torii Gate" else "Cross-Script Torii Gate",
                        color = palette.inkPrimary,
                        style = KanaType.title2,
                        modifier = Modifier.semantics { heading() },
                    )
                },
                trailingContent = {
                    ToriiGateBadge(
                        unlocked = unlocked,
                        label = if (unlocked) "Open" else "Locked",
                    )
                },
            )

            StudyPlate(
                elevated = false,
                borderColor = Color.Transparent,
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isKatakana) {
                            "${gateStatus.hiraganaReadyCount} of ${gateStatus.hiraganaTotalRequired} Hiragana at L4+"
                        } else {
                            "Requires Katakana unlocked and mastered at L4+"
                        },
                        color = palette.inkPrimary,
                        style = KanaType.headline.tabular(),
                    )
                    if (isKatakana) {
                        WakeBars(progress = readyRatio, bars = 24, height = 18.dp)
                    }
                    Text(
                        text = "Gate rules: shuffled check across all 71 base and voiced glyphs, 95% accuracy or higher, median speed under 3.0s.",
                        color = palette.inkSecondary,
                        style = KanaType.subhead,
                    )
                }
            }

            SpringKeycap(
                onClick = onStartGate,
                enabled = isKatakana && gateStatus.canAttemptGateNow,
                containerColor = palette.vermilion,
                contentColor = Color.White,
                borderColor = Color.Transparent,
                cornerRadius = 999.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(
                    text = if (isKatakana && gateStatus.canAttemptGateNow) {
                        "Start Katakana Gate"
                    } else {
                        "Reach 71 Hiragana L4+ to unlock"
                    },
                    color = Color.White,
                    style = KanaType.headline,
                    maxLines = 1,
                )
            }

            SpringKeycap(
                onClick = onStartSkipCheck,
                containerColor = palette.studyPlate,
                contentColor = palette.indigo,
                borderColor = Color.Transparent,
                cornerRadius = 999.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text(
                    text = "30-prompt skip check",
                    color = palette.indigo,
                    style = KanaType.subhead.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
        }
    }
}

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
    val reduceMotion = LocalReduceMotion.current
    val outerRadius = 26.dp
    val darumaCardRadius = concentricRadius(outerRadius, 10.dp)
    val trackLabel = StudyTrack.entries.firstOrNull { it.code == trackCode }?.label ?: trackCode
    var paintedEyes by remember(trackCode, initialDarumaEyes) {
        mutableIntStateOf(initialDarumaEyes.coerceIn(1, 2))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            StudyPlate(
                modifier = Modifier.fillMaxWidth(),
                elevated = false,
                borderColor = Color.Transparent,
                cornerRadius = outerRadius,
                contentPadding = PaddingValues(0.dp),
            ) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                ) {
                    // Celebratory milestone art + confetti + spring HankoStamp
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(192.dp),
                    ) {
                        KanaAssetImage(
                            drawableName = drawableName,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            cornerRadius = 0.dp,
                            fallbackLabel = title,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color(0x80000000)),
                                    ),
                                ),
                        )
                        if (!reduceMotion) {
                            UnlockConfettiBurst(modifier = Modifier.fillMaxSize())
                        }
                        HankoStamp(
                            text = "合格",
                            size = 60.dp,
                            animateIn = true,
                            rotationDeg = -10f,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(14.dp),
                        )
                    }

                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = title,
                                color = palette.inkPrimary,
                                style = KanaType.title2,
                                modifier = Modifier.semantics { heading() },
                            )
                            Text(
                                text = body,
                                color = palette.inkSecondary,
                                style = KanaType.subhead,
                            )
                        }

                        // Interactive Goal Daruma right-eye painting celebration block
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(darumaCardRadius))
                                .background(palette.canvasAlt)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AdaptiveAccessibilityRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalSpacing = 14.dp,
                                verticalSpacing = 10.dp,
                                leadingContent = {
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = if (paintedEyes >= 2) {
                                                "Daruma complete"
                                            } else {
                                                "Paint the right eye"
                                            },
                                            color = if (paintedEyes >= 2) palette.matcha else palette.inkPrimary,
                                            style = KanaType.headline,
                                        )
                                        Text(
                                            text = if (paintedEyes >= 2) {
                                                "Both sumi eyes and gold crane brows are sealed for $trackLabel."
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
                                        size = 78.dp,
                                        animateLatestEye = true,
                                    )
                                },
                            )

                            if (paintedEyes < 2 && onPaintRightEye != null) {
                                SpringKeycap(
                                    onClick = {
                                        paintedEyes = 2
                                        onPaintRightEye(trackCode)
                                    },
                                    containerColor = palette.vermilion,
                                    contentColor = Color.White,
                                    borderColor = Color.Transparent,
                                    cornerRadius = 999.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                ) {
                                    Text(
                                        text = "Paint right eye",
                                        color = Color.White,
                                        style = KanaType.subhead.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                            }
                        }

                        SpringKeycap(
                            onClick = onDismiss,
                            containerColor = if (paintedEyes >= 2 || onPaintRightEye == null) {
                                palette.vermilion
                            } else {
                                palette.canvasAlt
                            },
                            contentColor = if (paintedEyes >= 2 || onPaintRightEye == null) {
                                Color.White
                            } else {
                                palette.inkPrimary
                            },
                            borderColor = Color.Transparent,
                            cornerRadius = 999.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                        ) {
                            Text(
                                text = "Continue",
                                color = if (paintedEyes >= 2 || onPaintRightEye == null) {
                                    Color.White
                                } else {
                                    palette.inkPrimary
                                },
                                style = KanaType.headline,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnlockConfettiBurst(modifier: Modifier = Modifier) {
    val palette = KanaThemeTokens.palette
    val colors = remember(palette) {
        listOf(palette.vermilion, palette.amber, palette.matcha, palette.indigo, Color(0xFFFFE082))
    }
    var elapsedSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (elapsedSec < 3.2f) {
            val now = withFrameNanos { it }
            elapsedSec = ((now - startNanos) / 1_000_000_000f).coerceAtLeast(0f)
        }
    }

    if (elapsedSec >= 3.15f) return

    Canvas(modifier = modifier) {
        val t = elapsedSec
        val fade = (1f - ((t - 1.9f) / 1.2f).coerceIn(0f, 1f))
        for (i in 0 until 28) {
            val angle = -Math.PI * 0.15 - ((i % 14) / 13.0) * Math.PI * 0.70
            val speed = 0.30f + ((i * 29) % 55) / 100f
            val x = (0.14f + ((i * 31) % 72) / 100f + (cos(angle) * speed * 0.42f * t).toFloat()) * size.width
            val y = (0.36f + (sin(angle) * speed * t).toFloat() + 0.34f * t * t) * size.height
            if (y in -16f..(size.height + 16f)) {
                val c = colors[i % colors.size].copy(alpha = fade * 0.92f)
                val sz = (5f + (i % 4) * 2f).dp.toPx()
                rotate(degrees = (if (i % 2 == 0) 160f else -160f) * t, pivot = Offset(x, y)) {
                    drawRoundRect(
                        color = c,
                        topLeft = Offset(x - sz * 0.55f, y - sz * 0.28f),
                        size = Size(sz * 1.1f, sz * 0.56f),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                    )
                }
            }
        }
    }
}
