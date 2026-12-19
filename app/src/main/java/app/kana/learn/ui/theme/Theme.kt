package app.kana.learn.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.kana.learn.R

@Immutable
data class KanaPalette(
    val isDark: Boolean,
    val canvas: Color,
    val canvasAlt: Color,
    val studyPlate: Color,
    val studyPlateElevated: Color,
    val studyPlateBorder: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val vermilion: Color,
    val vermilionSoft: Color,
    val matcha: Color,
    val matchaSoft: Color,
    val indigo: Color,
    val indigoSoft: Color,
    val amber: Color,
    val amberSoft: Color,
    val plum: Color,
    val glassTint: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val wakeUnlit: Color,
    val divider: Color,
    val elevatedL3: Color = if (isDark) Color(0xFF3A3A3C) else Color(0xFFE3DDD2),
    val ankiNewBlue: Color = if (isDark) Color(0xFF3E9BFF) else Color(0xFF0066D6),
    val ankiNewBlueSoft: Color = if (isDark) Color(0xFF132842) else Color(0xFFE6F0FC),
    val ankiLearnRed: Color = if (isDark) Color(0xFFFF6259) else Color(0xFFD93829),
    val ankiLearnRedSoft: Color = if (isDark) Color(0xFF381818) else Color(0xFFFCEAE7),
    val ankiReviewGreen: Color = if (isDark) Color(0xFF34C759) else Color(0xFF1E874B),
    val ankiReviewGreenSoft: Color = if (isDark) Color(0xFF13311F) else Color(0xFFE4F5EB),
)

/**
 * Light Mode: Warm sunlit grouped alabaster canvas (#F4F1EA) with pure elevated cards (#FFFFFF),
 * nested tactile chips (#EDE8DF), and WCAG AA+ (>= 4.6:1) inks.
 */
val SunlitWashiPalette = KanaPalette(
    isDark = false,
    canvas = Color(0xFFF4F1EA),
    canvasAlt = Color(0xFFEDE8DF),
    studyPlate = Color(0xFFFFFFFF),
    studyPlateElevated = Color(0xFFFFFFFF),
    studyPlateBorder = Color(0xFFE4DDD1),
    inkPrimary = Color(0xFF14161C),
    inkSecondary = Color(0xFF4A5060),
    inkMuted = Color(0xFF666D80),
    vermilion = Color(0xFFD94334),
    vermilionSoft = Color(0xFFFCEAE7),
    matcha = Color(0xFF1E874B),
    matchaSoft = Color(0xFFE4F5EB),
    indigo = Color(0xFF24477A),
    indigoSoft = Color(0xFFE6F0FC),
    amber = Color(0xFFB86A0F),
    amberSoft = Color(0xFFFDF3E2),
    plum = Color(0xFF6B4C8C),
    glassTint = Color(0xCCFFFFFF),
    glassBorder = Color(0x2814161C),
    glassHighlight = Color(0xF0FFFFFF),
    wakeUnlit = Color(0xFFDDD6CA),
    divider = Color(0xFFDDD6CA),
    elevatedL3 = Color(0xFFE3DDD2),
    ankiNewBlue = Color(0xFF0066D6),
    ankiNewBlueSoft = Color(0xFFE6F0FC),
    ankiLearnRed = Color(0xFFD93829),
    ankiLearnRedSoft = Color(0xFFFCEAE7),
    ankiReviewGreen = Color(0xFF1E874B),
    ankiReviewGreenSoft = Color(0xFFE4F5EB),
)

/**
 * Dark Mode: True iOS OLED Base -> Elevated tonal surface hierarchy:
 * #000000 (Base canvas) -> #1C1C1E (Elevated L1 cards/sections) ->
 * #2C2C2E (Elevated L2 sheets/chips) -> #3A3A3C (Elevated L3 active controls).
 */
val KyotoLanternPalette = KanaPalette(
    isDark = true,
    canvas = Color(0xFF000000),
    canvasAlt = Color(0xFF2C2C2E),
    studyPlate = Color(0xFF1C1C1E),
    studyPlateElevated = Color(0xFF2C2C2E),
    studyPlateBorder = Color(0xFF2C2C2E),
    inkPrimary = Color(0xFFF5F3EE),
    inkSecondary = Color(0xFFC7C7CC),
    inkMuted = Color(0xFF98989F),
    vermilion = Color(0xFFFF5A4A),
    vermilionSoft = Color(0xFF381818),
    matcha = Color(0xFF34C759),
    matchaSoft = Color(0xFF13311F),
    indigo = Color(0xFF5E9EFF),
    indigoSoft = Color(0xFF132842),
    amber = Color(0xFFFFB340),
    amberSoft = Color(0xFF332614),
    plum = Color(0xFFBF94FF),
    glassTint = Color(0xCC1C1C1E),
    glassBorder = Color(0x3DFFFFFF),
    glassHighlight = Color(0x78FFFFFF),
    wakeUnlit = Color(0xFF38383A),
    divider = Color(0xFF38383A),
    elevatedL3 = Color(0xFF3A3A3C),
    ankiNewBlue = Color(0xFF3E9BFF),
    ankiNewBlueSoft = Color(0xFF132842),
    ankiLearnRed = Color(0xFFFF6259),
    ankiLearnRedSoft = Color(0xFF381818),
    ankiReviewGreen = Color(0xFF34C759),
    ankiReviewGreenSoft = Color(0xFF13311F),
)

