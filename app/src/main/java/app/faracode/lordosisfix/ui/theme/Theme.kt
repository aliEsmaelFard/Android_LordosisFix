package app.faracode.lordosisfix.ui.theme

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import app.faracode.lordosisfix.R

// ده رنگ؛ هر کدام نسخه‌ی تیره و روشن دارد
private data class Palette(
    val dark: Boolean,
    val bgTop: Color, val bgBottom: Color, val bgEdge: Color, val card: Color,
    val text: Color, val textSub: Color,
    val accent: Color, val buttonStart: Color, val buttonEnd: Color, val onButton: Color,
    val warm: Color, val overlay: Color, val heroStart: Color, val heroEnd: Color
)

private class ThemeStyle(
    val name: String,
    val darkStart: Color, val darkEnd: Color, val lightStart: Color, val lightEnd: Color,
    // رنگ دکمه در تم روشن برای رنگ‌های خیلی شاد (با متن تیره)
    val lightButton: Color? = null
)

private val STYLES = listOf(
    ThemeStyle("آبی برقی", Color(0xFF3D9BFF), Color(0xFF2FE0E8), Color(0xFF2563EB), Color(0xFF1D4ED8)),
    ThemeStyle("قرمز", Color(0xFFFF5D6C), Color(0xFFFF9457), Color(0xFFDC2626), Color(0xFFC81E4A)),
    ThemeStyle("بنفش", Color(0xFF9F7CFF), Color(0xFFE074F5), Color(0xFF7C3AED), Color(0xFF6D28D9)),
    ThemeStyle("ارغوانی", Color(0xFFE45CFF), Color(0xFFE45CFF), Color(0xFFB514D6), Color(0xFFB514D6)),
    ThemeStyle("فیروزه‌ای", Color(0xFF1FD5F0), Color(0xFF5B9DFF), Color(0xFF0E7490), Color(0xFF0B6A8F)),
    ThemeStyle("صورتی", Color(0xFFFE61A8), Color(0xFFFE61A8), Color(0xFFD63384), Color(0xFFD63384), Color(0xFFFE61A8)),
    ThemeStyle("زرشکی", Color(0xFFFF5578), Color(0xFFFF7FC8), Color(0xFFBE123C), Color(0xFF9F1239)),
    ThemeStyle("طلایی", Color(0xFFFFC53D), Color(0xFFFF8F45), Color(0xFFA16207), Color(0xFF9A4D0A)),
    ThemeStyle("سبز فسفری", Color(0xFF39F56B), Color(0xFF39F56B), Color(0xFF159A43), Color(0xFF159A43), Color(0xFF39F56B)),
    ThemeStyle("لیمویی", Color(0xFFE4F92E), Color(0xFFE4F92E), Color(0xFF6B7A00), Color(0xFF6B7A00), Color(0xFFD9F200))
)

// قانون طراحی: زمینه آرام است (فقط ته‌رنگ در بالا) و رنگ پررنگ مال دکمه و بخش‌های مهم
private fun paletteOf(index: Int, dark: Boolean): Palette {
    val style = STYLES[index]
    val accent = if (dark) style.darkStart else style.lightStart
    val vivid = if (dark) null else style.lightButton
    val button = vivid ?: accent
    val end = lerp(button, if (dark || vivid != null) Color.White else Color.Black, 0.18f)
    val base = if (dark) lerp(Color(0xFF050506), accent, 0.012f) else Color(0xFFF2F3F6)
    val card = if (dark) lerp(Color(0xFF17181D), accent, 0.06f) else Color.White
    return Palette(
        dark = dark,
        bgTop = lerp(base, accent, if (dark) 0.08f else 0.10f),
        bgBottom = base,
        // ته‌رنگ ملایم در پایین صفحه تا مشکی تخت و بی‌روح نباشد
        bgEdge = if (dark) lerp(base, end, 0.02f) else base,
        card = card,
        text = if (dark) Color(0xFFF5F6F8) else Color(0xFF14161B),
        textSub = if (dark) lerp(Color(0xFFB4B8C4), accent, 0.12f) else Color(0xFF565B67),
        accent = accent,
        buttonStart = button,
        buttonEnd = end,
        onButton = if (dark || vivid != null) Color(0xFF0F1013) else Color.White,
        warm = if (dark) Color(0xFFFFC857) else Color(0xFF92400E),
        overlay = if (dark) Color.White else Color(0xFF0F172A),
        heroStart = lerp(card, accent, if (dark) 0.22f else 0.11f),
        heroEnd = lerp(card, end, if (dark) 0.14f else 0.06f)
    )
}

