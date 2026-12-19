package app.kana.learn.ui.components

import android.content.Context
import android.os.Build
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import app.kana.learn.model.KanaAssets
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.LocalReduceMotion
import app.kana.learn.ui.theme.ZenMaruFamily
import kotlin.math.cos
import kotlin.math.sin

private data class ConfettiPiece(
    val xFrac: Float,
    val vx: Float,
    val vy: Float,
    val sizeDp: Float,
    val spinDeg: Float,
    val colorIndex: Int,
    val isSparkle: Boolean,
)

private fun canPlayBundledVideo(
    context: Context,
    assetPath: String,
    isInspection: Boolean,
    reduceMotion: Boolean,
): Boolean {
    if (isInspection || reduceMotion) return false
    val fp = Build.FINGERPRINT ?: ""
    val model = Build.MODEL ?: ""
    if (fp.equals("robolectric", ignoreCase = true) || model.contains("robolectric", ignoreCase = true)) {
        return false
    }
    return runCatching {
        context.assets.openFd(assetPath).use { true }
    }.getOrDefault(false)
}

/**
 * Cat 24: Celebration stage card playing assets/videos/celebrate_koko.mp4 via Media3 ExoPlayer
 * on real Android devices (with clean poster fallback in Robolectric, Previews, and Reduce Motion),
 * layered with a 60fps Canvas confetti/sparkle burst and a spring-overshoot vermilion HankoStamp.
 */
@Composable
fun CelebrationStage(
    modifier: Modifier = Modifier,
    videoAssetPath: String = KanaAssets.VIDEO_CELEBRATE_KOKO,
    posterDrawableName: String = KanaAssets.CAST_KOKO_CHEER,
    stampText: String = "済",
    title: String = "",
    subtitle: String = "",
    height: Dp = 228.dp,
    showConfetti: Boolean = true,
) {
    val context = LocalContext.current
    val palette = KanaThemeTokens.palette
    val reduceMotion = LocalReduceMotion.current
    val isInspection = LocalInspectionMode.current
    val useVideo = remember(videoAssetPath, isInspection, reduceMotion) {
        canPlayBundledVideo(context, videoAssetPath, isInspection, reduceMotion)
    }

    val shape = RoundedCornerShape(24.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.studyPlate)
            .border(1.25.dp, palette.studyPlateBorder, shape),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height - 54.dp),
        ) {
            // 16:9 studio celebration diorama poster sits cleanly underneath with zero head-cropping
            KanaAssetImage(
                drawableName = posterDrawableName,
                contentDescription = title.ifBlank { "Celebration diorama" },
                contentScale = ContentScale.Crop,
                cornerRadius = 0.dp,
                fallbackLabel = "Celebration",
                modifier = Modifier.fillMaxSize(),
            )

            if (useVideo) {
                CelebrationExoVideo(
                    assetPath = videoAssetPath,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // 60fps Canvas confetti and gold/vermilion sparkle burst
            if (showConfetti && !reduceMotion) {
                CelebrationConfettiLayer(modifier = Modifier.fillMaxSize())
            }
        }

        // Dedicated lower stamp band so text & vermilion Hanko seal NEVER cross or muddy the 3D scene
        if (title.isNotEmpty() || subtitle.isNotEmpty()) {
            androidx.compose.foundation.layout.Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (title.isNotEmpty()) {
                        Text(
                            text = title,
                            color = palette.inkPrimary,
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                        )
                    }
                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = subtitle,
                            color = palette.inkSecondary,
                            fontFamily = ZenMaruFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                        )
                    }
                }
                HankoStamp(
                    text = stampText,
                    size = 48.dp,
                    animateIn = true,
                    rotationDeg = -10f,
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun CelebrationExoVideo(
    assetPath: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val exoPlayer = remember(assetPath) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ALL
            volume = 0f
            setMediaItem(MediaItem.fromUri("asset:///$assetPath"))
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
                Lifecycle.Event.ON_RESUME -> exoPlayer.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.release()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                player = exoPlayer
            }
        },
        update = { view ->
            if (view.player !== exoPlayer) {
                view.player = exoPlayer
            }
        },
    )
}

@Composable
private fun CelebrationConfettiLayer(modifier: Modifier = Modifier) {
    val palette = KanaThemeTokens.palette
    val colors = remember(palette) {
        listOf(
            palette.vermilion,
            palette.amber,
            palette.matcha,
            palette.indigo,
            Color(0xFFFFE082),
        )
    }
    val pieces = remember {
        List(32) { i ->
            val seed = ((i + 1) * 2654435761L) and 0xFFFFL
            val angle = -Math.PI * 0.18 - ((i % 16) / 15.0) * Math.PI * 0.64
            val speed = 0.28f + ((seed % 100) / 100f) * 0.55f
            ConfettiPiece(
                xFrac = 0.12f + ((i * 37) % 76) / 100f,
                vx = (cos(angle) * speed * 0.45).toFloat(),
                vy = (sin(angle) * speed).toFloat(),
                sizeDp = 5f + (i % 4) * 2.2f,
                spinDeg = (if (i % 2 == 0) 1f else -1f) * (140f + (i % 5) * 45f),
                colorIndex = i % 5,
                isSparkle = i % 4 == 0,
            )
        }
    }

    var elapsedSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (elapsedSec < 3.4f) {
            val now = withFrameNanos { it }
            elapsedSec = ((now - startNanos) / 1_000_000_000f).coerceAtLeast(0f)
        }
    }

    if (elapsedSec >= 3.35f) return

    Canvas(modifier = modifier) {
        val t = elapsedSec
        val alphaFade = (1f - ((t - 2.1f) / 1.25f).coerceIn(0f, 1f))
        val gravity = 0.68f
        pieces.forEach { p ->
            val x = (p.xFrac + p.vx * t) * size.width
            val y = (0.34f + p.vy * t + 0.5f * gravity * t * t) * size.height
            if (y > -20f && y < size.height + 24f) {
                val c = colors[p.colorIndex].copy(alpha = alphaFade * 0.92f)
                val sz = p.sizeDp.dp.toPx()
                rotate(degrees = p.spinDeg * t, pivot = Offset(x, y)) {
                    if (p.isSparkle) {
                        drawLine(c, Offset(x - sz * 0.7f, y), Offset(x + sz * 0.7f, y), strokeWidth = 1.6.dp.toPx())
                        drawLine(c, Offset(x, y - sz * 0.7f), Offset(x, y + sz * 0.7f), strokeWidth = 1.6.dp.toPx())
                    } else {
                        drawRoundRect(
                            color = c,
                            topLeft = Offset(x - sz * 0.55f, y - sz * 0.30f),
                            size = Size(sz * 1.1f, sz * 0.60f),
                            cornerRadius = CornerRadius(2.dp.toPx()),
                        )
                    }
                }
            }
        }
    }
}
