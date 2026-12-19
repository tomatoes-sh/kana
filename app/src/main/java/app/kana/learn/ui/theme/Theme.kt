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
    val elevatedL3: Color = if (isDark) Color(0xFF3A3A3C) else Color(0xFFE7E2D8),
    val ankiNewBlue: Color = if (isDark) Color(0xFF0A84FF) else Color(0xFF007AFF),
    val ankiNewBlueSoft: Color = if (isDark) Color(0xFF122742) else Color(0xFFE6F1FF),
    val ankiLearnRed: Color = if (isDark) Color(0xFFFF453A) else Color(0xFFD72B1F),
    val ankiLearnRedSoft: Color = if (isDark) Color(0xFF3A1816) else Color(0xFFFCE9E7),
    val ankiReviewGreen: Color = if (isDark) Color(0xFF30D158) else Color(0xFF248A3D),
    val ankiReviewGreenSoft: Color = if (isDark) Color(0xFF132F1C) else Color(0xFFE5F4E9),
) {
    val elevatedL1: Color get() = studyPlate
    val elevatedL2: Color get() = if (isDark) studyPlateElevated else canvasAlt
    val statusGreen: Color get() = matcha
    val statusAmber: Color get() = amber
    val statusBlue: Color get() = ankiNewBlue
    val statusRed: Color get() = vermilion
}

/**
 * Warm Paper Light Mode (Apple iOS-26 tonal ladder):
 * #FAF9F6 Base canvas -> #FFFFFF Elevated L1 cards -> #F2EFE9 Elevated L2 nested pills.
 * Single restrained Vermilion accent (#D72B1F) + WCAG AA semantic status tokens.
 */
val SunlitWashiPalette = KanaPalette(
    isDark = false,
    canvas = Color(0xFFFAF9F6),
    canvasAlt = Color(0xFFF2EFE9),
    studyPlate = Color(0xFFFFFFFF),
    studyPlateElevated = Color(0xFFFFFFFF),
    studyPlateBorder = Color(0xFFE7E2D9),
    inkPrimary = Color(0xFF111114),
    inkSecondary = Color(0xFF52525B),
    inkMuted = Color(0xFF6B6B74),
    vermilion = Color(0xFFD72B1F),
    vermilionSoft = Color(0xFFFCE9E7),
    matcha = Color(0xFF248A3D),
    matchaSoft = Color(0xFFE5F4E9),
    indigo = Color(0xFF007AFF),
    indigoSoft = Color(0xFFE6F1FF),
    amber = Color(0xFFC93400),
    amberSoft = Color(0xFFFDEDE6),
    plum = Color(0xFF5856D6),
    glassTint = Color(0xE0FFFFFF),
    glassBorder = Color(0x14000000),
    glassHighlight = Color(0x66FFFFFF),
    wakeUnlit = Color(0xFFE5DFD5),
    divider = Color(0xFFDED8CE),
    elevatedL3 = Color(0xFFE7E2D8),
    ankiNewBlue = Color(0xFF007AFF),
    ankiNewBlueSoft = Color(0xFFE6F1FF),
    ankiLearnRed = Color(0xFFD72B1F),
    ankiLearnRedSoft = Color(0xFFFCE9E7),
    ankiReviewGreen = Color(0xFF248A3D),
    ankiReviewGreenSoft = Color(0xFFE5F4E9),
)

/**
 * Pure Apple OLED Dark Mode (iOS-26 Base -> Elevated luminance ladder):
 * #000000 Base canvas -> #1C1C1E Elevated L1 cards/sheets -> #2C2C2E Elevated L2 nested pills/controls
 * -> #3A3A3C Elevated L3 active surfaces. Single restrained Vermilion accent (#FF453A).
 */
val KyotoLanternPalette = KanaPalette(
    isDark = true,
    canvas = Color(0xFF000000),
    canvasAlt = Color(0xFF2C2C2E),
    studyPlate = Color(0xFF1C1C1E),
    studyPlateElevated = Color(0xFF2C2C2E),
    studyPlateBorder = Color(0xFF2C2C2E),
    inkPrimary = Color(0xFFFFFFFF),
    inkSecondary = Color(0xFFB8B8BF),
    inkMuted = Color(0xFF98989F),
    vermilion = Color(0xFFFF453A),
    vermilionSoft = Color(0xFF3A1816),
    matcha = Color(0xFF30D158),
    matchaSoft = Color(0xFF132F1C),
    indigo = Color(0xFF0A84FF),
    indigoSoft = Color(0xFF122742),
    amber = Color(0xFFFF9F0A),
    amberSoft = Color(0xFF33230D),
    plum = Color(0xFF5E5CE6),
    glassTint = Color(0xDB1C1C1E),
    glassBorder = Color(0x1FFFFFFF),
    glassHighlight = Color(0x24FFFFFF),
    wakeUnlit = Color(0xFF38383A),
    divider = Color(0xFF38383A),
    elevatedL3 = Color(0xFF3A3A3C),
    ankiNewBlue = Color(0xFF0A84FF),
    ankiNewBlueSoft = Color(0xFF122742),
    ankiLearnRed = Color(0xFFFF453A),
    ankiLearnRedSoft = Color(0xFF3A1816),
    ankiReviewGreen = Color(0xFF30D158),
    ankiReviewGreenSoft = Color(0xFF132F1C),
)

val LocalKanaPalette = staticCompositionLocalOf { SunlitWashiPalette }
val LocalKanaColors = LocalKanaPalette
val LocalHandwritingFont = staticCompositionLocalOf { false }
val LocalReduceMotion = staticCompositionLocalOf { false }
val LocalReduceTransparency = staticCompositionLocalOf { false }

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
 * Japanese font families. Enforces a strict >= 11.sp floor and exports tabular numeral presets.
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

    val tabularDisplay: TextStyle = largeTitle.tabular()
    val tabularTitle: TextStyle = title2.tabular()
    val tabularHeadline: TextStyle = headline.tabular()
    val tabularSubhead: TextStyle = subhead.tabular()
    val tabularFootnote: TextStyle = footnote.tabular()
    val tabularCaption: TextStyle = caption1.tabular()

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
    reduceTransparency: Boolean = reduceMotion,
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
        LocalReduceTransparency provides reduceTransparency,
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
