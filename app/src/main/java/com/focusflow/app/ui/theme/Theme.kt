package com.focusflow.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary             = FocusPrimary,
    onPrimary           = Color.White,
    primaryContainer    = Color(0xFF1A1A2E),
    onPrimaryContainer  = FocusPrimary,
    secondary           = FocusSecondary,
    onSecondary         = Color(0xFF003824),
    secondaryContainer  = Color(0xFF00362A),
    onSecondaryContainer= FocusSecondary,
    tertiary            = FocusGold,
    background          = DarkBackground,
    onBackground        = TextPrimaryDark,
    surface             = DarkSurface,
    onSurface           = TextPrimaryDark,
    surfaceVariant      = DarkSurfaceVariant,
    onSurfaceVariant    = TextSecondaryDark,
    error               = FocusAccent,
    outline             = Color(0xFF3A3A4E)
)

private val LightColorScheme = lightColorScheme(
    primary             = FocusPrimary,
    onPrimary           = Color.White,
    primaryContainer    = Color(0xFFECEBFF),
    onPrimaryContainer  = Color(0xFF1B0090),
    secondary           = FocusSecondary,
    onSecondary         = Color.White,
    secondaryContainer  = Color(0xFFCCFFEE),
    onSecondaryContainer= Color(0xFF003824),
    background          = LightBackground,
    onBackground        = TextPrimaryLight,
    surface             = LightSurface,
    onSurface           = TextPrimaryLight,
    surfaceVariant      = LightSurfaceVariant,
    onSurfaceVariant    = TextSecondaryLight,
    error               = FocusAccent,
    outline             = Color(0xFFCACAD8)
)

@Composable
fun FocusFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }
    MaterialTheme(colorScheme = colorScheme, typography = FocusFlowTypography, content = content)
}
