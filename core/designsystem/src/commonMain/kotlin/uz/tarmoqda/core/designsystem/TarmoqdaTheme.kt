package uz.tarmoqda.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val BrandBlue = Color(0xFF1565D8)
private val LightColors = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    secondary = Color(0xFF3D5F90),
    surface = Color(0xFFF9FAFC),
    onSurface = Color(0xFF172033),
    error = Color(0xFFBA1A1A),
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFFA9C7FF),
    onPrimary = Color(0xFF003063),
    secondary = Color(0xFFAFC6EA),
    surface = Color(0xFF11141B),
    onSurface = Color(0xFFE2E7F1),
    error = Color(0xFFFFB4AB),
)

@Composable
fun TarmoqdaTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) DarkColors else LightColors, content = content)
}
