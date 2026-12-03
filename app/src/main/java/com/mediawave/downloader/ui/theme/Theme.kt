package com.mediawave.downloader.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Brand colors - deep space purple palette
val Purple10 = Color(0xFF0D0A1F)
val Purple15 = Color(0xFF110E28)
val Purple20 = Color(0xFF1A1535)
val Purple30 = Color(0xFF252046)
val Purple40 = Color(0xFF3A3270)
val Purple50 = Color(0xFF4E458F)
val Purple60 = Color(0xFF6C63FF)
val Purple70 = Color(0xFF8880FF)
val Purple80 = Color(0xFFB3AFFF)
val Purple90 = Color(0xFFD9D7FF)
val Purple95 = Color(0xFFECEBFF)

val Accent = Color(0xFF7C5CFF)
val AccentLight = Color(0xFF9D8CFF)
val AccentDark = Color(0xFF5B3FE0)
val AccentCyan = Color(0xFF4CC9F0)

val AccentGradient = Brush.linearGradient(
    colors = listOf(Accent, AccentCyan),
)

val DarkBg = Color(0xFF080812)
val DarkSurface = Color(0xFF121224)
val DarkSurfaceVariant = Color(0xFF1B1B32)
val DarkCard = Color(0xFF17172B)
val DarkOutline = Color(0xFF2B2B4A)

val TextPrimary = Color(0xFFF0EFFF)
val TextSecondary = Color(0xFFA4A2C8)
val TextTertiary = Color(0xFF6E6C96)

val ErrorColor = Color(0xFFFF6B7A)
val SuccessColor = Color(0xFF4ADE80)
val WarningColor = Color(0xFFFFD166)

private val DarkColorScheme = darkColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    primaryContainer = Purple30,
    onPrimaryContainer = Purple90,
    secondary = AccentCyan,
    onSecondary = Color(0xFF00131A),
    secondaryContainer = Purple20,
    onSecondaryContainer = Purple80,
    tertiary = AccentLight,
    onTertiary = Color.White,
    background = DarkBg,
    onBackground = TextPrimary,
    surface = DarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = DarkOutline,
    outlineVariant = Color(0xFF232340),
    error = ErrorColor,
    onError = Color.White,
    scrim = Color(0x80000000),
)

private val LightColorScheme = lightColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    primaryContainer = Purple90,
    onPrimaryContainer = Purple20,
    secondary = Color(0xFF007A99),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6F4FF),
    onSecondaryContainer = Color(0xFF003544),
    tertiary = AccentDark,
    onTertiary = Color.White,
    background = Color(0xFFF7F6FF),
    onBackground = Color(0xFF1A1A35),
    surface = Color.White,
    onSurface = Color(0xFF1A1A35),
    surfaceVariant = Color(0xFFECEBFF),
    onSurfaceVariant = Color(0xFF4A4870),
    outline = Color(0xFFB8B6D9),
    outlineVariant = Color(0xFFDDDCF0),
    error = Color(0xFFB00020),
    onError = Color.White,
)

@Composable
fun MediaWaveTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.setDecorFitsSystemWindows(window, false)
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MediaWaveTypography,
        content = content,
    )
}
