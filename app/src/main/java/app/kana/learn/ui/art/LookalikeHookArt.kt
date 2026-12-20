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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaPalette
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.ZenMaruFamily

/** High-confusion Japanese lookalike clusters paired with clean geometric visual hooks. */
enum class LookalikeHookCluster { NU_ME, WA_RE_NE, RU_RO, SHI_TSU, SO_N }

fun lookalikeClusterForGlyph(glyph: String): LookalikeHookCluster? = when (glyph.trim()) {
    "ぬ", "め" -> LookalikeHookCluster.NU_ME
    "わ", "れ", "ね" -> LookalikeHookCluster.WA_RE_NE
    "る", "ろ" -> LookalikeHookCluster.RU_RO
    "シ", "ツ" -> LookalikeHookCluster.SHI_TSU
    "ソ", "ン" -> LookalikeHookCluster.SO_N
    else -> null
}

private data class HookBoard(val ox: Float, val oy: Float, val side: Float) {
    fun x(u: Float): Float = ox + side * (u / 100f)
    fun y(v: Float): Float = oy + side * (v / 100f)
    fun pt(u: Float, v: Float): Offset = Offset(x(u), y(v))
    fun s(u: Float): Float = side * (u / 100f)
}

private fun DrawScope.centeredHookBoard(): HookBoard {
    val side = minOf(size.width, size.height)
    return HookBoard((size.width - side) * 0.5f, (size.height - side) * 0.5f, side)
}

private fun hookStroke(width: Float): Stroke = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)

/**
 * Side-by-side visual hook board explaining why lookalike kana differ at a glance.
 * Honors exact V11 concentric [cornerRadius] and token-only palette inks.
 */
@Composable
fun LookalikeHookArt(
    cluster: LookalikeHookCluster,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    cornerRadius: Dp = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md),
) {
    val palette = KanaThemeTokens.palette
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    val shape = RoundedCornerShape(cornerRadius)
    val items = hookItemsFor(cluster)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (compact) KanaSpacing.sm else KanaSpacing.smPlus),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(palette.elevatedL2)
                    .padding(horizontal = KanaSpacing.sm, vertical = if (compact) KanaSpacing.sm else KanaSpacing.smPlus),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(KanaSpacing.xs),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(if (compact) 1.48f else 1.22f),
                ) {
                    item.draw(this, centeredHookBoard(), palette)
                }
                Text(
                    text = item.label,
                    color = palette.inkPrimary,
                    style = KanaType.caption1.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.Bold),
                    maxLines = if (isAx) Int.MAX_VALUE else 1,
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
    cornerRadius: Dp = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md),
) {
    val cluster = lookalikeClusterForGlyph(glyph) ?: LookalikeHookCluster.NU_ME
    LookalikeHookArt(cluster = cluster, modifier = modifier, compact = compact, cornerRadius = cornerRadius)
}

private data class HookSketchItem(val label: String, val draw: DrawScope.(HookBoard, KanaPalette) -> Unit)

private fun hookItemsFor(cluster: LookalikeHookCluster): List<HookSketchItem> = when (cluster) {
    LookalikeHookCluster.NU_ME -> listOf(
        HookSketchItem("ぬ · Noodle") { b, p -> drawNuNoodleHook(b, p) },
        HookSketchItem("め · Open") { b, p -> drawMeOpenHook(b, p) },
    )
    LookalikeHookCluster.WA_RE_NE -> listOf(
        HookSketchItem("わ · Belly") { b, p -> drawWaBellyHook(b, p) },
        HookSketchItem("れ · Kick") { b, p -> drawReKickHook(b, p) },
        HookSketchItem("ね · Knot") { b, p -> drawNeKnotHook(b, p) },
    )
    LookalikeHookCluster.RU_RO -> listOf(
        HookSketchItem("る · Loop") { b, p -> drawRuRubyHook(b, p) },
        HookSketchItem("ろ · Open") { b, p -> drawRoRoadHook(b, p) },
    )
    LookalikeHookCluster.SHI_TSU -> listOf(
        HookSketchItem("シ · Smile") { b, p -> drawShiSmileHook(b, p) },
        HookSketchItem("ツ · Drops") { b, p -> drawTsuDropsHook(b, p) },
    )
    LookalikeHookCluster.SO_N -> listOf(
        HookSketchItem("ソ · Down") { b, p -> drawSoDownHook(b, p) },
        HookSketchItem("ン · Up") { b, p -> drawNUpHook(b, p) },
    )
}

