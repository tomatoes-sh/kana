package app.kana.learn.ui.art

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate

/**
 * Hand-drawn naive 2D thick-marker die-cut zine stamps:
 * 16 distinct chapter stamps, 12 keepsake stamps, 6 mastery tokens,
 * 4 JLPT track emblems, and 6 feature emblems. Zero gradients.
 */
internal fun DrawScope.drawChapterStamp(chapterIndex: Int, locked: Boolean = false) {
    val b = centeredMarkerBoard()
    val ink = MarkerPalette.ink(locked)
    val c = { col: Color -> MarkerPalette.spot(col, locked) }
    drawStickerBaseDisc(b, locked)

    when (((chapterIndex - 1).mod(16)) + 1) {
        1 -> { // Konbini Onigiri
            val tri = poly(b, 50f, 18f, 82f, 78f, 18f, 78f)
            drawMarkerShape(tri, MarkerPalette.CreamBelly, b, locked = locked)
            drawMarkerRect(b, 35f, 54f, 30f, 25f, 4f, MarkerPalette.SumiCharcoal, locked)
            drawCircle(c(MarkerPalette.KuramaVermilion), b.s(4.5f), b.pt(50f, 38f))
            drawCircle(ink, b.s(4.5f), b.pt(50f, 38f), style = markerStroke(b.thinInkWidth))
        }
        2 -> { // Train Ticket Gate
            drawMarkerRect(b, 18f, 28f, 22f, 54f, 5f, MarkerPalette.IndigoSoft, locked)
            drawMarkerRect(b, 60f, 28f, 22f, 54f, 5f, MarkerPalette.IndigoSoft, locked)
            drawMarkerRect(b, 38f, 48f, 24f, 12f, 3f, MarkerPalette.KuramaVermilion, locked)
            drawMarkerRect(b, 22f, 34f, 14f, 10f, 2f, MarkerPalette.LeafMatcha, locked)
            drawLine(c(MarkerPalette.Gold), b.pt(25f, 22f), b.pt(33f, 22f), strokeWidth = b.inkWidth, cap = StrokeCap.Round)
        }
        3 -> { // Rainy Torii
            drawMiniTorii(b, 50f, 56f, 0.92f, locked)
            listOf(24f to 22f, 76f to 20f, 82f to 42f).forEach { (rx, ry) ->
                drawLine(c(MarkerPalette.IndigoSoft), b.pt(rx, ry), b.pt(rx - 4f, ry + 11f), strokeWidth = b.thinInkWidth * 1.2f, cap = StrokeCap.Round)
            }
        }
        4 -> { // Ramen Bowl
            val bowl = Path().apply {
                moveTo(b.x(18f), b.y(48f)); lineTo(b.x(82f), b.y(48f))
                cubicTo(b.x(80f), b.y(78f), b.x(68f), b.y(82f), b.x(50f), b.y(82f))
                cubicTo(b.x(32f), b.y(82f), b.x(20f), b.y(78f), b.x(18f), b.y(48f)); close()
            }
            drawMarkerShape(bowl, MarkerPalette.ClayTerra, b, locked = locked)
            drawLine(c(MarkerPalette.Gold), b.pt(26f, 42f), b.pt(74f, 42f), strokeWidth = b.s(5.5f), cap = StrokeCap.Round)
            drawCircle(c(MarkerPalette.StickerPaper), b.s(8f), b.pt(62f, 43f))
            drawCircle(ink, b.s(8f), b.pt(62f, 43f), style = markerStroke(b.thinInkWidth))
            drawCircle(c(MarkerPalette.BlushPink), b.s(3.2f), b.pt(62f, 43f))
            drawLine(ink, b.pt(24f, 24f), b.pt(60f, 36f), strokeWidth = b.thinInkWidth, cap = StrokeCap.Round)
            drawLine(ink, b.pt(28f, 18f), b.pt(64f, 31f), strokeWidth = b.thinInkWidth, cap = StrokeCap.Round)
        }
        5 -> { // Bento Box
            drawMarkerRect(b, 16f, 24f, 68f, 52f, 9f, MarkerPalette.SumiCharcoal, locked)
            drawMarkerRect(b, 22f, 30f, 28f, 40f, 4f, MarkerPalette.CreamBelly, locked)
            drawCircle(c(MarkerPalette.BandanaRed), b.s(5.5f), b.pt(36f, 50f))
            drawMarkerRect(b, 54f, 30f, 24f, 18f, 4f, MarkerPalette.Gold, locked)
            drawMarkerRect(b, 54f, 52f, 24f, 18f, 4f, MarkerPalette.LeafMatcha, locked)
        }
        6 -> { // Red Postbox
            drawMarkerRect(b, 32f, 34f, 36f, 48f, 5f, MarkerPalette.BandanaRed, locked)
            drawMarkerRect(b, 26f, 22f, 48f, 16f, 8f, MarkerPalette.BandanaRed, locked)
            drawLine(ink, b.pt(38f, 44f), b.pt(62f, 44f), strokeWidth = b.s(4f), cap = StrokeCap.Round)
            // Classic Japanese postal mark T-bar
            drawLine(c(MarkerPalette.StickerPaper), b.pt(41f, 56f), b.pt(59f, 56f), strokeWidth = b.thinInkWidth, cap = StrokeCap.Round)
            drawLine(c(MarkerPalette.StickerPaper), b.pt(42f, 62f), b.pt(58f, 62f), strokeWidth = b.thinInkWidth, cap = StrokeCap.Round)
            drawLine(c(MarkerPalette.StickerPaper), b.pt(50f, 62f), b.pt(50f, 74f), strokeWidth = b.thinInkWidth, cap = StrokeCap.Round)
        }
        7 -> { // Crossing Gate (Fumikiri)
            drawLine(ink, b.pt(34f, 20f), b.pt(34f, 84f), strokeWidth = b.s(5f), cap = StrokeCap.Round)
            drawMarkerRect(b, 18f, 48f, 66f, 10f, 4f, MarkerPalette.Gold, locked)
            listOf(28f, 46f, 64f).forEach { sx ->
                drawLine(ink, b.pt(sx, 49f), b.pt(sx - 5f, 57f), strokeWidth = b.s(3.5f))
            }
            drawCircle(c(MarkerPalette.BandanaRed), b.s(6f), b.pt(26f, 32f))
            drawCircle(c(MarkerPalette.BandanaRed), b.s(6f), b.pt(42f, 32f))
            drawCircle(ink, b.s(6f), b.pt(26f, 32f), style = markerStroke(b.thinInkWidth))
            drawCircle(ink, b.s(6f), b.pt(42f, 32f), style = markerStroke(b.thinInkWidth))
        }
        8 -> { // Bookshop Stack
            drawMarkerRect(b, 20f, 62f, 60f, 16f, 4f, MarkerPalette.Indigo, locked)
            drawMarkerRect(b, 24f, 44f, 54f, 16f, 4f, MarkerPalette.LeafMatcha, locked)
            rotate(-6f, b.pt(50f, 34f)) {
                drawMarkerRect(b, 22f, 26f, 52f, 16f, 4f, MarkerPalette.KuramaVermilion, locked)
                drawLine(c(MarkerPalette.Gold), b.pt(32f, 34f), b.pt(64f, 34f), strokeWidth = b.thinInkWidth)
            }
        }
        9 -> { // Daruma Shelf
            drawMarkerRect(b, 14f, 68f, 72f, 10f, 3f, MarkerPalette.TanukiTaupe, locked)
            listOf(Triple(28f, MarkerPalette.BandanaRed, 11f), Triple(50f, MarkerPalette.Gold, 13f), Triple(72f, MarkerPalette.LeafMatcha, 11f)).forEach { (cx, col, r) ->
                drawCircle(c(col), b.s(r), b.pt(cx, 68f - r))
                drawCircle(ink, b.s(r), b.pt(cx, 68f - r), style = markerStroke(b.thinInkWidth))
                drawCircle(c(MarkerPalette.CreamBelly), b.s(r * 0.55f), b.pt(cx, 65f - r))
                drawCircle(ink, b.s(1.5f), b.pt(cx - 2.6f, 65f - r))
                drawCircle(ink, b.s(1.5f), b.pt(cx + 2.6f, 65f - r))
            }
        }
        10 -> drawMiniLantern(b, locked) // Paper Lantern
        11 -> { // Shinkansen Nose
            val nose = Path().apply {
                moveTo(b.x(16f), b.y(68f)); lineTo(b.x(16f), b.y(38f))
                cubicTo(b.x(48f), b.y(36f), b.x(76f), b.y(46f), b.x(86f), b.y(62f))
                quadraticTo(b.x(86f), b.y(68f), b.x(74f), b.y(68f)); close()
            }
            drawMarkerShape(nose, MarkerPalette.StickerPaper, b, locked = locked)
            drawLine(c(MarkerPalette.Indigo), b.pt(18f, 58f), b.pt(76f, 58f), strokeWidth = b.s(5.5f), cap = StrokeCap.Round)
            drawMarkerRect(b, 26f, 44f, 18f, 8f, 3f, MarkerPalette.SumiCharcoal, locked)
            drawLine(c(MarkerPalette.IndigoSoft), b.pt(22f, 26f), b.pt(56f, 26f), strokeWidth = b.thinInkWidth, cap = StrokeCap.Round)
        }
        12 -> { // Matcha Teacup
            drawMarkerRect(b, 26f, 38f, 48f, 42f, 10f, MarkerPalette.CreamBelly, locked)
            drawMarkerRect(b, 30f, 42f, 40f, 12f, 5f, MarkerPalette.LeafMatcha, locked)
            drawLine(c(MarkerPalette.TanukiTaupe), b.pt(38f, 22f), b.pt(42f, 32f), strokeWidth = b.thinInkWidth, cap = StrokeCap.Round)
            drawLine(c(MarkerPalette.TanukiTaupe), b.pt(58f, 20f), b.pt(54f, 32f), strokeWidth = b.thinInkWidth, cap = StrokeCap.Round)
        }
        13 -> { // Stamp Book (Goshuincho)
            drawMarkerRect(b, 16f, 26f, 34f, 50f, 4f, MarkerPalette.CreamBelly, locked)
            drawMarkerRect(b, 50f, 26f, 34f, 50f, 4f, MarkerPalette.CreamBelly, locked)
            drawMarkerRect(b, 58f, 42f, 18f, 18f, 3f, MarkerPalette.BandanaRed, locked)
            drawLine(ink, b.pt(24f, 38f), b.pt(42f, 38f), strokeWidth = b.thinInkWidth, cap = StrokeCap.Round)
            drawLine(ink, b.pt(24f, 50f), b.pt(39f, 50f), strokeWidth = b.thinInkWidth, cap = StrokeCap.Round)
        }
        14 -> { // Newspaper (Shinbun)
            drawMarkerRect(b, 20f, 20f, 60f, 60f, 5f, MarkerPalette.WashiCard, locked)
            drawMarkerRect(b, 60f, 26f, 13f, 28f, 2f, MarkerPalette.BandanaRed, locked)
            listOf(28f, 38f, 48f).forEach { cx ->
                drawLine(ink, b.pt(cx, 28f), b.pt(cx, 70f), strokeWidth = b.thinInkWidth, cap = StrokeCap.Round)
            }
        }
        15 -> { // Vending Machine
            drawMarkerRect(b, 24f, 16f, 52f, 68f, 6f, MarkerPalette.BandanaRed, locked)
            drawMarkerRect(b, 30f, 22f, 40f, 28f, 3f, MarkerPalette.StickerPaper, locked)
            listOf(36f to MarkerPalette.LeafMatcha, 46f to MarkerPalette.IndigoSoft, 56f to MarkerPalette.Gold, 64f to MarkerPalette.KuramaVermilion).forEach { (cx, col) ->
                drawMarkerRect(b, cx - 3f, 26f, 6f, 10f, 1.5f, col, locked)
                drawMarkerRect(b, cx - 3f, 38f, 6f, 9f, 1.5f, col, locked)
            }
            drawMarkerRect(b, 30f, 62f, 40f, 14f, 3f, MarkerPalette.SumiCharcoal, locked)
        }
        else -> { // 16: Mountain Torii
            val fuji = poly(b, 14f, 78f, 42f, 30f, 58f, 30f, 86f, 78f)
            drawMarkerShape(fuji, MarkerPalette.Indigo, b, locked = locked)
            val snow = poly(b, 42f, 30f, 58f, 30f, 65f, 43f, 55f, 39f, 45f, 43f, 35f, 43f)
            drawMarkerShape(snow, MarkerPalette.StickerPaper, b, b.thinInkWidth, locked)
            drawCircle(c(MarkerPalette.Gold), b.s(7f), b.pt(74f, 26f))
            drawMiniTorii(b, 50f, 70f, 0.52f, locked)
        }
    }
}

