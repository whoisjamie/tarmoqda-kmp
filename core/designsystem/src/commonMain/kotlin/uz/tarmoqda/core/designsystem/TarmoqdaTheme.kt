package uz.tarmoqda.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Tarmoqda palette, aligned with the tarmoqda.uz web product.
 *
 * [Blue600] is the single action colour — buttons, links, selected state, the wordmark — and is
 * sampled from the website's primary CTA so the app and site read as one product. Content sits on
 * a faintly blue-tinted canvas rather than pure white, which keeps white cards legible as
 * foreground. Semantic colours are reserved: amber for "needs your attention", green for
 * confirmed/verified/remote, violet for interviews, red only for destructive actions.
 *
 * Legacy names (Ink, MineralBlue, Ivory, Paper, WarmSurface…) are retained as aliases so feature
 * screens compile unchanged during the redesign; new code should prefer the semantic Material
 * tokens exposed through [MaterialTheme.colorScheme] or the explicit scale below.
 */
object TarmoqdaColors {
    // Blue scale — the product's action colour.
    val Blue700 = Color(0xFF1D4ED8)
    val Blue600 = Color(0xFF2563EB)
    val Blue500 = Color(0xFF3B82F6)
    val Blue100 = Color(0xFFDBEAFE)
    val Blue50 = Color(0xFFEFF6FF)

    // Neutral scale — cool-biased toward the blue so greys never read as muddy.
    val Ink900 = Color(0xFF0B1B36)
    val Ink700 = Color(0xFF1E293B)
    val Ink500 = Color(0xFF64748B)
    val Ink400 = Color(0xFF94A3B8)
    val Line = Color(0xFFE5EAF2)
    val Canvas = Color(0xFFF6F9FF)
    val SurfaceWhite = Color(0xFFFFFFFF)
    val CoolSurface = Color(0xFFEEF3FB)
    val CoolSurfaceStrong = Color(0xFFE3EBF7)

    // Dark ground.
    val Night = Color(0xFF0A1222)
    val NightSurface = Color(0xFF111C31)
    val NightSurfaceHigh = Color(0xFF1A2842)
    val NightDivider = Color(0xFF22314B)
    val NightTextSecondary = Color(0xFF8FA3C4)
    val NightTextPrimary = Color(0xFFEAF1FF)

    // Semantic.
    val Success = Color(0xFF047857)
    val SuccessContainer = Color(0xFFD1FAE5)
    val Warning = Color(0xFFB45309)
    val WarningContainer = Color(0xFFFEF3C7)
    val Error = Color(0xFFDC2626)
    val ErrorContainer = Color(0xFFFEE2E2)
    val Violet = Color(0xFF6D28D9)
    val VioletContainer = Color(0xFFEDE9FE)
    val InfoContainer = Blue50

    /** Crest gradients for company/person avatars, picked deterministically by ID. */
    val CrestGradients: List<Pair<Color, Color>> = listOf(
        Color(0xFF3B82F6) to Color(0xFF1D4ED8),
        Color(0xFFA78BFA) to Color(0xFF7C3AED),
        Color(0xFF34D399) to Color(0xFF059669),
        Color(0xFFFBBF24) to Color(0xFFD97706),
        Color(0xFFFB7185) to Color(0xFFE11D48),
        Color(0xFF94A3B8) to Color(0xFF475569),
    )

    // Compatibility aliases retained while feature screens migrate.
    val Ink = Ink900
    val InkSoft = Ink700
    val MineralBlue = Blue600
    val MineralBlueStrong = Blue700
    val MineralBlueSoft = Blue100
    val Ivory = Canvas
    val Paper = SurfaceWhite
    val WarmSurface = CoolSurface
    val WarmSurfaceStrong = CoolSurfaceStrong
    val Divider = Line
    val TextSecondary = Ink500
    val PrimaryBlue = Blue600
    val SecondaryBlue = Blue500
    val LightBackground = Canvas
    val LightSurface = SurfaceWhite
    val LightTextPrimary = Ink900
    val LightBorder = Line
    val DarkBackground = Night
    val DarkSurface = NightSurface
    val DarkTextPrimary = NightTextPrimary
    val DarkBorder = NightDivider
}

object TarmoqdaSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val xxl = 48.dp
}

object TarmoqdaSizes {
    val minimumTouchTarget = 48.dp
    val controlHeight = 54.dp
    val contentMaxWidth = 680.dp
    /** Company/person crest in list rows. */
    val crest = 44.dp
    /** Crest used in detail headers. */
    val crestLarge = 60.dp
}

private val LightColors = lightColorScheme(
    primary = TarmoqdaColors.Blue600,
    onPrimary = Color.White,
    primaryContainer = TarmoqdaColors.Blue100,
    onPrimaryContainer = TarmoqdaColors.Blue700,
    secondary = TarmoqdaColors.Blue700,
    onSecondary = Color.White,
    secondaryContainer = TarmoqdaColors.Blue50,
    onSecondaryContainer = TarmoqdaColors.Blue700,
    tertiary = TarmoqdaColors.Violet,
    onTertiary = Color.White,
    tertiaryContainer = TarmoqdaColors.VioletContainer,
    onTertiaryContainer = TarmoqdaColors.Violet,
    background = TarmoqdaColors.Canvas,
    onBackground = TarmoqdaColors.Ink900,
    surface = TarmoqdaColors.SurfaceWhite,
    onSurface = TarmoqdaColors.Ink900,
    surfaceVariant = TarmoqdaColors.CoolSurface,
    onSurfaceVariant = TarmoqdaColors.Ink500,
    surfaceContainerLowest = TarmoqdaColors.SurfaceWhite,
    surfaceContainerLow = Color(0xFFFAFCFF),
    surfaceContainer = TarmoqdaColors.CoolSurface,
    surfaceContainerHigh = TarmoqdaColors.CoolSurfaceStrong,
    outline = TarmoqdaColors.Ink400,
    outlineVariant = TarmoqdaColors.Line,
    error = TarmoqdaColors.Error,
    onError = Color.White,
    errorContainer = TarmoqdaColors.ErrorContainer,
    onErrorContainer = Color(0xFF991B1B),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7FAEF5),
    onPrimary = Color(0xFF06214D),
    primaryContainer = Color(0xFF1B3A66),
    onPrimaryContainer = Color(0xFFD7E6FF),
    secondary = Color(0xFF9DC2FA),
    onSecondary = Color(0xFF06214D),
    secondaryContainer = Color(0xFF1A2C4A),
    onSecondaryContainer = Color(0xFFD7E6FF),
    tertiary = Color(0xFFC4B5FD),
    onTertiary = Color(0xFF2E1065),
    tertiaryContainer = Color(0xFF3B2A6B),
    onTertiaryContainer = Color(0xFFEDE9FE),
    background = TarmoqdaColors.Night,
    onBackground = TarmoqdaColors.NightTextPrimary,
    surface = TarmoqdaColors.NightSurface,
    onSurface = TarmoqdaColors.NightTextPrimary,
    surfaceVariant = TarmoqdaColors.NightSurfaceHigh,
    onSurfaceVariant = TarmoqdaColors.NightTextSecondary,
    surfaceContainerLowest = Color(0xFF060D1A),
    surfaceContainerLow = Color(0xFF0D1728),
    surfaceContainer = TarmoqdaColors.NightSurface,
    surfaceContainerHigh = TarmoqdaColors.NightSurfaceHigh,
    outline = Color(0xFF64748B),
    outlineVariant = TarmoqdaColors.NightDivider,
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF5F1414),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
)

/**
 * Tighter tracking and heavier display weights than Material's defaults, matching the geometric
 * headline treatment on the website. Body sizes are unchanged from the previous scale so existing
 * screens keep their vertical rhythm.
 */
private val TarmoqdaTypography = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 36.sp, lineHeight = 41.sp, letterSpacing = (-1.1).sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = 35.sp, letterSpacing = (-0.9).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 29.sp, letterSpacing = (-0.7).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 26.sp, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 25.sp, letterSpacing = (-0.4).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = (-0.2).sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = (-0.1).sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = (-0.1).sp),
    labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 17.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp),
)

private val TarmoqdaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(15.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun TarmoqdaTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = TarmoqdaTypography,
        shapes = TarmoqdaShapes,
        content = content,
    )
}