private fun DrawScope.drawNuNoodleHook(b: HookBoard, p: KanaPalette) {
    val stroke = hookStroke(b.s(5.0f))
    val base = Path().apply { moveTo(b.x(30f), b.y(18f)); quadraticTo(b.x(32f), b.y(50f), b.x(39f), b.y(76f)) }
    val sweep = Path().apply {
        moveTo(b.x(60f), b.y(22f))
        cubicTo(b.x(50f), b.y(56f), b.x(26f), b.y(76f), b.x(20f), b.y(64f))
        cubicTo(b.x(15f), b.y(52f), b.x(36f), b.y(34f), b.x(64f), b.y(36f))
        cubicTo(b.x(84f), b.y(38f), b.x(86f), b.y(62f), b.x(74f), b.y(75f))
    }
    drawPath(base, color = p.inkPrimary, style = stroke)
    drawPath(sweep, color = p.inkPrimary, style = stroke)
    val loop = Path().apply {
        moveTo(b.x(74f), b.y(75f))
        cubicTo(b.x(62f), b.y(86f), b.x(55f), b.y(70f), b.x(66f), b.y(66f))
        cubicTo(b.x(74f), b.y(63f), b.x(84f), b.y(72f), b.x(88f), b.y(80f))
    }
    drawPath(loop, color = p.brandFill, style = hookStroke(b.s(6.0f)))
    drawLine(p.brandLip, b.pt(68f, 12f), b.pt(73f, 62f), strokeWidth = b.s(2.8f), cap = StrokeCap.Round)
    drawLine(p.brandLip, b.pt(81f, 14f), b.pt(77f, 62f), strokeWidth = b.s(2.8f), cap = StrokeCap.Round)
}

private fun DrawScope.drawMeOpenHook(b: HookBoard, p: KanaPalette) {
    val stroke = hookStroke(b.s(5.0f))
    val base = Path().apply { moveTo(b.x(30f), b.y(18f)); quadraticTo(b.x(32f), b.y(50f), b.x(39f), b.y(76f)) }
    val sweep = Path().apply {
        moveTo(b.x(60f), b.y(22f))
        cubicTo(b.x(50f), b.y(56f), b.x(26f), b.y(76f), b.x(20f), b.y(64f))
        cubicTo(b.x(15f), b.y(52f), b.x(36f), b.y(34f), b.x(64f), b.y(36f))
        cubicTo(b.x(84f), b.y(38f), b.x(84f), b.y(64f), b.x(64f), b.y(80f))
    }
    drawPath(base, color = p.inkPrimary, style = stroke)
    drawPath(sweep, color = p.inkPrimary, style = stroke)
    drawCircle(color = p.gameGoodFill, radius = b.s(6.2f), center = b.pt(64f, 80f), style = hookStroke(b.s(3.0f)))
}

