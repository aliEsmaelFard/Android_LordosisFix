package app.faracode.lordosisfix.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import app.faracode.lordosisfix.R

val CardColor = Color(0xFF232748)
val TextMain = Color(0xFFF6F7FB)
val TextSub = Color(0xFFBCC0DC)
val Mint = Color(0xFF3ECFA8)
val Sky = Color(0xFF5BB4E6)
val OnButton = Color(0xFF07211C)
val Warm = Color(0xFFF5C26B) // فقط دستاورد و استمرار

val AppBackground = Brush.verticalGradient(listOf(Color(0xFF1D1A45), Color(0xFF0E1024)))
val ButtonGradient = Brush.horizontalGradient(listOf(Mint, Sky))

private val Vazir = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_bold, FontWeight.Bold)
)

private fun TextStyle.vazir() = copy(fontFamily = Vazir)

private val AppTypography = Typography().run {
    Typography(
        displayLarge.vazir(), displayMedium.vazir(), displaySmall.vazir(),
        headlineLarge.vazir(), headlineMedium.vazir(), headlineSmall.vazir(),
        titleLarge.vazir(), titleMedium.vazir(), titleSmall.vazir(),
        bodyLarge.vazir(), bodyMedium.vazir(), bodySmall.vazir(),
        labelLarge.vazir(), labelMedium.vazir(), labelSmall.vazir()
    )
}

private val Colors = darkColorScheme(
    primary = Mint,
    onPrimary = OnButton,
    secondary = Sky,
    tertiary = Warm,
    background = Color(0xFF0E1024),
    onBackground = TextMain,
    surface = CardColor,
    onSurface = TextMain,
    surfaceVariant = CardColor,
    onSurfaceVariant = TextSub,
    surfaceContainer = CardColor,
    surfaceContainerHighest = CardColor
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = Colors, typography = AppTypography, content = content)
    }
}