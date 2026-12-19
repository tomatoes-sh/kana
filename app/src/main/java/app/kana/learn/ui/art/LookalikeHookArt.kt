package app.kana.learn.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.ZenMaruFamily

/**
 * High-confusion Japanese lookalike clusters paired with hand-drawn visual memory hooks.
 */
enum class LookalikeHookCluster {
    NU_ME,
    WA_RE_NE,
    RU_RO,
    SHI_TSU,
    SO_N,
}

fun lookalikeClusterForGlyph(glyph: String): LookalikeHookCluster? = when (glyph.trim()) {
    "ぬ", "め" -> LookalikeHookCluster.NU_ME
    "わ", "れ", "ね" -> LookalikeHookCluster.WA_RE_NE
    "る", "ろ" -> LookalikeHookCluster.RU_RO
    "シ", "ツ" -> LookalikeHookCluster.SHI_TSU
    "ソ", "ン" -> LookalikeHookCluster.SO_N
    else -> null
}

/**
 * Side-by-side zine mnemonic sketch explaining why lookalike kana differ at a glance:
 * - NU_ME: chopstick noodle loop vs clean open eye
 * - WA_RE_NE: round belly vs outward kick vs knotted cat tail
 * - RU_RO: ruby ring loop vs open winding road
 * - SHI_TSU: sideways smiley vs vertical top drops
 * - SO_N: steep top-down drop vs flat bottom-up scoop
 */