val LocalKanaPalette = staticCompositionLocalOf { SunlitWashiPalette }
val LocalHandwritingFont = staticCompositionLocalOf { false }
val LocalReduceMotion = staticCompositionLocalOf { false }

val ZenMaruFamily = FontFamily(
    Font(R.font.zen_maru_gothic_regular, FontWeight.Normal),
    Font(R.font.zen_maru_gothic_medium, FontWeight.Medium),
    Font(R.font.zen_maru_gothic_bold, FontWeight.Bold),
    Font(R.font.zen_maru_gothic_black, FontWeight.Black),
)

val ZenKakuFamily = FontFamily(
    Font(R.font.zen_kaku_gothic_new_regular, FontWeight.Normal),
    Font(R.font.zen_kaku_gothic_new_medium, FontWeight.Medium),
    Font(R.font.zen_kaku_gothic_new_bold, FontWeight.Bold),
)

val KleeOneFamily = FontFamily(
    Font(R.font.klee_one_regular, FontWeight.Normal),
    Font(R.font.klee_one_semibold, FontWeight.SemiBold),
)

fun studyGlyphFontFamily(handwriting: Boolean): FontFamily =
    if (handwriting) KleeOneFamily else ZenKakuFamily

/**
 * Applies tabular/monospaced numerals ("tnum") so counters, timers, intervals, and metrics
 * stay optically aligned without horizontal jitter when values update.
 */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

/**
 * Apple HIG Default (Large) phone-first semantic Dynamic Type scale mapped onto Kana Studio's
 * authentic Japanese font families. Enforces a strict >= 11.sp floor across all UI copy.
 */
object KanaType {
    val largeTitle: TextStyle = TextStyle(
        fontFamily = ZenMaruFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 41.sp,
        letterSpacing = (-0.4).sp,
    )

    val title1: TextStyle = TextStyle(
        fontFamily = ZenMaruFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.2).sp,
    )

    val title2: TextStyle = TextStyle(
        fontFamily = ZenMaruFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    )

    val title3: TextStyle = TextStyle(
        fontFamily = ZenMaruFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
    )

    val headline: TextStyle = TextStyle(
        fontFamily = ZenMaruFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
    )

    val body: TextStyle = TextStyle(
        fontFamily = ZenKakuFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 23.sp,
    )

    val callout: TextStyle = TextStyle(
        fontFamily = ZenKakuFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 21.sp,
    )

    val subhead: TextStyle = TextStyle(
        fontFamily = ZenKakuFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    )

    val footnote: TextStyle = TextStyle(
        fontFamily = ZenMaruFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    )

    val caption1: TextStyle = TextStyle(
        fontFamily = ZenMaruFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    )

    val caption2: TextStyle = TextStyle(
        fontFamily = ZenMaruFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    )

    fun tabular(style: TextStyle): TextStyle = style.tabular()
}

private val KanaTypography = Typography(
    displayLarge = KanaType.largeTitle,
    displayMedium = KanaType.title1,
    displaySmall = KanaType.title2,
    headlineLarge = KanaType.title1,
    headlineMedium = KanaType.title2,
    headlineSmall = KanaType.title3,
    titleLarge = KanaType.title3,
    titleMedium = KanaType.headline,
    titleSmall = KanaType.callout.copy(fontFamily = ZenMaruFamily, fontWeight = FontWeight.SemiBold),
    bodyLarge = KanaType.body,
    bodyMedium = KanaType.subhead,
    bodySmall = KanaType.footnote.copy(fontFamily = ZenKakuFamily, fontWeight = FontWeight.Normal),
    labelLarge = KanaType.footnote,
    labelMedium = KanaType.caption1,
    labelSmall = KanaType.caption2,
)

@Composable
fun KanaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    handwritingFont: Boolean = false,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) KyotoLanternPalette else SunlitWashiPalette
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.vermilion,
            secondary = palette.matcha,
            tertiary = palette.ankiNewBlue,
            background = palette.canvas,
            surface = palette.studyPlate,
            surfaceVariant = palette.studyPlateElevated,
            surfaceContainer = palette.studyPlate,
            surfaceContainerHigh = palette.studyPlateElevated,
            surfaceContainerHighest = palette.elevatedL3,
            onPrimary = Color.White,
            onBackground = palette.inkPrimary,
            onSurface = palette.inkPrimary,
            onSurfaceVariant = palette.inkSecondary,
            outline = palette.studyPlateBorder,
            outlineVariant = palette.divider,
        )
    } else {
        lightColorScheme(
            primary = palette.vermilion,
            secondary = palette.matcha,
            tertiary = palette.ankiNewBlue,
            background = palette.canvas,
            surface = palette.studyPlate,
            surfaceVariant = palette.canvasAlt,
            surfaceContainer = palette.studyPlate,
            surfaceContainerHigh = palette.canvasAlt,
            surfaceContainerHighest = palette.elevatedL3,
            onPrimary = Color.White,
            onBackground = palette.inkPrimary,
            onSurface = palette.inkPrimary,
            onSurfaceVariant = palette.inkSecondary,
            outline = palette.studyPlateBorder,
            outlineVariant = palette.divider,
        )
    }

    CompositionLocalProvider(
        LocalKanaPalette provides palette,
        LocalHandwritingFont provides handwritingFont,
        LocalReduceMotion provides reduceMotion,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KanaTypography,
            content = content,
        )
    }
}

object KanaThemeTokens {
    val palette: KanaPalette
        @Composable get() = LocalKanaPalette.current
}