internal fun DrawScope.drawKeepsakeOrEmblemStamp(key: String, locked: Boolean = false) {
    val b = centeredMarkerBoard()
    val ink = MarkerPalette.ink(locked)
    val c = { col: Color -> MarkerPalette.spot(col, locked) }
    drawStickerBaseDisc(b, locked)

    when (key) {
        "badge3d_first_hanko", "avatar_daruma" -> {
            if (key == "avatar_daruma") {
                drawCircle(c(MarkerPalette.BandanaRed), b.s(31f), b.pt(50f, 52f))
                drawCircle(ink, b.s(31f), b.pt(50f, 52f), style = markerStroke(b.inkWidth))
                drawOval(c(MarkerPalette.CreamBelly), b.pt(29f, 32f), Size(b.s(42f), b.s(26f)))
                drawCircle(ink, b.s(4.8f), b.pt(41f, 45f))
                drawCircle(ink, b.s(4.8f), b.pt(59f, 45f))
                drawLine(c(MarkerPalette.Gold), b.pt(32f, 69f), b.pt(68f, 69f), strokeWidth = b.s(4f), cap = StrokeCap.Round)
            } else {
                drawMarkerRect(b, 24f, 24f, 52f, 52f, 9f, MarkerPalette.BandanaRed, locked)
                drawRoundRect(c(MarkerPalette.StickerPaper), b.pt(31f, 31f), Size(b.s(38f), b.s(38f)), CornerRadius(b.s(5f)), style = markerStroke(b.thinInkWidth))
                drawLine(c(MarkerPalette.StickerPaper), b.pt(40f, 42f), b.pt(60f, 42f), strokeWidth = b.inkWidth, cap = StrokeCap.Round)
                drawLine(c(MarkerPalette.StickerPaper), b.pt(50f, 37f), b.pt(50f, 62f), strokeWidth = b.inkWidth, cap = StrokeCap.Round)
                drawLine(c(MarkerPalette.StickerPaper), b.pt(38f, 54f), b.pt(62f, 54f), strokeWidth = b.thinInkWidth, cap = StrokeCap.Round)
            }
        }
        "badge3d_streak_3" -> { // 3-Day Ember
            val flame = Path().apply {
                moveTo(b.x(50f), b.y(18f))
                cubicTo(b.x(74f), b.y(38f), b.x(78f), b.y(66f), b.x(50f), b.y(82f))
                cubicTo(b.x(22f), b.y(66f), b.x(26f), b.y(38f), b.x(50f), b.y(18f)); close()
            }
            drawMarkerShape(flame, MarkerPalette.KuramaVermilion, b, locked = locked)
            drawCircle(c(MarkerPalette.Gold), b.s(11f), b.pt(50f, 62f))
        }
        "badge3d_streak_7" -> drawMiniLantern(b, locked)
        "badge3d_lookalike_sniper", "ic3d_feat_lookalike_mirror" -> { // Magnifying Loupe
            drawLine(c(MarkerPalette.TanukiDeep), b.pt(59f, 59f), b.pt(79f, 79f), strokeWidth = b.s(8f), cap = StrokeCap.Round)
            drawCircle(c(MarkerPalette.Gold), b.s(23f), b.pt(44f, 44f))
            drawCircle(c(MarkerPalette.StickerPaper), b.s(16f), b.pt(44f, 44f))
            drawCircle(ink, b.s(23f), b.pt(44f, 44f), style = markerStroke(b.inkWidth))
            drawCircle(c(MarkerPalette.KuramaVermilion), b.s(4f), b.pt(39f, 44f))
            drawCircle(c(MarkerPalette.Indigo), b.s(4f), b.pt(49f, 44f))
        }
        "badge3d_sub_2s" -> { // Hourglass
            drawMarkerRect(b, 26f, 18f, 48f, 8f, 3f, MarkerPalette.TanukiDeep, locked)
            drawMarkerRect(b, 26f, 74f, 48f, 8f, 3f, MarkerPalette.TanukiDeep, locked)
            val glass = poly(b, 32f, 26f, 68f, 26f, 52f, 50f, 68f, 74f, 32f, 74f, 48f, 50f)
            drawMarkerShape(glass, MarkerPalette.Gold, b, locked = locked)
        }
        "badge3d_leech_tamer" -> { // Kintsugi Cup
            drawMarkerRect(b, 24f, 34f, 52f, 44f, 12f, MarkerPalette.Indigo, locked)
            val crack = Path().apply {
                moveTo(b.x(44f), b.y(35f)); lineTo(b.x(53f), b.y(50f)); lineTo(b.x(46f), b.y(62f)); lineTo(b.x(58f), b.y(76f))
            }
            drawPath(crack, color = c(MarkerPalette.Gold), style = markerStroke(b.s(4.2f)))
        }
        "badge3d_hiragana_gate" -> drawMiniTorii(b, 50f, 58f, 0.96f, locked)
        "badge3d_katakana_clear" -> drawTsuruVector(AnimalMotionState(mood = AnimalMood.PROUD, showStickerBorder = false, locked = locked))
        "badge3d_mature_100" -> { // Wooden Ema Plaque
            val ema = poly(b, 20f, 38f, 50f, 20f, 80f, 38f, 78f, 78f, 22f, 78f)
            drawMarkerShape(ema, MarkerPalette.ShibaOchre, b, locked = locked)
            drawCircle(c(MarkerPalette.BandanaRed), b.s(5f), b.pt(50f, 31f))
            drawLine(ink, b.pt(36f, 50f), b.pt(64f, 50f), strokeWidth = b.inkWidth, cap = StrokeCap.Round)
            drawLine(ink, b.pt(40f, 62f), b.pt(60f, 62f), strokeWidth = b.thinInkWidth, cap = StrokeCap.Round)
        }
        "badge3d_n5_finisher", "rank3d_track_n5" -> { // Wakaba Double Leaf
            val leftLeaf = poly(b, 50f, 36f, 24f, 22f, 24f, 60f, 50f, 78f)
            val rightLeaf = poly(b, 50f, 36f, 76f, 22f, 76f, 60f, 50f, 78f)
            drawMarkerShape(leftLeaf, MarkerPalette.LeafMatcha, b, locked = locked)
            drawMarkerShape(rightLeaf, MarkerPalette.Gold, b, locked = locked)
        }
        "badge3d_n4_n3_finisher", "rank3d_track_n4", "rank3d_track_n3" -> { // Autumn Momiji Maple
            val col = if (key == "rank3d_track_n4") MarkerPalette.ShibaOchre else MarkerPalette.KuramaVermilion
            val leaf = poly(b, 50f, 16f, 58f, 38f, 80f, 34f, 65f, 54f, 76f, 70f, 52f, 64f, 50f, 84f, 48f, 64f, 24f, 70f, 35f, 54f, 20f, 34f, 42f, 38f)
            drawMarkerShape(leaf, col, b, locked = locked)
        }
        "badge3d_n2_finisher", "rank3d_track_n2" -> { // Temari Embroidered Ball
            drawCircle(c(MarkerPalette.Indigo), b.s(30f), b.pt(50f, 50f))
            drawCircle(ink, b.s(30f), b.pt(50f, 50f), style = markerStroke(b.inkWidth))
            drawLine(c(MarkerPalette.Gold), b.pt(24f, 50f), b.pt(76f, 50f), strokeWidth = b.s(4f))
            drawLine(c(MarkerPalette.KuramaVermilion), b.pt(50f, 24f), b.pt(50f, 76f), strokeWidth = b.s(4f))
            drawCircle(c(MarkerPalette.StickerPaper), b.s(6f), b.pt(50f, 50f))
        }
        "rank3d_l0_seed" -> {
            drawOval(c(MarkerPalette.TanukiDeep), b.pt(36f, 32f), Size(b.s(28f), b.s(38f)))
            drawOval(ink, b.pt(36f, 32f), Size(b.s(28f), b.s(38f)), style = markerStroke(b.inkWidth))
        }
        "rank3d_l1_sprout" -> {
            drawLine(c(MarkerPalette.LeafMatcha), b.pt(50f, 78f), b.pt(50f, 46f), strokeWidth = b.inkWidth, cap = StrokeCap.Round)
            drawOval(c(MarkerPalette.LeafMatcha), b.pt(24f, 32f), Size(b.s(26f), b.s(18f)))
            drawOval(c(MarkerPalette.MatchaLight), b.pt(50f, 30f), Size(b.s(26f), b.s(18f)))
            drawOval(ink, b.pt(24f, 32f), Size(b.s(26f), b.s(18f)), style = markerStroke(b.thinInkWidth))
            drawOval(ink, b.pt(50f, 30f), Size(b.s(26f), b.s(18f)), style = markerStroke(b.thinInkWidth))
        }
        "rank3d_l2_wood" -> drawMarkerRect(b, 26f, 24f, 48f, 52f, 8f, MarkerPalette.TanukiTaupe, locked)
        "rank3d_l3_ceramic" -> {
            drawCircle(c(MarkerPalette.IndigoSoft), b.s(28f), b.pt(50f, 50f))
            drawCircle(ink, b.s(28f), b.pt(50f, 50f), style = markerStroke(b.inkWidth))
            drawCircle(c(MarkerPalette.StickerPaper), b.s(10f), b.pt(50f, 50f))
        }
        "rank3d_l4_gold" -> drawRisoSparkle(b.pt(50f, 50f), b.s(32f), MarkerPalette.Gold, b.inkWidth, locked)
        "rank3d_l5_jade" -> { // Jade Magatama Comma Jewel
            drawCircle(c(MarkerPalette.LeafMatcha), b.s(24f), b.pt(48f, 44f))
            drawCircle(ink, b.s(24f), b.pt(48f, 44f), style = markerStroke(b.inkWidth))
            drawCircle(c(MarkerPalette.StickerPaper), b.s(7f), b.pt(48f, 40f))
        }
        "ic3d_feat_kanji_block" -> {
            drawMarkerRect(b, 22f, 22f, 56f, 56f, 10f, MarkerPalette.ShibaOchre, locked)
            drawLine(ink, b.pt(36f, 42f), b.pt(64f, 42f), strokeWidth = b.inkWidth, cap = StrokeCap.Round)
            drawLine(ink, b.pt(50f, 30f), b.pt(50f, 68f), strokeWidth = b.inkWidth, cap = StrokeCap.Round)
            drawLine(ink, b.pt(38f, 64f), b.pt(50f, 46f), strokeWidth = b.thinInkWidth, cap = StrokeCap.Round)
            drawLine(ink, b.pt(62f, 64f), b.pt(50f, 46f), strokeWidth = b.thinInkWidth, cap = StrokeCap.Round)
        }
        "ic3d_feat_grammar_bridge" -> {
            val arch = Path().apply {
                moveTo(b.x(18f), b.y(66f)); quadraticTo(b.x(50f), b.y(22f), b.x(82f), b.y(66f))
            }
            drawPath(arch, color = c(MarkerPalette.KuramaVermilion), style = markerStroke(b.s(9f)))
            drawPath(arch, color = ink, style = markerStroke(b.thinInkWidth))
            drawLine(c(MarkerPalette.IndigoSoft), b.pt(20f, 74f), b.pt(80f, 74f), strokeWidth = b.inkWidth, cap = StrokeCap.Round)
        }
        "ic3d_feat_speed_bell", "ic3d_feat_audio_bell" -> {
            val bell = Path().apply {
                moveTo(b.x(30f), b.y(66f))
                cubicTo(b.x(30f), b.y(32f), b.x(38f), b.y(24f), b.x(50f), b.y(24f))
                cubicTo(b.x(62f), b.y(24f), b.x(70f), b.y(32f), b.x(70f), b.y(66f)); close()
            }
            val col = if (key == "ic3d_feat_speed_bell") MarkerPalette.Gold else MarkerPalette.LeafMatcha
            drawMarkerShape(bell, col, b, locked = locked)
            drawCircle(c(MarkerPalette.BandanaRed), b.s(6f), b.pt(50f, 72f))
            drawCircle(ink, b.s(6f), b.pt(50f, 72f), style = markerStroke(b.thinInkWidth))
        }
        "ic3d_feat_deck_box" -> {
            drawMarkerRect(b, 20f, 34f, 60f, 44f, 7f, MarkerPalette.Indigo, locked)
            drawMarkerRect(b, 28f, 22f, 44f, 20f, 4f, MarkerPalette.StickerPaper, locked)
            drawLine(c(MarkerPalette.KuramaVermilion), b.pt(36f, 30f), b.pt(64f, 30f), strokeWidth = b.thinInkWidth, cap = StrokeCap.Round)
        }
        else -> drawRisoSparkle(b.pt(50f, 50f), b.s(26f), MarkerPalette.KuramaVermilion, b.inkWidth, locked)
    }
}