@Composable
fun LookalikeHookArt(
    cluster: LookalikeHookCluster,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val palette = KanaThemeTokens.palette
    val cardBg = if (palette.isDark) Color(0xFF1C1C1E) else MarkerPalette.StickerPaper
    val borderColor = if (palette.isDark) Color(0xFF343438) else Color(0xFFE2D9C9)
    val items = hookItemsFor(cluster)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(if (compact) 12.dp else 16.dp))
                    .background(cardBg)
                    .border(1.dp, borderColor, RoundedCornerShape(if (compact) 12.dp else 16.dp))
                    .padding(horizontal = if (compact) 6.dp else 10.dp, vertical = if (compact) 6.dp else 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 6.dp),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.18f),
                ) {
                    val board = centeredMarkerBoard()
                    val ink = if (palette.isDark) MarkerPalette.StickerPaper else MarkerPalette.InkBlack
                    item.draw(this, board, ink)
                }
                Text(
                    text = item.label,
                    color = palette.inkPrimary,
                    fontFamily = ZenMaruFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 11.sp else 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun LookalikeHookArtForGlyph(
    glyph: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val cluster = lookalikeClusterForGlyph(glyph) ?: LookalikeHookCluster.NU_ME
    LookalikeHookArt(cluster = cluster, modifier = modifier, compact = compact)
}

private data class HookSketchItem(
    val label: String,
    val draw: DrawScope.(MarkerBoard, Color) -> Unit,
)

private fun hookItemsFor(cluster: LookalikeHookCluster): List<HookSketchItem> = when (cluster) {
    LookalikeHookCluster.NU_ME -> listOf(
        HookSketchItem("ぬ · Noodle") { b, ink -> drawNuNoodleHook(b, ink) },
        HookSketchItem("め · Open") { b, ink -> drawMeOpenHook(b, ink) },
    )
    LookalikeHookCluster.WA_RE_NE -> listOf(
        HookSketchItem("わ · Belly") { b, ink -> drawWaBellyHook(b, ink) },
        HookSketchItem("れ · Kick") { b, ink -> drawReKickHook(b, ink) },
        HookSketchItem("ね · Knot") { b, ink -> drawNeKnotHook(b, ink) },
    )
    LookalikeHookCluster.RU_RO -> listOf(
        HookSketchItem("る · Ruby") { b, ink -> drawRuRubyHook(b, ink) },
        HookSketchItem("ろ · Road") { b, ink -> drawRoRoadHook(b, ink) },
    )
    LookalikeHookCluster.SHI_TSU -> listOf(
        HookSketchItem("シ · Smile") { b, ink -> drawShiSmileHook(b, ink) },
        HookSketchItem("ツ · Drops") { b, ink -> drawTsuDropsHook(b, ink) },
    )
    LookalikeHookCluster.SO_N -> listOf(
        HookSketchItem("ソ · Down") { b, ink -> drawSoDownHook(b, ink) },
        HookSketchItem("ン · Up") { b, ink -> drawNUpHook(b, ink) },
    )
}

private fun DrawScope.drawNuNoodleHook(b: MarkerBoard, ink: Color) {
    val stroke = markerStroke(b.s(4.6f))
    val base = Path().apply {
        moveTo(b.x(30f), b.y(18f))
        quadraticTo(b.x(32f), b.y(50f), b.x(39f), b.y(76f))
    }
    val sweep = Path().apply {
        moveTo(b.x(60f), b.y(22f))
        cubicTo(b.x(50f), b.y(56f), b.x(26f), b.y(76f), b.x(20f), b.y(64f))
        cubicTo(b.x(15f), b.y(52f), b.x(36f), b.y(34f), b.x(64f), b.y(36f))
        cubicTo(b.x(84f), b.y(38f), b.x(86f), b.y(62f), b.x(74f), b.y(75f))
    }
    drawPath(base, color = ink, style = stroke)
    drawPath(sweep, color = ink, style = stroke)
    // Highlighted vermilion chopstick noodle loop
    val loop = Path().apply {
        moveTo(b.x(74f), b.y(75f))
        cubicTo(b.x(62f), b.y(86f), b.x(55f), b.y(70f), b.x(66f), b.y(66f))
        cubicTo(b.x(74f), b.y(63f), b.x(84f), b.y(72f), b.x(88f), b.y(80f))
    }
    drawPath(loop, color = MarkerPalette.KuramaVermilion, style = markerStroke(b.s(5.4f)))
    // Chopstick lines lifting the noodle knot
    drawLine(MarkerPalette.Gold, b.pt(68f, 12f), b.pt(73f, 62f), strokeWidth = b.s(2.4f), cap = StrokeCap.Round)
    drawLine(MarkerPalette.Gold, b.pt(81f, 14f), b.pt(77f, 62f), strokeWidth = b.s(2.4f), cap = StrokeCap.Round)
}

private fun DrawScope.drawMeOpenHook(b: MarkerBoard, ink: Color) {
    val stroke = markerStroke(b.s(4.6f))
    val base = Path().apply {
        moveTo(b.x(30f), b.y(18f))
        quadraticTo(b.x(32f), b.y(50f), b.x(39f), b.y(76f))
    }
    val sweep = Path().apply {
        moveTo(b.x(60f), b.y(22f))
        cubicTo(b.x(50f), b.y(56f), b.x(26f), b.y(76f), b.x(20f), b.y(64f))
        cubicTo(b.x(15f), b.y(52f), b.x(36f), b.y(34f), b.x(64f), b.y(36f))
        cubicTo(b.x(84f), b.y(38f), b.x(84f), b.y(64f), b.x(64f), b.y(80f))
    }
    drawPath(base, color = ink, style = stroke)
    drawPath(sweep, color = ink, style = stroke)
    drawCircle(color = MarkerPalette.LeafMatcha, radius = b.s(5.5f), center = b.pt(64f, 80f), style = markerStroke(b.s(2.4f)))
}

private fun DrawScope.drawWaBellyHook(b: MarkerBoard, ink: Color) {
    val stroke = markerStroke(b.s(5.0f))
    drawLine(ink, b.pt(32f, 16f), b.pt(32f, 84f), strokeWidth = b.s(5.0f), cap = StrokeCap.Round)
    val zigzag = Path().apply {
        moveTo(b.x(18f), b.y(34f))
        lineTo(b.x(44f), b.y(30f))
        lineTo(b.x(18f), b.y(60f))
    }
    drawPath(zigzag, color = ink, style = stroke)
    // Round inward belly arc highlighted in vermilion
    val belly = Path().apply {
        moveTo(b.x(34f), b.y(46f))
        cubicTo(b.x(62f), b.y(24f), b.x(86f), b.y(42f), b.x(80f), b.y(64f))
        cubicTo(b.x(76f), b.y(78f), b.x(60f), b.y(83f), b.x(50f), b.y(80f))
    }
    drawPath(belly, color = MarkerPalette.KuramaVermilion, style = markerStroke(b.s(5.6f)))
}

private fun DrawScope.drawReKickHook(b: MarkerBoard, ink: Color) {
    val stroke = markerStroke(b.s(5.0f))
    drawLine(ink, b.pt(32f, 16f), b.pt(32f, 84f), strokeWidth = b.s(5.0f), cap = StrokeCap.Round)
    val zigzag = Path().apply {
        moveTo(b.x(18f), b.y(34f))
        lineTo(b.x(44f), b.y(30f))
        lineTo(b.x(18f), b.y(60f))
    }
    drawPath(zigzag, color = ink, style = stroke)
    // Outward kick flick highlighted in vermilion
    val kick = Path().apply {
        moveTo(b.x(34f), b.y(46f))
        cubicTo(b.x(58f), b.y(26f), b.x(68f), b.y(42f), b.x(64f), b.y(72f))
        quadraticTo(b.x(64f), b.y(84f), b.x(86f), b.y(68f))
    }
    drawPath(kick, color = MarkerPalette.KuramaVermilion, style = markerStroke(b.s(5.6f)))
    drawArrowTip(b.pt(86f, 68f), b.pt(76f, 70f), b.pt(82f, 78f), MarkerPalette.KuramaVermilion, b.s(3.2f))
}

private fun DrawScope.drawNeKnotHook(b: MarkerBoard, ink: Color) {
    val stroke = markerStroke(b.s(5.0f))
    drawLine(ink, b.pt(30f, 16f), b.pt(30f, 84f), strokeWidth = b.s(5.0f), cap = StrokeCap.Round)
    val zigzag = Path().apply {
        moveTo(b.x(16f), b.y(34f))
        lineTo(b.x(42f), b.y(30f))
        lineTo(b.x(16f), b.y(60f))
    }
    drawPath(zigzag, color = ink, style = stroke)
    // Knotted loop highlighted in vermilion
    val knot = Path().apply {
        moveTo(b.x(32f), b.y(46f))
        cubicTo(b.x(60f), b.y(26f), b.x(76f), b.y(44f), b.x(72f), b.y(72f))
        cubicTo(b.x(70f), b.y(86f), b.x(54f), b.y(78f), b.x(62f), b.y(68f))
        quadraticTo(b.x(72f), b.y(64f), b.x(86f), b.y(78f))
    }
    drawPath(knot, color = MarkerPalette.KuramaVermilion, style = markerStroke(b.s(5.6f)))
}

private fun DrawScope.drawRuRubyHook(b: MarkerBoard, ink: Color) {
    val top = Path().apply {
        moveTo(b.x(28f), b.y(20f))
        lineTo(b.x(66f), b.y(20f))
        lineTo(b.x(30f), b.y(52f))
        cubicTo(b.x(62f), b.y(38f), b.x(84f), b.y(54f), b.x(74f), b.y(74f))
    }
    drawPath(top, color = ink, style = markerStroke(b.s(5.0f)))
    // Ruby jewel circle loop at bottom
    drawCircle(color = MarkerPalette.KuramaVermilion, radius = b.s(11.5f), center = b.pt(54f, 75f))
    drawCircle(color = ink, radius = b.s(11.5f), center = b.pt(54f, 75f), style = markerStroke(b.s(3.4f)))
    drawCircle(color = MarkerPalette.StickerPaper, radius = b.s(4.2f), center = b.pt(54f, 75f))
}

private fun DrawScope.drawRoRoadHook(b: MarkerBoard, ink: Color) {
    val road = Path().apply {
        moveTo(b.x(28f), b.y(20f))
        lineTo(b.x(66f), b.y(20f))
        lineTo(b.x(30f), b.y(52f))
        cubicTo(b.x(62f), b.y(38f), b.x(84f), b.y(56f), b.x(70f), b.y(76f))
        quadraticTo(b.x(56f), b.y(86f), b.x(36f), b.y(82f))
    }
    drawPath(road, color = ink, style = markerStroke(b.s(5.0f)))
    drawArrowTip(b.pt(35f, 82f), b.pt(44f, 77f), b.pt(43f, 87f), MarkerPalette.LeafMatcha, b.s(3.2f))
}

private fun DrawScope.drawShiSmileHook(b: MarkerBoard, ink: Color) {
    // Two stacked horizontal dots on the left (eyes looking right)
    drawLine(MarkerPalette.KuramaVermilion, b.pt(22f, 26f), b.pt(39f, 33f), strokeWidth = b.s(5.6f), cap = StrokeCap.Round)
    drawLine(MarkerPalette.KuramaVermilion, b.pt(18f, 47f), b.pt(35f, 54f), strokeWidth = b.s(5.6f), cap = StrokeCap.Round)
    // Upward sweeping smile stroke from bottom-left to top-right
    val smile = Path().apply {
        moveTo(b.x(26f), b.y(80f))
        quadraticTo(b.x(64f), b.y(66f), b.x(80f), b.y(28f))
    }
    drawPath(smile, color = ink, style = markerStroke(b.s(5.4f)))
    drawArrowTip(b.pt(80f, 28f), b.pt(71f, 34f), b.pt(81f, 39f), MarkerPalette.KuramaVermilion, b.s(3.0f))
}

private fun DrawScope.drawTsuDropsHook(b: MarkerBoard, ink: Color) {
    // Two side-by-side vertical raindrops across top
    drawLine(MarkerPalette.IndigoSoft, b.pt(26f, 20f), b.pt(33f, 39f), strokeWidth = b.s(5.6f), cap = StrokeCap.Round)
    drawLine(MarkerPalette.IndigoSoft, b.pt(49f, 18f), b.pt(54f, 37f), strokeWidth = b.s(5.6f), cap = StrokeCap.Round)
    // Downward sweep from top-right to bottom-left
    val sweep = Path().apply {
        moveTo(b.x(78f), b.y(24f))
        quadraticTo(b.x(70f), b.y(64f), b.x(30f), b.y(82f))
    }
    drawPath(sweep, color = ink, style = markerStroke(b.s(5.4f)))
    drawArrowTip(b.pt(30f, 82f), b.pt(39f, 75f), b.pt(40f, 85f), MarkerPalette.IndigoSoft, b.s(3.0f))
}

private fun DrawScope.drawSoDownHook(b: MarkerBoard, ink: Color) {
    drawLine(MarkerPalette.IndigoSoft, b.pt(26f, 22f), b.pt(36f, 41f), strokeWidth = b.s(5.8f), cap = StrokeCap.Round)
    val down = Path().apply {
        moveTo(b.x(76f), b.y(22f))
        quadraticTo(b.x(68f), b.y(60f), b.x(32f), b.y(82f))
    }
    drawPath(down, color = ink, style = markerStroke(b.s(5.6f)))
    drawArrowTip(b.pt(32f, 82f), b.pt(41f, 75f), b.pt(42f, 85f), MarkerPalette.IndigoSoft, b.s(3.2f))
}

private fun DrawScope.drawNUpHook(b: MarkerBoard, ink: Color) {
    drawLine(MarkerPalette.KuramaVermilion, b.pt(22f, 30f), b.pt(41f, 39f), strokeWidth = b.s(5.8f), cap = StrokeCap.Round)
    val up = Path().apply {
        moveTo(b.x(26f), b.y(78f))
        quadraticTo(b.x(62f), b.y(68f), b.x(80f), b.y(32f))
    }
    drawPath(up, color = ink, style = markerStroke(b.s(5.6f)))
    drawArrowTip(b.pt(80f, 32f), b.pt(71f, 38f), b.pt(81f, 43f), MarkerPalette.KuramaVermilion, b.s(3.2f))
}

private fun DrawScope.drawArrowTip(
    tip: Offset,
    wingA: Offset,
    wingB: Offset,
    color: Color,
    strokeW: Float,
) {
    drawLine(color, wingA, tip, strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(color, wingB, tip, strokeWidth = strokeW, cap = StrokeCap.Round)
}
