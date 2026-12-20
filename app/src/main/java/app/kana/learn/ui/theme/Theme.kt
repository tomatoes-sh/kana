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
    val elevatedL3: Color = if (isDark) Color(0xFF3A3A3C) else Color(0xFFE4DFD6),
    val ankiNewBlue: Color = if (isDark) Color(0xFF5AC8FA) else Color(0xFF005BB8),
    val ankiNewBlueSoft: Color = if (isDark) Color(0xFF122742) else Color(0xFFE6F1FF),
    val ankiLearnRed: Color = if (isDark) Color(0xFFFF8A80) else Color(0xFFC40014),
    val ankiLearnRedSoft: Color = if (isDark) Color(0xFF321516) else Color(0xFFFCE9E7),
    val ankiReviewGreen: Color = if (isDark) Color(0xFF34D399) else Color(0xFF166E2E),
    val ankiReviewGreenSoft: Color = if (isDark) Color(0xFF132F1C) else Color(0xFFE5F4E9),
    // Gate 2 Brand Accent (Sunny Yuzu-Amber) & WCAG-verified Semantic Game Tokens
    val brandFill: Color = Color(0xFFFFB800),
    val brandLip: Color = Color(0xFFD99400),
    val brandOnFill: Color = Color(0xFF1A1200),
    val brandSoft: Color = if (isDark) Color(0xFF332400) else Color(0xFFFFF4D6),
    val brandInk: Color = if (isDark) Color(0xFFFFC42E) else Color(0xFF8F4F00),
    val gameGoodFill: Color = Color(0xFF58CC02),
    val gameGoodLip: Color = Color(0xFF439E00),
    val gameGoodOnFill: Color = Color(0xFF0B2200),
    val gameSkyFill: Color = Color(0xFF1CB0F6),
    val gameSkyLip: Color = Color(0xFF1185C2),
    val gameSkyOnFill: Color = Color(0xFF052133),
    val gameHardFill: Color = Color(0xFFFF9600),
    val gameHardLip: Color = Color(0xFFCC7000),
    val gameHardOnFill: Color = Color(0xFF241100),
    val gameAgainFill: Color = Color(0xFFD92626),
    val gameAgainLip: Color = Color(0xFFA31616),
    val gameAgainOnFill: Color = Color(0xFFFFFFFF),
    val gameBerryFill: Color = Color(0xFFCE82FF),
    val gameBerryLip: Color = Color(0xFF9E4ED9),
    val gameBerryOnFill: Color = Color(0xFF1F0733),
    val dangerSurfaceTint: Color = if (isDark) Color(0xFF321516) else Color(0xFFFCE9E7),
    val surfaceNeutralLip: Color = if (isDark) Color(0xFF3A3A3C) else Color(0xFFDCD7CE),
    val surfaceElevatedLip: Color = if (isDark) Color(0xFF48484A) else Color(0xFFD2CBC0),
    val reduceMotionDarkenTarget: Color = Color(0xFF000000),
    val reduceMotionLightenTarget: Color = Color(0xFFFFFFFF),
    val chestVaultFill: Color = Color(0xFF264373),
    val chestVaultLip: Color = Color(0xFF182C4F),
    val navPillActiveTint: Color = if (isDark) Color(0x21FFFFFF) else Color(0x11111114),
    val searchBackdrop: Color = if (isDark) Color(0xF7000000) else Color(0xFAFAF9F6),
) {
    val elevatedL1: Color get() = studyPlate
    val elevatedL2: Color get() = if (isDark) studyPlateElevated else canvasAlt
    val statusGreen: Color get() = matcha
    val statusAmber: Color get() = amber
    val statusBlue: Color get() = ankiNewBlue
    val statusRed: Color get() = vermilion
}

/** Warm Paper Light Mode (#FAF9F6 canvas -> #FFFFFF L1 -> #EFECE6 L2; Sunny Yuzu #FFB800 brand). */
val SunlitWashiPalette = KanaPalette(
    isDark = false,
    canvas = Color(0xFFFAF9F6),
    canvasAlt = Color(0xFFEFECE6),
    studyPlate = Color(0xFFFFFFFF),
    studyPlateElevated = Color(0xFFFFFFFF),
    studyPlateBorder = Color(0xFFE2DDD3),
    inkPrimary = Color(0xFF141417),
    inkSecondary = Color(0xFF52525B),
    inkMuted = Color(0xFF5E5E68),
    vermilion = Color(0xFFC40014),
    vermilionSoft = Color(0xFFFCE9E7),
    matcha = Color(0xFF166E2E),
    matchaSoft = Color(0xFFE5F4E9),
    indigo = Color(0xFF005BB8),
    indigoSoft = Color(0xFFE6F1FF),
    amber = Color(0xFF9A4700),
    amberSoft = Color(0xFFFFF1E0),
    plum = Color(0xFF4340B8),
    glassTint = Color(0xE0FFFFFF),
    glassBorder = Color(0x14000000),
    glassHighlight = Color(0x66FFFFFF),
    wakeUnlit = Color(0xFFE2DDD3),
    divider = Color(0xFFDCD7CE),
    elevatedL3 = Color(0xFFE4DFD6),
    ankiNewBlue = Color(0xFF005BB8),
    ankiNewBlueSoft = Color(0xFFE6F1FF),
    ankiLearnRed = Color(0xFFC40014),
    ankiLearnRedSoft = Color(0xFFFCE9E7),
    ankiReviewGreen = Color(0xFF166E2E),
    ankiReviewGreenSoft = Color(0xFFE5F4E9),
)

