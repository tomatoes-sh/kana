package app.kana.learn.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector
import app.kana.learn.ui.theme.KanaAlphas

/**
 * Custom rounded-ink and soft-duotone ImageVector icon set crafted for Kana Studio.
 * Zero stock wireframe defaults; every icon uses 2.05dp rounded caps/joins paired with
 * soft 16% duotone washes that tint cleanly in both Sunlit Washi and Kyoto Lantern palettes.
 */
object KanaIcons {
    val Home: ImageVector by lazy { buildHomeIcon() }
    val HomeFilled: ImageVector by lazy { buildHomeFilledIcon() }
    val Path: ImageVector by lazy { buildPathIcon() }
    val PathFilled: ImageVector by lazy { buildPathFilledIcon() }
    val Review: ImageVector by lazy { buildReviewIcon() }
    val ReviewFilled: ImageVector by lazy { buildReviewFilledIcon() }
    val Library: ImageVector by lazy { buildLibraryIcon() }
    val LibraryFilled: ImageVector by lazy { buildLibraryFilledIcon() }
    val Search: ImageVector by lazy { buildSearchIcon() }
    val SearchFilled: ImageVector by lazy { buildSearchFilledIcon() }
    val Settings: ImageVector by lazy { buildSettingsIcon() }
    val Speaker: ImageVector by lazy { buildSpeakerIcon() }
    val Slow075: ImageVector by lazy { buildSlow075Icon() }
    val Flame: ImageVector by lazy { buildFlameIcon() }
    val ChevronLeft: ImageVector by lazy { buildChevronLeftIcon() }
    val AlertCircle: ImageVector by lazy { buildAlertCircleIcon() }

    val Capsule: ImageVector by lazy {
        kanaIcon("Capsule") {
            // Enamel trophy ribbon medallion (unmistakable rewards shelf icon, zero Pokeball ambiguity)
            duotoneFill {
                moveTo(17.5f, 9.5f)
                arcTo(5.5f, 5.5f, 0f, true, true, 6.5f, 9.5f)
                arcTo(5.5f, 5.5f, 0f, true, true, 17.5f, 9.5f)
                close()
            }
            inkStroke {
                moveTo(17.5f, 9.5f)
                arcTo(5.5f, 5.5f, 0f, true, true, 6.5f, 9.5f)
                arcTo(5.5f, 5.5f, 0f, true, true, 17.5f, 9.5f)
                moveTo(8.8f, 14.2f)
                lineTo(7.6f, 20.4f)
                lineTo(12.0f, 18.2f)
                lineTo(16.4f, 20.4f)
                lineTo(15.2f, 14.2f)
                moveTo(12.0f, 6.8f)
                lineTo(12.8f, 8.7f)
                lineTo(14.7f, 9.5f)
                lineTo(12.8f, 10.3f)
                lineTo(12.0f, 12.2f)
                lineTo(11.2f, 10.3f)
                lineTo(9.3f, 9.5f)
                lineTo(11.2f, 8.7f)
                close()
            }
        }
    }

    val ChartBars: ImageVector by lazy {
        kanaIcon("ChartBars") {
            duotoneFill {
                moveTo(10.0f, 9.5f)
                lineTo(14.0f, 9.5f)
                lineTo(14.0f, 19.2f)
                lineTo(10.0f, 19.2f)
                close()
            }
            inkStroke {
                moveTo(4.5f, 19.2f)
                lineTo(19.5f, 19.2f)
                moveTo(6.2f, 19.2f)
                lineTo(6.2f, 13.6f)
                moveTo(12.0f, 19.2f)
                lineTo(12.0f, 8.4f)
                moveTo(17.8f, 19.2f)
                lineTo(17.8f, 5.6f)
            }
        }
    }

    val Torii: ImageVector by lazy {
        kanaIcon("Torii") {
            duotoneFill {
                moveTo(4.2f, 5.8f)
                quadTo(12f, 7.3f, 19.8f, 5.8f)
                lineTo(19.2f, 8.6f)
                quadTo(12f, 9.6f, 4.8f, 8.6f)
                close()
            }
            inkStroke {
                moveTo(3.4f, 5.8f)
                quadTo(12f, 7.5f, 20.6f, 5.8f)
                moveTo(5.0f, 9.6f)
                lineTo(19.0f, 9.6f)
                moveTo(7.6f, 7.4f)
                lineTo(6.8f, 19.8f)
                moveTo(16.4f, 7.4f)
                lineTo(17.2f, 19.8f)
                moveTo(12.0f, 6.8f)
                lineTo(12.0f, 9.6f)
            }
        }
    }

