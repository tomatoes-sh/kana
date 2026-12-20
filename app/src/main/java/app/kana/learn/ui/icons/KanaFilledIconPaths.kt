package app.kana.learn.ui.icons

import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path

/**
 * Tier 1 optical Filled variants for active Liquid Glass tab bar icons
 * plus iOS-native ChevronLeft (<) and AlertCircle (!) system symbols.
 */
internal fun buildHomeFilledIcon(): ImageVector = kanaIcon("HomeFilled") {
    // Solid pitched roof + rounded house silhouette with EvenOdd arched doorway cutout
    path(fill = InkColor, pathFillType = PathFillType.EvenOdd) {
        moveTo(12.0f, 3.0f)
        lineTo(20.6f, 10.3f)
        quadTo(21.1f, 10.8f, 20.6f, 11.4f)
        lineTo(19.3f, 12.1f)
        lineTo(19.3f, 18.6f)
        quadTo(19.3f, 20.2f, 17.7f, 20.2f)
        lineTo(6.3f, 20.2f)
        quadTo(4.7f, 20.2f, 4.7f, 18.6f)
        lineTo(4.7f, 12.1f)
        lineTo(3.4f, 11.4f)
        quadTo(2.9f, 10.8f, 3.4f, 10.3f)
        close()
        // Negative-space doorway arch cutout
        moveTo(9.8f, 20.2f)
        lineTo(9.8f, 14.3f)
        quadTo(9.8f, 12.9f, 11.2f, 12.9f)
        lineTo(12.8f, 12.9f)
        quadTo(14.2f, 12.9f, 14.2f, 14.3f)
        lineTo(14.2f, 20.2f)
        close()
    }
}

internal fun buildPathFilledIcon(): ImageVector = kanaIcon("PathFilled") {
    // Bold optical S-trail road
    inkStroke(width = 3.1f) {
        moveTo(5.6f, 19.2f)
        curveTo(5.6f, 14.5f, 14.2f, 15.7f, 14.2f, 11.7f)
        curveTo(14.2f, 8.6f, 8.4f, 9.6f, 8.4f, 6.6f)
        curveTo(8.4f, 4.9f, 10.0f, 4.4f, 12.1f, 4.8f)
    }
    // Solid trailhead badge
    inkDot(5.6f, 19.2f, 2.45f)
    // Solid teardrop map-pin destination with EvenOdd center hole (unmistakably Filled vs Outlined)
    path(fill = InkColor, pathFillType = PathFillType.EvenOdd) {
        moveTo(16.6f, 2.8f)
        arcTo(4.4f, 4.4f, 0f, true, true, 12.2f, 7.2f)
        arcTo(4.4f, 4.4f, 0f, false, true, 16.6f, 2.8f)
        close()
        moveTo(18.2f, 7.2f)
        arcTo(1.6f, 1.6f, 0f, true, true, 15.0f, 7.2f)
        arcTo(1.6f, 1.6f, 0f, true, true, 18.2f, 7.2f)
        close()
    }
}

internal fun buildReviewFilledIcon(): ImageVector = kanaIcon("ReviewFilled") {
    // Top stacked card ridge
    inkStroke(width = 2.3f) {
        moveTo(7.4f, 4.1f)
        lineTo(16.6f, 4.1f)
    }
    // Solid front flashcard with crisp EvenOdd ruled cutout slots
    path(fill = InkColor, pathFillType = PathFillType.EvenOdd) {
        moveTo(5.0f, 8.2f)
        quadTo(5.0f, 6.3f, 6.9f, 6.3f)
        lineTo(18.1f, 6.3f)
        quadTo(20.0f, 6.3f, 20.0f, 8.2f)
        lineTo(20.0f, 18.1f)
        quadTo(20.0f, 20.0f, 18.1f, 20.0f)
        lineTo(6.9f, 20.0f)
        quadTo(5.0f, 20.0f, 5.0f, 18.1f)
        close()
        // Cutout line 1
        moveTo(8.5f, 10.6f)
        lineTo(16.5f, 10.6f)
        lineTo(16.5f, 12.3f)
        lineTo(8.5f, 12.3f)
        close()
        // Cutout line 2
        moveTo(8.5f, 14.3f)
        lineTo(14.1f, 14.3f)
        lineTo(14.1f, 16.0f)
        lineTo(8.5f, 16.0f)
        close()
    }
}

internal fun buildLibraryFilledIcon(): ImageVector = kanaIcon("LibraryFilled") {
    // Solid dual open-book pages with crisp negative-space spine
    path(fill = InkColor) {
        moveTo(4.2f, 5.8f)
        quadTo(4.2f, 4.2f, 5.8f, 4.2f)
        lineTo(9.4f, 4.2f)
        quadTo(11.3f, 4.2f, 11.3f, 6.2f)
        lineTo(11.3f, 19.6f)
        quadTo(9.1f, 18.3f, 5.8f, 18.6f)
        quadTo(4.2f, 18.7f, 4.2f, 17.1f)
        close()
    }
    path(fill = InkColor) {
        moveTo(19.8f, 5.8f)
        quadTo(19.8f, 4.2f, 18.2f, 4.2f)
        lineTo(14.6f, 4.2f)
        quadTo(12.7f, 4.2f, 12.7f, 6.2f)
        lineTo(12.7f, 19.6f)
        quadTo(14.9f, 18.3f, 18.2f, 18.6f)
        quadTo(19.8f, 18.7f, 19.8f, 17.1f)
        close()
    }
}

internal fun buildSearchFilledIcon(): ImageVector = kanaIcon("SearchFilled") {
    // Bold optical filled lens with EvenOdd center highlight cutout + bold stem
    path(fill = InkColor, pathFillType = PathFillType.EvenOdd) {
        moveTo(17.4f, 10.6f)
        arcTo(6.8f, 6.8f, 0f, true, true, 3.8f, 10.6f)
        arcTo(6.8f, 6.8f, 0f, true, true, 17.4f, 10.6f)
        close()
        moveTo(13.8f, 10.6f)
        arcTo(3.2f, 3.2f, 0f, true, true, 7.4f, 10.6f)
        arcTo(3.2f, 3.2f, 0f, true, true, 13.8f, 10.6f)
        close()
    }
    inkStroke(width = 2.65f) {
        moveTo(15.4f, 15.4f)
        lineTo(20.0f, 20.0f)
    }
}

internal fun buildChevronLeftIcon(): ImageVector = kanaIcon("ChevronLeft") {
    inkStroke(width = 2.25f) {
        moveTo(14.8f, 6.2f)
        lineTo(9.0f, 12.0f)
        lineTo(14.8f, 17.8f)
    }
}

internal fun buildAlertCircleIcon(): ImageVector = kanaIcon("AlertCircle") {
    duotoneFill {
        moveTo(20.0f, 12.0f)
        arcTo(8.0f, 8.0f, 0f, true, true, 4.0f, 12.0f)
        arcTo(8.0f, 8.0f, 0f, true, true, 20.0f, 12.0f)
        close()
    }
    inkStroke(width = 2.1f) {
        moveTo(20.0f, 12.0f)
        arcTo(8.0f, 8.0f, 0f, true, true, 4.0f, 12.0f)
        arcTo(8.0f, 8.0f, 0f, true, true, 20.0f, 12.0f)
        moveTo(12.0f, 8.0f)
        lineTo(12.0f, 12.6f)
    }
    inkDot(12.0f, 15.9f, 1.25f)
}