private fun DrawScope.drawWaBellyHook(b: HookBoard, p: KanaPalette) {
    val stroke = hookStroke(b.s(5.2f))
    drawLine(p.inkPrimary, b.pt(32f, 16f), b.pt(32f, 84f), strokeWidth = b.s(5.2f), cap = StrokeCap.Round)
    val zigzag = Path().apply { moveTo(b.x(18f), b.y(34f)); lineTo(b.x(44f), b.y(30f)); lineTo(b.x(18f), b.y(60f)) }
    drawPath(zigzag, color = p.inkPrimary, style = stroke)
    val belly = Path().apply {
        moveTo(b.x(34f), b.y(46f))
        cubicTo(b.x(62f), b.y(24f), b.x(86f), b.y(42f), b.x(80f), b.y(64f))
        cubicTo(b.x(76f), b.y(78f), b.x(60f), b.y(83f), b.x(50f), b.y(80f))
    }
    drawPath(belly, color = p.brandFill, style = hookStroke(b.s(6.0f)))
}

private fun DrawScope.drawReKickHook(b: HookBoard, p: KanaPalette) {
    val stroke = hookStroke(b.s(5.2f))
    drawLine(p.inkPrimary, b.pt(32f, 16f), b.pt(32f, 84f), strokeWidth = b.s(5.2f), cap = StrokeCap.Round)
    val zigzag = Path().apply { moveTo(b.x(18f), b.y(34f)); lineTo(b.x(44f), b.y(30f)); lineTo(b.x(18f), b.y(60f)) }
    drawPath(zigzag, color = p.inkPrimary, style = stroke)
    val kick = Path().apply {
        moveTo(b.x(34f), b.y(46f))
        cubicTo(b.x(58f), b.y(26f), b.x(68f), b.y(42f), b.x(64f), b.y(72f))
        quadraticTo(b.x(64f), b.y(84f), b.x(86f), b.y(68f))
    }
    drawPath(kick, color = p.gameSkyFill, style = hookStroke(b.s(6.0f)))
    drawArrowTip(b.pt(86f, 68f), b.pt(76f, 70f), b.pt(82f, 78f), p.gameSkyFill, b.s(3.4f))
}

private fun DrawScope.drawNeKnotHook(b: HookBoard, p: KanaPalette) {
    val stroke = hookStroke(b.s(5.2f))
    drawLine(p.inkPrimary, b.pt(30f, 16f), b.pt(30f, 84f), strokeWidth = b.s(5.2f), cap = StrokeCap.Round)
    val zigzag = Path().apply { moveTo(b.x(16f), b.y(34f)); lineTo(b.x(42f), b.y(30f)); lineTo(b.x(16f), b.y(60f)) }
    drawPath(zigzag, color = p.inkPrimary, style = stroke)
    val knot = Path().apply {
        moveTo(b.x(32f), b.y(46f))
        cubicTo(b.x(60f), b.y(26f), b.x(76f), b.y(44f), b.x(72f), b.y(72f))
        cubicTo(b.x(70f), b.y(86f), b.x(54f), b.y(78f), b.x(62f), b.y(68f))
        quadraticTo(b.x(72f), b.y(64f), b.x(86f), b.y(78f))
    }
    drawPath(knot, color = p.brandFill, style = hookStroke(b.s(6.0f)))
}

private fun DrawScope.drawRuRubyHook(b: HookBoard, p: KanaPalette) {
    val top = Path().apply {
        moveTo(b.x(28f), b.y(20f)); lineTo(b.x(66f), b.y(20f)); lineTo(b.x(30f), b.y(52f))
        cubicTo(b.x(62f), b.y(38f), b.x(84f), b.y(54f), b.x(74f), b.y(74f))
    }
    drawPath(top, color = p.inkPrimary, style = hookStroke(b.s(5.2f)))
    drawCircle(color = p.brandFill, radius = b.s(11.5f), center = b.pt(54f, 75f))
    drawCircle(color = p.studyPlate, radius = b.s(4.6f), center = b.pt(54f, 75f))
}