    val Spark: ImageVector by lazy {
        kanaIcon("Spark") {
            duotoneFill {
                moveTo(12f, 3.5f)
                quadTo(12.9f, 11.1f, 20.5f, 12f)
                quadTo(12.9f, 12.9f, 12f, 20.5f)
                quadTo(11.1f, 12.9f, 3.5f, 12f)
                quadTo(11.1f, 11.1f, 12f, 3.5f)
                close()
            }
            inkStroke {
                moveTo(12f, 3.5f)
                quadTo(12.9f, 11.1f, 20.5f, 12f)
                quadTo(12.9f, 12.9f, 12f, 20.5f)
                quadTo(11.1f, 12.9f, 3.5f, 12f)
                quadTo(11.1f, 11.1f, 12f, 3.5f)
                close()
            }
        }
    }

    /** iOS-native optical back chevron (<); zero Android arrow shafts. */
    val Back: ImageVector by lazy { buildChevronLeftIcon() }

    val Undo: ImageVector by lazy {
        kanaIcon("Undo") {
            duotoneFill(alpha = KanaAlphas.duotoneIconSoft) {
                moveTo(8.6f, 8.6f)
                lineTo(13.8f, 8.6f)
                arcTo(5.2f, 5.2f, 0f, true, true, 13.8f, 19.0f)
                lineTo(9.2f, 19.0f)
                close()
            }
            inkStroke {
                moveTo(9.0f, 5.2f)
                lineTo(4.8f, 8.8f)
                lineTo(9.0f, 12.4f)
                moveTo(5.5f, 8.8f)
                lineTo(13.8f, 8.8f)
                arcTo(5.1f, 5.1f, 0f, true, true, 13.8f, 19.0f)
                lineTo(8.8f, 19.0f)
            }
        }
    }

    val Flag: ImageVector by lazy {
        kanaIcon("Flag") {
            duotoneFill {
                moveTo(6.5f, 4.8f)
                quadTo(10.5f, 3.6f, 13.2f, 5.4f)
                quadTo(16.0f, 7.0f, 19.0f, 5.5f)
                lineTo(19.0f, 13.2f)
                quadTo(16.0f, 14.7f, 13.2f, 13.1f)
                quadTo(10.5f, 11.4f, 6.5f, 12.6f)
                close()
            }
            inkStroke {
                moveTo(6.5f, 20.0f)
                lineTo(6.5f, 4.8f)
                quadTo(10.5f, 3.6f, 13.2f, 5.4f)
                quadTo(16.0f, 7.0f, 19.0f, 5.5f)
                lineTo(19.0f, 13.2f)
                quadTo(16.0f, 14.7f, 13.2f, 13.1f)
                quadTo(10.5f, 11.4f, 6.5f, 12.6f)
            }
        }
    }

    val Share: ImageVector by lazy {
        kanaIcon("Share") {
            duotoneFill {
                moveTo(12f, 4.5f)
                lineTo(16.2f, 8.7f)
                lineTo(7.8f, 8.7f)
                close()
            }
            inkStroke {
                moveTo(12f, 14.5f)
                lineTo(12f, 4.6f)
                moveTo(8.2f, 8.4f)
                lineTo(12f, 4.6f)
                lineTo(15.8f, 8.4f)
                moveTo(5.5f, 13.5f)
                lineTo(5.5f, 17.8f)
                quadTo(5.5f, 19.5f, 7.2f, 19.5f)
                lineTo(16.8f, 19.5f)
                quadTo(18.5f, 19.5f, 18.5f, 17.8f)
                lineTo(18.5f, 13.5f)
            }
        }
    }

    val Check: ImageVector by lazy {
        kanaIcon("Check") {
            inkStroke(width = 2.35f) {
                moveTo(5.0f, 12.6f)
                lineTo(9.8f, 17.4f)
                lineTo(19.2f, 7.2f)
            }
        }
    }