/** Pure Apple OLED Dark Mode (#000000 canvas -> #1C1C1E L1 -> #2C2C2E L2 -> #3A3A3C L3). */
val KyotoLanternPalette = KanaPalette(
    isDark = true,
    canvas = Color(0xFF000000),
    canvasAlt = Color(0xFF2C2C2E),
    studyPlate = Color(0xFF1C1C1E),
    studyPlateElevated = Color(0xFF2C2C2E),
    studyPlateBorder = Color(0xFF2C2C2E),
    inkPrimary = Color(0xFFFFFFFF),
    inkSecondary = Color(0xFFB8B8BF),
    inkMuted = Color(0xFFAEAEB5),
    vermilion = Color(0xFFFF8A80),
    vermilionSoft = Color(0xFF321516),
    matcha = Color(0xFF34D399),
    matchaSoft = Color(0xFF132F1C),
    indigo = Color(0xFF5AC8FA),
    indigoSoft = Color(0xFF122742),
    amber = Color(0xFFFFB340),
    amberSoft = Color(0xFF33230D),
    plum = Color(0xFFA5A3FF),
    glassTint = Color(0xDB1C1C1E),
    glassBorder = Color(0x1FFFFFFF),
    glassHighlight = Color(0x24FFFFFF),
    wakeUnlit = Color(0xFF38383A),
    divider = Color(0xFF38383A),
    elevatedL3 = Color(0xFF3A3A3C),
    ankiNewBlue = Color(0xFF5AC8FA),
    ankiNewBlueSoft = Color(0xFF122742),
    ankiLearnRed = Color(0xFFFF8A80),
    ankiLearnRedSoft = Color(0xFF321516),
    ankiReviewGreen = Color(0xFF34D399),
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

/** Tabular numerals ("tnum") keep counters, timers, and FSRS intervals optically aligned. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

/** Locked 4-Size UI Typography Scale (32 / 22 / 16 / 13sp; study plates use 52-104sp). */
object KanaType {
    val largeTitle: TextStyle = TextStyle(
        fontFamily = ZenMaruFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 39.sp,
        letterSpacing = (-0.4).sp,
    )

    val title1: TextStyle = largeTitle

    val title2: TextStyle = TextStyle(
        fontFamily = ZenMaruFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    )

    val title3: TextStyle = title2

    val headline: TextStyle = TextStyle(
        fontFamily = ZenMaruFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    )

    val body: TextStyle = TextStyle(
        fontFamily = ZenKakuFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    )

    val callout: TextStyle = body

    val subhead: TextStyle = body

    val footnote: TextStyle = TextStyle(
        fontFamily = ZenMaruFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    )

    val caption1: TextStyle = TextStyle(
        fontFamily = ZenMaruFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    )

    val caption2: TextStyle = caption1

    val allUiStyles: List<TextStyle> = listOf(
        largeTitle, title1, title2, title3, headline, body, callout, subhead, footnote, caption1, caption2,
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
            primary = palette.brandFill,
            secondary = palette.matcha,
            tertiary = palette.ankiNewBlue,
            background = palette.canvas,
            surface = palette.studyPlate,
            surfaceVariant = palette.studyPlateElevated,
            surfaceContainer = palette.studyPlate,
            surfaceContainerHigh = palette.studyPlateElevated,
            surfaceContainerHighest = palette.elevatedL3,
            onPrimary = palette.brandOnFill,
            onBackground = palette.inkPrimary,
            onSurface = palette.inkPrimary,
            onSurfaceVariant = palette.inkSecondary,
            outline = palette.studyPlateBorder,
            outlineVariant = palette.divider,
        )
    } else {
        lightColorScheme(
            primary = palette.brandFill,
            secondary = palette.matcha,
            tertiary = palette.ankiNewBlue,
            background = palette.canvas,
            surface = palette.studyPlate,
            surfaceVariant = palette.canvasAlt,
            surfaceContainer = palette.studyPlate,
            surfaceContainerHigh = palette.canvasAlt,
            surfaceContainerHighest = palette.elevatedL3,
            onPrimary = palette.brandOnFill,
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