private var palette by mutableStateOf(paletteOf(0, true))

// نام Mint و Sky از تم قبلی مانده: رنگ تأکید و انتهای گرادیان
val CardColor get() = palette.card
val TextMain get() = palette.text
val TextSub get() = palette.textSub
val Mint get() = palette.accent
val Sky get() = palette.buttonEnd
val OnButton get() = palette.onButton
val Warm get() = palette.warm // فقط دستاورد و استمرار
val Overlay get() = palette.overlay // برای خط‌ها و زمینه‌های کم‌رنگ
val BackgroundEnd get() = palette.bgBottom
val HeroStart get() = palette.heroStart
val HeroEnd get() = palette.heroEnd

val AppBackground get() =
    Brush.verticalGradient(0f to palette.bgTop, 0.45f to palette.bgBottom, 1f to palette.bgEdge)
val ButtonGradient get() = Brush.horizontalGradient(listOf(palette.buttonStart, palette.buttonEnd))

// ۰ = مثل گوشی، ۱ = روشن، ۲ = تیره
private var themeChoice by mutableIntStateOf(-1)

fun themeMode(context: Context): Int {
    if (themeChoice < 0) {
        themeChoice = context.getSharedPreferences("theme", Context.MODE_PRIVATE).getInt("mode", 0)
    }
    return themeChoice
}

fun setThemeMode(context: Context, mode: Int) {
    context.getSharedPreferences("theme", Context.MODE_PRIVATE).edit().putInt("mode", mode).apply()
    themeChoice = mode
}

// رنگ انتخاب‌شده (۰ تا ۹)
private var styleChoice by mutableIntStateOf(-1)

val themeNames get() = STYLES.map { it.name }

fun themeStyle(context: Context): Int {
    if (styleChoice < 0) {
        styleChoice = context.getSharedPreferences("theme", Context.MODE_PRIVATE)
            .getInt("style3", 3).coerceIn(STYLES.indices)
    }
    return styleChoice
}

fun setThemeStyle(context: Context, style: Int) {
    context.getSharedPreferences("theme", Context.MODE_PRIVATE).edit().putInt("style3", style).apply()
    styleChoice = style
}

// دایره‌ی نمونه‌رنگ در تنظیمات
fun themeSwatch(index: Int): Brush = paletteOf(index, palette.dark)
    .let { Brush.linearGradient(listOf(it.buttonStart, it.buttonEnd)) }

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

private fun colors(p: Palette) = (if (p.dark) darkColorScheme() else lightColorScheme()).copy(
    primary = p.accent,
    onPrimary = p.onButton,
    secondary = p.buttonEnd,
    secondaryContainer = p.accent.copy(alpha = 0.22f),
    onSecondaryContainer = p.text,
    tertiary = p.warm,
    background = p.bgBottom,
    onBackground = p.text,
    surface = p.card,
    onSurface = p.text,
    surfaceVariant = p.card,
    onSurfaceVariant = p.textSub,
    surfaceContainerLow = p.card,
    surfaceContainer = p.card,
    surfaceContainerHigh = p.card,
    surfaceContainerHighest = p.card
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val dark = when (themeMode(LocalContext.current)) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val style = themeStyle(LocalContext.current)
    remember(dark, style) { palette = paletteOf(style, dark) }

    // آیکون‌های نوار بالا و پایین گوشی با تم هماهنگ شوند
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = colors(palette), typography = AppTypography, content = content)
    }
}