    val Close: ImageVector by lazy {
        kanaIcon("Close") {
            inkStroke(width = 2.25f) {
                moveTo(6.2f, 6.2f)
                lineTo(17.8f, 17.8f)
                moveTo(17.8f, 6.2f)
                lineTo(6.2f, 17.8f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        kanaIcon("ChevronDown") {
            inkStroke {
                moveTo(6.2f, 9.2f)
                lineTo(12.0f, 15.0f)
                lineTo(17.8f, 9.2f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        kanaIcon("ChevronRight") {
            inkStroke {
                moveTo(9.2f, 6.2f)
                lineTo(15.0f, 12.0f)
                lineTo(9.2f, 17.8f)
            }
        }
    }

    val More: ImageVector by lazy {
        kanaIcon("More") {
            inkDot(5.8f, 12.0f, 1.55f)
            inkDot(12.0f, 12.0f, 1.55f)
            inkDot(18.2f, 12.0f, 1.55f)
        }
    }

    val Lock: ImageVector by lazy {
        kanaIcon("Lock") {
            duotoneFill {
                moveTo(6.0f, 11.4f)
                quadTo(6.0f, 10.0f, 7.4f, 10.0f)
                lineTo(16.6f, 10.0f)
                quadTo(18.0f, 10.0f, 18.0f, 11.4f)
                lineTo(18.0f, 18.2f)
                quadTo(18.0f, 19.6f, 16.6f, 19.6f)
                lineTo(7.4f, 19.6f)
                quadTo(6.0f, 19.6f, 6.0f, 18.2f)
                close()
            }
            inkStroke {
                moveTo(8.5f, 10.0f)
                lineTo(8.5f, 7.6f)
                arcTo(3.5f, 3.5f, 0f, false, true, 15.5f, 7.6f)
                lineTo(15.5f, 10.0f)
                moveTo(6.0f, 11.4f)
                quadTo(6.0f, 10.0f, 7.4f, 10.0f)
                lineTo(16.6f, 10.0f)
                quadTo(18.0f, 10.0f, 18.0f, 11.4f)
                lineTo(18.0f, 18.2f)
                quadTo(18.0f, 19.6f, 16.6f, 19.6f)
                lineTo(7.4f, 19.6f)
                quadTo(6.0f, 19.6f, 6.0f, 18.2f)
                close()
            }
            inkDot(12.0f, 14.8f, 1.15f)
        }
    }

    val GoogleMark: ImageVector by lazy {
        kanaIcon("GoogleMark") {
            inkStroke(width = 2.4f) {
                moveTo(19.2f, 12.2f)
                lineTo(12.6f, 12.2f)
                moveTo(19.1f, 12.2f)
                arcTo(7.2f, 7.2f, 0f, true, true, 17.0f, 6.8f)
            }
        }
    }

    val CloudSync: ImageVector by lazy {
        kanaIcon("CloudSync") {
            duotoneFill {
                moveTo(7.4f, 17.8f)
                lineTo(16.8f, 17.8f)
                arcTo(3.6f, 3.6f, 0f, false, false, 17.2f, 10.6f)
                arcTo(5.2f, 5.2f, 0f, false, false, 7.3f, 9.5f)
                arcTo(4.0f, 4.0f, 0f, false, false, 7.4f, 17.8f)
                close()
            }
            inkStroke {
                moveTo(7.4f, 17.8f)
                lineTo(16.8f, 17.8f)
                arcTo(3.6f, 3.6f, 0f, false, false, 17.2f, 10.6f)
                arcTo(5.2f, 5.2f, 0f, false, false, 7.3f, 9.5f)
                arcTo(4.0f, 4.0f, 0f, false, false, 7.4f, 17.8f)
                close()
                moveTo(9.8f, 13.4f)
                lineTo(11.4f, 15.0f)
                lineTo(14.8f, 11.6f)
            }
        }
    }

    val AccountPerson: ImageVector by lazy {
        kanaIcon("AccountPerson") {
            duotoneFill {
                moveTo(15.2f, 8.2f)
                arcTo(3.2f, 3.2f, 0f, true, true, 8.8f, 8.2f)
                arcTo(3.2f, 3.2f, 0f, true, true, 15.2f, 8.2f)
                close()
            }
            inkStroke {
                moveTo(15.2f, 8.2f)
                arcTo(3.2f, 3.2f, 0f, true, true, 8.8f, 8.2f)
                arcTo(3.2f, 3.2f, 0f, true, true, 15.2f, 8.2f)
                moveTo(5.4f, 19.2f)
                quadTo(5.8f, 14.4f, 12.0f, 14.4f)
                quadTo(18.2f, 14.4f, 18.6f, 19.2f)
            }
        }
    }
}
