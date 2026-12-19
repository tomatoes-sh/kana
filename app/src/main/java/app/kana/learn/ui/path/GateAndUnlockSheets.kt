package app.kana.learn.ui.path

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.kana.learn.model.GateProgressStatus
import app.kana.learn.ui.components.HankoStamp
import app.kana.learn.ui.components.KanaAssetImage
import app.kana.learn.ui.components.SpringKeycap
import app.kana.learn.ui.components.StudyPlate
import app.kana.learn.ui.components.ToriiGateBadge
import app.kana.learn.ui.components.WakeBars
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.ZenKakuFamily
import app.kana.learn.ui.theme.ZenMaruFamily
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isKatakana = gateKind == PathGateKind.KATAKANA
    val readyRatio = (gateStatus.hiraganaReadyCount.toFloat() / gateStatus.hiraganaTotalRequired.coerceAtLeast(1))
        .coerceIn(0f, 1f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.canvas,
        contentColor = palette.inkPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (isKatakana) "Katakana Torii Gate" else "Cross-Script Torii Gate",
                    color = palette.inkPrimary,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 19.sp,
                )
                ToriiGateBadge(
                    unlocked = if (isKatakana) gateStatus.katakanaUnlocked else gateStatus.crossScriptUnlocked,
                    label = if ((if (isKatakana) gateStatus.katakanaUnlocked else gateStatus.crossScriptUnlocked)) "Open" else "Locked",
                )
            }

            StudyPlate(cornerRadius = 18.dp, contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isKatakana) {
                            "${gateStatus.hiraganaReadyCount} of ${gateStatus.hiraganaTotalRequired} Hiragana A+B at L4+"
                        } else {
                            "Requires Katakana unlocked and mastered at L4+"
                        },
                        color = palette.inkPrimary,
                        fontFamily = ZenMaruFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                    if (isKatakana) {
                        WakeBars(progress = readyRatio, bars = 24, height = 16.dp)
                    }
                    Text(
                        text = "Gate rules: shuffled check across all 71 base and voiced glyphs, 95% accuracy or higher, median speed under 3.0s.",
                        color = palette.inkSecondary,
                        fontFamily = ZenKakuFamily,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                    )
                }
            }

            SpringKeycap(
                onClick = onStartGate,
                enabled = isKatakana && gateStatus.canAttemptGateNow,
                containerColor = palette.vermilion,
                contentColor = Color.White,
                borderColor = palette.vermilion,
                cornerRadius = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(
                    text = if (isKatakana && gateStatus.canAttemptGateNow) "Start Gate" else "Reach 71 Hiragana L4+ to unlock",
                    color = Color.White,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    maxLines = 1,
                )
            }

            SpringKeycap(
                onClick = onStartSkipCheck,
                containerColor = palette.studyPlate,
                contentColor = palette.indigo,
                borderColor = palette.indigo.copy(alpha = 0.36f),
                cornerRadius = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text(
                    text = "30-prompt skip check",
                    color = palette.indigo,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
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
) {
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            StudyPlate(
                modifier = Modifier.fillMaxWidth(),
                elevated = true,
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(0.dp),
            ) {
                Column {
                    // Full-bleed celebratory milestone illustration + confetti + spring HankoStamp
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp),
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
                                        listOf(Color.Transparent, Color(0x8A10131C)),
                                    ),
                                ),
                        )
                        if (!reduceMotion) {
                            UnlockConfettiBurst(modifier = Modifier.fillMaxSize())
                        }
                        HankoStamp(
                            text = "合格",
                            size = 62.dp,
                            animateIn = true,
                            rotationDeg = -10f,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(14.dp),
                        )
                    }

                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = title,
                            color = palette.inkPrimary,
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 21.sp,
                        )
                        Text(
                            text = body,
                            color = palette.inkSecondary,
                            fontFamily = ZenKakuFamily,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                        )
                        SpringKeycap(
                            onClick = onDismiss,
                            containerColor = palette.vermilion,
                            contentColor = Color.White,
                            borderColor = palette.vermilion,
                            cornerRadius = 16.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                        ) {
                            Text(
                                text = "Continue",
                                color = Color.White,
                                fontFamily = ZenMaruFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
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
