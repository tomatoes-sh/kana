package app.kana.learn.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.theme.KanaSpacing

internal val InkColor = SolidColor(Color.Black)

internal fun kanaIcon(
    name: String,
    block: ImageVector.Builder.() -> Unit,
): ImageVector = ImageVector.Builder(
    name = "KanaIcon.$name",
    defaultWidth = KanaSpacing.iconStandard,
    defaultHeight = KanaSpacing.iconStandard,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply(block).build()

internal fun ImageVector.Builder.duotoneFill(
    alpha: Float = KanaAlphas.duotoneIcon,
    pathFillType: PathFillType = PathFillType.NonZero,
    block: PathBuilder.() -> Unit,
) {
    path(fill = InkColor, fillAlpha = alpha, pathFillType = pathFillType, pathBuilder = block)
}

internal fun ImageVector.Builder.inkStroke(
    width: Float = 2.05f,
    block: PathBuilder.() -> Unit,
) {
    path(
        stroke = InkColor,
        strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = block,
    )
}

internal fun ImageVector.Builder.inkDot(cx: Float, cy: Float, r: Float = 1.25f) {
    path(fill = InkColor) {
        moveTo(cx + r, cy)
        arcTo(r, r, 0f, true, true, cx - r, cy)
        arcTo(r, r, 0f, true, true, cx + r, cy)
        close()
    }
}

internal fun buildHomeIcon(): ImageVector = kanaIcon("Home") {
    duotoneFill {
        moveTo(5.5f, 11.2f)
        lineTo(12f, 5.4f)
        lineTo(18.5f, 11.2f)
        lineTo(18.5f, 18.8f)
        quadTo(18.5f, 20f, 17.3f, 20f)
        lineTo(6.7f, 20f)
        quadTo(5.5f, 20f, 5.5f, 18.8f)
        close()
    }
    inkStroke {
        moveTo(3.5f, 10.6f)
        quadTo(12f, 3.2f, 12f, 3.2f)
        lineTo(20.5f, 10.6f)
        moveTo(5.5f, 9.8f)
        lineTo(5.5f, 18.5f)
        quadTo(5.5f, 20f, 7f, 20f)
        lineTo(17f, 20f)
        quadTo(18.5f, 20f, 18.5f, 18.5f)
        lineTo(18.5f, 9.8f)
        moveTo(9.8f, 20f)
        lineTo(9.8f, 14.5f)
        quadTo(9.8f, 13.2f, 11.1f, 13.2f)
        lineTo(12.9f, 13.2f)
        quadTo(14.2f, 13.2f, 14.2f, 14.5f)
        lineTo(14.2f, 20f)
    }
}

internal fun buildPathIcon(): ImageVector = kanaIcon("Path") {
    duotoneFill {
        moveTo(16.5f, 6.2f)
        arcTo(3.2f, 3.2f, 0f, true, true, 16.49f, 6.19f)
        close()
    }
    inkStroke {
        moveTo(5.5f, 19.5f)
        curveTo(5.5f, 14.5f, 14.5f, 15.8f, 14.5f, 11.5f)
        curveTo(14.5f, 8.2f, 8.5f, 9.5f, 8.5f, 6.2f)
        curveTo(8.5f, 4.3f, 10.5f, 3.8f, 13.2f, 4.4f)
    }
    inkStroke {
        moveTo(16.5f, 9.4f)
        arcTo(3.2f, 3.2f, 0f, true, true, 16.51f, 9.4f)
    }
    inkDot(16.5f, 6.2f, 1.0f)
    inkDot(5.5f, 19.5f, 1.4f)
}

internal fun buildReviewIcon(): ImageVector = kanaIcon("Review") {
    duotoneFill {
        moveTo(5.5f, 8.2f)
        quadTo(5.5f, 6.5f, 7.2f, 6.5f)
        lineTo(17.8f, 6.5f)
        quadTo(19.5f, 6.5f, 19.5f, 8.2f)
        lineTo(19.5f, 17.8f)
        quadTo(19.5f, 19.5f, 17.8f, 19.5f)
        lineTo(7.2f, 19.5f)
        quadTo(5.5f, 19.5f, 5.5f, 17.8f)
        close()
    }
    inkStroke {
        moveTo(7.5f, 4.2f)
        lineTo(16.5f, 4.2f)
        moveTo(5.5f, 8.2f)
        quadTo(5.5f, 6.5f, 7.2f, 6.5f)
        lineTo(17.8f, 6.5f)
        quadTo(19.5f, 6.5f, 19.5f, 8.2f)
        lineTo(19.5f, 17.8f)
        quadTo(19.5f, 19.5f, 17.8f, 19.5f)
        lineTo(7.2f, 19.5f)
        quadTo(5.5f, 19.5f, 5.5f, 17.8f)
        close()
        moveTo(9.2f, 11.4f)
        lineTo(15.8f, 11.4f)
        moveTo(9.2f, 15.0f)
        lineTo(13.6f, 15.0f)
    }
}

internal fun buildLibraryIcon(): ImageVector = kanaIcon("Library") {
    duotoneFill {
        moveTo(5f, 5.8f)
        quadTo(5f, 4.5f, 6.4f, 4.5f)
        lineTo(10.5f, 4.5f)
        quadTo(12f, 4.5f, 12f, 6.2f)
        lineTo(12f, 19.2f)
        lineTo(6.4f, 18.6f)
        quadTo(5f, 18.5f, 5f, 17.1f)
        close()
    }
    inkStroke {
        moveTo(4.5f, 6.0f)
        quadTo(4.5f, 4.5f, 6.0f, 4.5f)
        lineTo(9.6f, 4.5f)
        quadTo(12f, 4.5f, 12f, 6.8f)
        lineTo(12f, 19.4f)
        quadTo(9.6f, 18.1f, 6.0f, 18.4f)
        quadTo(4.5f, 18.5f, 4.5f, 17.0f)
        close()
        moveTo(19.5f, 6.0f)
        quadTo(19.5f, 4.5f, 18.0f, 4.5f)
        lineTo(14.4f, 4.5f)
        quadTo(12f, 4.5f, 12f, 6.8f)
        lineTo(12f, 19.4f)
        quadTo(14.4f, 18.1f, 18.0f, 18.4f)
        quadTo(19.5f, 18.5f, 19.5f, 17.0f)
        close()
    }
}

internal fun buildSearchIcon(): ImageVector = kanaIcon("Search") {
    duotoneFill {
        moveTo(16.8f, 10.8f)
        arcTo(6f, 6f, 0f, true, true, 4.8f, 10.8f)
        arcTo(6f, 6f, 0f, true, true, 16.8f, 10.8f)
        close()
    }
    inkStroke {
        moveTo(16.8f, 10.8f)
        arcTo(6f, 6f, 0f, true, true, 4.8f, 10.8f)
        arcTo(6f, 6f, 0f, true, true, 16.8f, 10.8f)
        moveTo(15.3f, 15.3f)
        lineTo(19.8f, 19.8f)
    }
}

internal fun buildSettingsIcon(): ImageVector = kanaIcon("Settings") {
    duotoneFill {
        moveTo(15.0f, 12.0f)
        arcTo(3.0f, 3.0f, 0f, true, true, 9.0f, 12.0f)
        arcTo(3.0f, 3.0f, 0f, true, true, 15.0f, 12.0f)
        close()
    }
    inkStroke(width = 1.95f) {
        // Connected 6-tooth rounded mechanical settings gear (unmistakable vs sun/brightness)
        moveTo(10.3f, 3.6f)
        lineTo(13.7f, 3.6f)
        lineTo(14.3f, 5.7f)
        lineTo(16.2f, 6.7f)
        lineTo(18.2f, 5.9f)
        lineTo(19.9f, 8.8f)
        lineTo(18.3f, 10.3f)
        lineTo(18.3f, 13.7f)
        lineTo(19.9f, 15.2f)
        lineTo(18.2f, 18.1f)
        lineTo(16.2f, 17.3f)
        lineTo(14.3f, 18.3f)
        lineTo(13.7f, 20.4f)
        lineTo(10.3f, 20.4f)
        lineTo(9.7f, 18.3f)
        lineTo(7.8f, 17.3f)
        lineTo(5.8f, 18.1f)
        lineTo(4.1f, 15.2f)
        lineTo(5.7f, 13.7f)
        lineTo(5.7f, 10.3f)
        lineTo(4.1f, 8.8f)
        lineTo(5.8f, 5.9f)
        lineTo(7.8f, 6.7f)
        lineTo(9.7f, 5.7f)
        close()
        moveTo(15.0f, 12.0f)
        arcTo(3.0f, 3.0f, 0f, true, true, 9.0f, 12.0f)
        arcTo(3.0f, 3.0f, 0f, true, true, 15.0f, 12.0f)
    }
}

internal fun buildSpeakerIcon(): ImageVector = kanaIcon("Speaker") {
    duotoneFill {
        moveTo(4.5f, 9.6f)
        lineTo(8.3f, 9.6f)
        lineTo(13.2f, 5.5f)
        lineTo(13.2f, 18.5f)
        lineTo(8.3f, 14.4f)
        lineTo(4.5f, 14.4f)
        close()
    }
    inkStroke {
        moveTo(4.5f, 10.2f)
        quadTo(4.5f, 9.4f, 5.3f, 9.4f)
        lineTo(8.4f, 9.4f)
        lineTo(13.2f, 5.4f)
        lineTo(13.2f, 18.6f)
        lineTo(8.4f, 14.6f)
        lineTo(5.3f, 14.6f)
        quadTo(4.5f, 14.6f, 4.5f, 13.8f)
        close()
        moveTo(16.3f, 9.2f)
        quadTo(18.0f, 12f, 16.3f, 14.8f)
        moveTo(18.8f, 6.8f)
        quadTo(21.4f, 12f, 18.8f, 17.2f)
    }
}

internal fun buildSlow075Icon(): ImageVector = kanaIcon("Slow075") {
    duotoneFill {
        moveTo(19.5f, 13.0f)
        arcTo(7.5f, 7.5f, 0f, true, true, 4.5f, 13.0f)
        arcTo(7.5f, 7.5f, 0f, true, true, 19.5f, 13.0f)
        close()
    }
    inkStroke {
        moveTo(9.5f, 3.6f)
        lineTo(14.5f, 3.6f)
        moveTo(12f, 3.6f)
        lineTo(12f, 5.5f)
        moveTo(19.5f, 13.0f)
        arcTo(7.5f, 7.5f, 0f, true, true, 4.5f, 13.0f)
        arcTo(7.5f, 7.5f, 0f, true, true, 19.5f, 13.0f)
        moveTo(12f, 9.2f)
        lineTo(12f, 13.0f)
        lineTo(14.8f, 14.8f)
    }
}

internal fun buildFlameIcon(): ImageVector = kanaIcon("Flame") {
    duotoneFill {
        moveTo(12.2f, 3.6f)
        curveTo(15.6f, 7.0f, 18.2f, 9.8f, 18.2f, 14.0f)
        arcTo(6.2f, 6.2f, 0f, true, true, 5.8f, 14.0f)
        curveTo(5.8f, 11.4f, 7.1f, 9.4f, 8.4f, 8.0f)
        curveTo(8.8f, 9.8f, 9.8f, 10.6f, 10.6f, 9.4f)
        curveTo(11.6f, 7.8f, 11.4f, 5.6f, 12.2f, 3.6f)
        close()
    }
    inkStroke {
        moveTo(12.2f, 3.6f)
        curveTo(15.6f, 7.0f, 18.2f, 9.8f, 18.2f, 14.0f)
        arcTo(6.2f, 6.2f, 0f, true, true, 5.8f, 14.0f)
        curveTo(5.8f, 11.4f, 7.1f, 9.4f, 8.4f, 8.0f)
        curveTo(8.8f, 9.8f, 9.8f, 10.6f, 10.6f, 9.4f)
        curveTo(11.6f, 7.8f, 11.4f, 5.6f, 12.2f, 3.6f)
        close()
        moveTo(12.0f, 13.0f)
        curveTo(13.4f, 14.4f, 13.9f, 15.8f, 13.4f, 17.0f)
        quadTo(12.0f, 18.5f, 10.6f, 17.0f)
        curveTo(10.1f, 15.8f, 10.8f, 14.4f, 12.0f, 13.0f)
    }
}
