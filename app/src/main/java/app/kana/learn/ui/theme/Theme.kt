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
)

val SunlitWashiPalette = KanaPalette(
    isDark = false,
    canvas = Color(0xFFFAF6F0),
    canvasAlt = Color(0xFFF3ECE2),
    studyPlate = Color(0xFFFFFFFF),
    studyPlateElevated = Color(0xFFFFFDFA),
    studyPlateBorder = Color(0xFFE7DDD0),
    inkPrimary = Color(0xFF171A21),
    inkSecondary = Color(0xFF474E5E),
    inkMuted = Color(0xFF747B8C),
    vermilion = Color(0xFFD94334),
    vermilionSoft = Color(0xFFFCEAE7),
    matcha = Color(0xFF2D8A5E),
    matchaSoft = Color(0xFFE6F5ED),
    indigo = Color(0xFF24477A),
    indigoSoft = Color(0xFFE8EEF8),
    amber = Color(0xFFC97B1C),
    amberSoft = Color(0xFFFDF3E2),
    plum = Color(0xFF6B4C8C),
    glassTint = Color(0xB8FFFFFF),
    glassBorder = Color(0x52171A21),
    glassHighlight = Color(0xE6FFFFFF),
    wakeUnlit = Color(0xFFDDD4C8),
    divider = Color(0xFFE8DFD3),
)

val KyotoLanternPalette = KanaPalette(
    isDark = true,
    canvas = Color(0xFF10131C),
    canvasAlt = Color(0xFF151A27),
    studyPlate = Color(0xFF1A2030),
    studyPlateElevated = Color(0xFF21283B),
    studyPlateBorder = Color(0xFF2E3852),
    inkPrimary = Color(0xFFF5F2EB),
    inkSecondary = Color(0xFFC4C8D4),
    inkMuted = Color(0xFF8C94AA),
    vermilion = Color(0xFFF06050),
    vermilionSoft = Color(0xFF361C1E),
    matcha = Color(0xFF4CC38A),
    matchaSoft = Color(0xFF153127),
    indigo = Color(0xFF6D9DF2),
    indigoSoft = Color(0xFF1B2742),
    amber = Color(0xFFF2AE4B),
    amberSoft = Color(0xFF332614),
    plum = Color(0xFFB392DF),
    glassTint = Color(0xA6192032),
    glassBorder = Color(0x47FFFFFF),
    glassHighlight = Color(0x88DCE9FF),
    wakeUnlit = Color(0xFF2C344A),
    divider = Color(0xFF252D42),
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

private val KanaTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = ZenMaruFamily,
        fontWeight = FontWeight.Black,
        fontSize = 32.sp,
        lineHeight = 38.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = ZenMaruFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = ZenMaruFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = ZenMaruFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = ZenKakuFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = ZenKakuFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = ZenMaruFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = ZenMaruFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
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
            tertiary = palette.indigo,
            background = palette.canvas,
            surface = palette.studyPlate,
            onPrimary = Color.White,
            onBackground = palette.inkPrimary,
            onSurface = palette.inkPrimary,
            outline = palette.studyPlateBorder,
        )
    } else {
        lightColorScheme(
            primary = palette.vermilion,
            secondary = palette.matcha,
            tertiary = palette.indigo,
            background = palette.canvas,
            surface = palette.studyPlate,
            onPrimary = Color.White,
            onBackground = palette.inkPrimary,
            onSurface = palette.inkPrimary,
            outline = palette.studyPlateBorder,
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
