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
 * Quiet Executive palette.
 *
 * Ink carries hierarchy, mineral blue is reserved for action/focus, and warm neutral
 * surfaces carry content. Semantic colors are deliberately muted so status never competes
 * with the candidate's primary task.
 */
object TarmoqdaColors {
    val Ink = Color(0xFF12233F)
    val InkSoft = Color(0xFF33445F)
    val MineralBlue = Color(0xFF315E9B)
    val MineralBlueStrong = Color(0xFF234B82)
    val MineralBlueSoft = Color(0xFFDDE8F5)

    val Ivory = Color(0xFFF7F4ED)
    val Paper = Color(0xFFFFFDF8)
    val WarmSurface = Color(0xFFF0ECE3)
    val WarmSurfaceStrong = Color(0xFFE7E1D6)
    val Divider = Color(0xFFD8D3CA)
    val TextSecondary = Color(0xFF687184)

    val Night = Color(0xFF0C1524)
    val NightSurface = Color(0xFF142033)
    val NightSurfaceHigh = Color(0xFF1C2A3F)
    val NightDivider = Color(0xFF344156)
    val NightTextSecondary = Color(0xFFB2BBCB)

    val Success = Color(0xFF287A5A)
    val SuccessContainer = Color(0xFFDCEFE6)
    val Warning = Color(0xFF8A6116)
    val WarningContainer = Color(0xFFF6E9C8)
    val Error = Color(0xFFAA3B3B)
    val ErrorContainer = Color(0xFFF7DEDC)
    val InfoContainer = Color(0xFFDDE8F5)

    // Compatibility aliases while feature screens migrate to semantic Material tokens.
    val PrimaryBlue = Ink
    val SecondaryBlue = MineralBlue
    val LightBackground = Ivory
    val LightSurface = Paper
    val LightTextPrimary = Ink
    val LightBorder = Divider
    val DarkBackground = Night
    val DarkSurface = NightSurface
    val DarkTextPrimary = Color(0xFFF5F1E8)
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
}

private val LightColors = lightColorScheme(
    primary = TarmoqdaColors.Ink,
    onPrimary = Color.White,
    primaryContainer = TarmoqdaColors.MineralBlueSoft,
    onPrimaryContainer = TarmoqdaColors.Ink,
    secondary = TarmoqdaColors.MineralBlue,
    onSecondary = Color.White,
    secondaryContainer = TarmoqdaColors.WarmSurface,
    onSecondaryContainer = TarmoqdaColors.InkSoft,
    tertiary = TarmoqdaColors.Success,
    onTertiary = Color.White,
    tertiaryContainer = TarmoqdaColors.SuccessContainer,
    onTertiaryContainer = Color(0xFF124A35),
    background = TarmoqdaColors.Ivory,
    onBackground = TarmoqdaColors.Ink,
    surface = TarmoqdaColors.Paper,
    onSurface = TarmoqdaColors.Ink,
    surfaceVariant = TarmoqdaColors.WarmSurface,
    onSurfaceVariant = TarmoqdaColors.InkSoft,
    surfaceContainerLowest = TarmoqdaColors.Paper,
    surfaceContainerLow = Color(0xFFFAF7F1),
    surfaceContainer = TarmoqdaColors.WarmSurface,
    surfaceContainerHigh = TarmoqdaColors.WarmSurfaceStrong,
    outline = Color(0xFFABA79F),
    outlineVariant = TarmoqdaColors.Divider,
    error = TarmoqdaColors.Error,
    onError = Color.White,
    errorContainer = TarmoqdaColors.ErrorContainer,
    onErrorContainer = Color(0xFF6F2020),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFC2D5ED),
    onPrimary = TarmoqdaColors.Night,
    primaryContainer = Color(0xFF233C5D),
    onPrimaryContainer = Color(0xFFE1ECF8),
    secondary = Color(0xFFAFC7E6),
    onSecondary = TarmoqdaColors.Night,
    secondaryContainer = Color(0xFF27364B),
    onSecondaryContainer = Color(0xFFDDE5F0),
    tertiary = Color(0xFF85CDAF),
    onTertiary = Color(0xFF0B3727),
    tertiaryContainer = Color(0xFF174D39),
    onTertiaryContainer = Color(0xFFC6F1DC),
    background = TarmoqdaColors.Night,
    onBackground = TarmoqdaColors.DarkTextPrimary,
    surface = TarmoqdaColors.NightSurface,
    onSurface = TarmoqdaColors.DarkTextPrimary,
    surfaceVariant = TarmoqdaColors.NightSurfaceHigh,
    onSurfaceVariant = TarmoqdaColors.NightTextSecondary,
    surfaceContainerLowest = Color(0xFF09111E),
    surfaceContainerLow = Color(0xFF101B2C),
    surfaceContainer = TarmoqdaColors.NightSurface,
    surfaceContainerHigh = TarmoqdaColors.NightSurfaceHigh,
    outline = Color(0xFF748096),
    outlineVariant = TarmoqdaColors.NightDivider,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF7E2C2C),
    onErrorContainer = Color(0xFFFFDAD6),
)

private val TarmoqdaTypography = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 42.sp, letterSpacing = (-0.5).sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 38.sp, letterSpacing = (-0.25).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 31.sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 23.sp, letterSpacing = 0.1.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp, letterSpacing = 0.1.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp, letterSpacing = 0.15.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 17.sp, letterSpacing = 0.25.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.35.sp),
)

private val TarmoqdaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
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