private fun DrawScope.drawStickerBaseDisc(b: MarkerBoard, locked: Boolean) {
    val bg = if (locked) MarkerPalette.StickerPaper.copy(alpha = 0.72f) else MarkerPalette.StickerPaper
    drawCircle(color = bg, radius = b.s(46f), center = b.pt(50f, 50f))
    drawCircle(color = MarkerPalette.ink(locked).copy(alpha = 0.16f), radius = b.s(44.5f), center = b.pt(50f, 50f), style = markerStroke(b.thinInkWidth * 0.7f))
}

private fun DrawScope.drawMarkerRect(b: MarkerBoard, x: Float, y: Float, w: Float, h: Float, r: Float, fill: Color, locked: Boolean) {
    val cr = CornerRadius(b.s(r))
    drawRoundRect(MarkerPalette.spot(fill, locked), b.pt(x, y), Size(b.s(w), b.s(h)), cr)
    drawRoundRect(MarkerPalette.ink(locked), b.pt(x, y), Size(b.s(w), b.s(h)), cr, style = markerStroke(b.thinInkWidth))
}

private fun DrawScope.drawMiniTorii(b: MarkerBoard, cx: Float, baseY: Float, scale: Float, locked: Boolean) {
    val red = MarkerPalette.spot(MarkerPalette.BandanaRed, locked)
    val ink = MarkerPalette.ink(locked)
    val w = 64f * scale
    val h = 54f * scale
    val topY = baseY - h
    drawMarkerRect(b, cx - w * 0.34f, topY + h * 0.18f, w * 0.12f, h * 0.82f, 2f, MarkerPalette.BandanaRed, locked)
    drawMarkerRect(b, cx + w * 0.22f, topY + h * 0.18f, w * 0.12f, h * 0.82f, 2f, MarkerPalette.BandanaRed, locked)
    drawMarkerRect(b, cx - w * 0.44f, topY + h * 0.32f, w * 0.88f, h * 0.13f, 2f, MarkerPalette.BandanaRed, locked)
    val topBar = Path().apply {
        moveTo(b.x(cx - w * 0.52f), b.y(topY + h * 0.06f))
        quadraticTo(b.x(cx), b.y(topY + h * 0.20f), b.x(cx + w * 0.52f), b.y(topY + h * 0.06f))
        lineTo(b.x(cx + w * 0.48f), b.y(topY + h * 0.22f))
        quadraticTo(b.x(cx), b.y(topY + h * 0.30f), b.x(cx - w * 0.48f), b.y(topY + h * 0.22f)); close()
    }
    drawPath(topBar, color = red)
    drawPath(topBar, color = ink, style = markerStroke(b.thinInkWidth))
}

