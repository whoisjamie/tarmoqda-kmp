package uz.tarmoqda.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Centralized design system color palette tokens.
 * Modify these constants to customize the app theme colors (e.g. primary blue emphasis).
 */
object TarmoqdaColors {
    // Primary brand colors (Dark bluish emphasis)
    val PrimaryBlue = Color(0xFF0F2C59)       // Deep Navy Blue (Primary)
    val SecondaryBlue = Color(0xFF1E40AF)     // Medium Slate Blue (Secondary)
    
    // Background and Neutral surfaces
    val LightBackground = Color(0xFFF8FAFC)   // Calm off-white (Slate 50)
    val LightSurface = Color(0xFFFFFFFF)      // Pure White
    val LightTextPrimary = Color(0xFF0F172A)  // Slate 900
    val LightTextSecondary = Color(0xFF64748B)// Slate 500
    val LightBorder = Color(0xFFE2E8F0)       // Slate 200
    
    // Dark mode palette
    val DarkBackground = Color(0xFF0F172A)    // Slate 900 (Dark bluish background)
    val DarkSurface = Color(0xFF1E293B)       // Slate 800 (Dark surface)
    val DarkTextPrimary = Color(0xFFF8FAFC)   // Slate 50
    val DarkTextSecondary = Color(0xFF94A3B8) // Slate 400
    val DarkBorder = Color(0xFF334155)        // Slate 700
    
    // Status colors
    val Success = Color(0xFF10B981)           // Emerald 500
    val Warning = Color(0xFFF59E0B)           // Amber 500
    val Error = Color(0xFFEF4444)             // Red 500
}

private val LightColors = lightColorScheme(
    primary = TarmoqdaColors.PrimaryBlue,
    onPrimary = Color.White,
    secondary = TarmoqdaColors.SecondaryBlue,
    surface = TarmoqdaColors.LightSurface,
    onSurface = TarmoqdaColors.LightTextPrimary,
    background = TarmoqdaColors.LightBackground,
    onBackground = TarmoqdaColors.LightTextPrimary,
    outline = TarmoqdaColors.LightBorder,
    error = TarmoqdaColors.Error,
)

private val DarkColors = darkColorScheme(
    primary = TarmoqdaColors.SecondaryBlue,
    onPrimary = Color.White,
    secondary = TarmoqdaColors.PrimaryBlue,
    surface = TarmoqdaColors.DarkSurface,
    onSurface = TarmoqdaColors.DarkTextPrimary,
    background = TarmoqdaColors.DarkBackground,
    onBackground = TarmoqdaColors.DarkTextPrimary,
    outline = TarmoqdaColors.DarkBorder,
    error = TarmoqdaColors.Error,
)

private val TarmoqdaTypography = Typography(
    headlineLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = 0.sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    )
)

private val TarmoqdaShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp)
)

/**
 * Global Compose Theme provider wrapping [MaterialTheme] with custom colors, shapes, and typography.
 */
@Composable
fun TarmoqdaTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = TarmoqdaTypography,
        shapes = TarmoqdaShapes,
        content = content
    )
}


