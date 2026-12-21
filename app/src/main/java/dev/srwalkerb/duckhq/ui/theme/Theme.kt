package dev.srwalkerb.duckhq.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.srwalkerb.duckhq.data.settings.ThemeMode

@Immutable
data class DuckColors(
    val bg: Color,
    val card: Color,
    val label: Color,
    val secondary: Color,
    val tertiary: Color,
    val separator: Color,
    val fill: Color,
    val track: Color,
    val accent: Color,
    val onAccent: Color,
    val accentText: Color,
    val success: Color,
    val tabBar: Color,
    val isDark: Boolean,
    val destructive: Color = Color(0xFFFF3B30),
)

val LightDuck = DuckColors(
    bg = Color(0xFFF2F2F7),
    card = Color(0xFFFFFFFF),
    label = Color(0xFF1C1C1E),
    secondary = Color(0xFF6C6C70),
    tertiary = Color(0xFFAEAEB2),
    separator = Color(0x383C3C43),
    fill = Color(0xFFE3E3E8),
    track = Color(0xFFE5E5EA),
    accent = Color(0xFFFFB800),
    onAccent = Color(0xFF1C1C1E),
    accentText = Color(0xFF9A5B00),
    success = Color(0xFF1F7A4D),
    tabBar = Color(0xF5F9F9FB),
    isDark = false,
)

val DarkDuck = DuckColors(
    bg = Color(0xFF000000),
    card = Color(0xFF1C1C1E),
    label = Color(0xFFFFFFFF),
    secondary = Color(0xFF98989F),
    tertiary = Color(0xFF5A5A5F),
    separator = Color(0x40FFFFFF),
    fill = Color(0xFF2C2C2E),
    track = Color(0xFF3A3A3C),
    accent = Color(0xFFFFB800),
    onAccent = Color(0xFF1C1C1E),
    accentText = Color(0xFFFFC531),
    success = Color(0xFF30D158),
    tabBar = Color(0xF5161618),
    isDark = true,
    destructive = Color(0xFFFF453A),
)

val LocalDuckColors = staticCompositionLocalOf { LightDuck }

object Duck {
    val colors: DuckColors
        @Composable get() = LocalDuckColors.current
}

object DuckType {
    val largeTitle = TextStyle(fontSize = 34.sp, lineHeight = 41.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp)
    val title2 = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp)
    val title3 = TextStyle(fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold)
    val headline = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
    val body = TextStyle(fontSize = 17.sp, lineHeight = 22.sp)
    val callout = TextStyle(fontSize = 16.sp, lineHeight = 21.sp)
    val subhead = TextStyle(fontSize = 15.sp, lineHeight = 20.sp)
    val footnote = TextStyle(fontSize = 13.sp, lineHeight = 18.sp)
    val caption = TextStyle(fontSize = 12.sp, lineHeight = 16.sp)
    val caption2 = TextStyle(fontSize = 11.sp, lineHeight = 13.sp)
}

fun isDarkFor(mode: ThemeMode, system: Boolean): Boolean = when (mode) {
    ThemeMode.SYSTEM -> system
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun DuckHQTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = isDarkFor(mode, isSystemInDarkTheme())
    val c = if (dark) DarkDuck else LightDuck
    val scheme = if (dark) {
        darkColorScheme(
            primary = c.accent, onPrimary = c.onAccent, background = c.bg, onBackground = c.label,
            surface = c.card, onSurface = c.label, surfaceVariant = c.fill, onSurfaceVariant = c.secondary,
            surfaceContainer = c.card, surfaceContainerHigh = c.card, surfaceContainerLow = c.card,
        )
    } else {
        lightColorScheme(
            primary = c.accent, onPrimary = c.onAccent, background = c.bg, onBackground = c.label,
            surface = c.card, onSurface = c.label, surfaceVariant = c.fill, onSurfaceVariant = c.secondary,
            surfaceContainer = c.card, surfaceContainerHigh = c.card, surfaceContainerLow = c.card,
        )
    }
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalDuckColors provides c, LocalContentColor provides c.label) {
            content()
        }
    }
}