private fun DrawScope.drawMiniLantern(b: MarkerBoard, locked: Boolean) {
    val ink = MarkerPalette.ink(locked)
    drawLine(ink, b.pt(50f, 14f), b.pt(50f, 24f), strokeWidth = b.thinInkWidth, cap = StrokeCap.Round)
    drawMarkerRect(b, 38f, 22f, 24f, 8f, 2f, MarkerPalette.SumiCharcoal, locked)
    drawMarkerRect(b, 26f, 29f, 48f, 42f, 20f, MarkerPalette.KuramaVermilion, locked)
    drawLine(ink, b.pt(28f, 43f), b.pt(72f, 43f), strokeWidth = b.thinInkWidth * 0.7f)
    drawLine(ink, b.pt(28f, 57f), b.pt(72f, 57f), strokeWidth = b.thinInkWidth * 0.7f)
    drawMarkerRect(b, 38f, 70f, 24f, 8f, 2f, MarkerPalette.SumiCharcoal, locked)
    drawLine(MarkerPalette.spot(MarkerPalette.Gold, locked), b.pt(50f, 78f), b.pt(50f, 88f), strokeWidth = b.s(3.5f), cap = StrokeCap.Round)
}

private fun poly(b: MarkerBoard, vararg pts: Float): Path = Path().apply {
    moveTo(b.x(pts[0]), b.y(pts[1]))
    var i = 2
    while (i + 1 < pts.size) {
        lineTo(b.x(pts[i]), b.y(pts[i + 1]))
        i += 2
    }
    close()
}