private fun DrawScope.drawRoRoadHook(b: HookBoard, p: KanaPalette) {
    val road = Path().apply {
        moveTo(b.x(28f), b.y(20f)); lineTo(b.x(66f), b.y(20f)); lineTo(b.x(30f), b.y(52f))
        cubicTo(b.x(62f), b.y(38f), b.x(84f), b.y(56f), b.x(70f), b.y(76f))
        quadraticTo(b.x(56f), b.y(86f), b.x(36f), b.y(82f))
    }
    drawPath(road, color = p.inkPrimary, style = hookStroke(b.s(5.2f)))
    drawArrowTip(b.pt(35f, 82f), b.pt(44f, 77f), b.pt(43f, 87f), p.gameGoodFill, b.s(3.4f))
}

private fun DrawScope.drawShiSmileHook(b: HookBoard, p: KanaPalette) {
    drawLine(p.brandFill, b.pt(22f, 26f), b.pt(39f, 33f), strokeWidth = b.s(6.0f), cap = StrokeCap.Round)
    drawLine(p.brandFill, b.pt(18f, 47f), b.pt(35f, 54f), strokeWidth = b.s(6.0f), cap = StrokeCap.Round)
    val smile = Path().apply { moveTo(b.x(26f), b.y(80f)); quadraticTo(b.x(64f), b.y(66f), b.x(80f), b.y(28f)) }
    drawPath(smile, color = p.inkPrimary, style = hookStroke(b.s(5.6f)))
    drawArrowTip(b.pt(80f, 28f), b.pt(71f, 34f), b.pt(81f, 39f), p.brandFill, b.s(3.4f))
}

private fun DrawScope.drawTsuDropsHook(b: HookBoard, p: KanaPalette) {
    drawLine(p.gameSkyFill, b.pt(26f, 20f), b.pt(33f, 39f), strokeWidth = b.s(6.0f), cap = StrokeCap.Round)
    drawLine(p.gameSkyFill, b.pt(49f, 18f), b.pt(54f, 37f), strokeWidth = b.s(6.0f), cap = StrokeCap.Round)
    val sweep = Path().apply { moveTo(b.x(78f), b.y(24f)); quadraticTo(b.x(70f), b.y(64f), b.x(30f), b.y(82f)) }
    drawPath(sweep, color = p.inkPrimary, style = hookStroke(b.s(5.6f)))
    drawArrowTip(b.pt(30f, 82f), b.pt(39f, 75f), b.pt(40f, 85f), p.gameSkyFill, b.s(3.4f))
}

private fun DrawScope.drawSoDownHook(b: HookBoard, p: KanaPalette) {
    drawLine(p.gameSkyFill, b.pt(26f, 22f), b.pt(36f, 41f), strokeWidth = b.s(6.0f), cap = StrokeCap.Round)
    val down = Path().apply { moveTo(b.x(76f), b.y(22f)); quadraticTo(b.x(68f), b.y(60f), b.x(32f), b.y(82f)) }
    drawPath(down, color = p.inkPrimary, style = hookStroke(b.s(5.6f)))
    drawArrowTip(b.pt(32f, 82f), b.pt(41f, 75f), b.pt(42f, 85f), p.gameSkyFill, b.s(3.4f))
}

private fun DrawScope.drawNUpHook(b: HookBoard, p: KanaPalette) {
    drawLine(p.brandFill, b.pt(22f, 30f), b.pt(41f, 39f), strokeWidth = b.s(6.0f), cap = StrokeCap.Round)
    val up = Path().apply { moveTo(b.x(26f), b.y(78f)); quadraticTo(b.x(62f), b.y(68f), b.x(80f), b.y(32f)) }
    drawPath(up, color = p.inkPrimary, style = hookStroke(b.s(5.6f)))
    drawArrowTip(b.pt(80f, 32f), b.pt(71f, 38f), b.pt(81f, 43f), p.brandFill, b.s(3.4f))
}

private fun DrawScope.drawArrowTip(tip: Offset, wingA: Offset, wingB: Offset, color: Color, strokeW: Float) {
    drawLine(color, wingA, tip, strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(color, wingB, tip, strokeWidth = strokeW, cap = StrokeCap.Round)
}
