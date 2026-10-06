package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val TigerSportColorScheme = darkColorScheme(
    primary = TigerRed,
    onPrimary = TigerWhite,
    primaryContainer = TigerRedContainer,
    onPrimaryContainer = TigerRedLight,
    secondary = TigerWhite,
    onSecondary = TigerDark,
    secondaryContainer = TigerDarkCardElevated,
    onSecondaryContainer = TigerWhite,
    tertiary = StatusGreen,
    onTertiary = TigerWhite,
    background = TigerDark,
    onBackground = TigerWhite,
    surface = TigerDarkSurface,
    onSurface = TigerWhite,
    surfaceVariant = TigerDarkCard,
    onSurfaceVariant = TigerTextSecondary,
    outline = TigerBorder,
    outlineVariant = TigerBorder,
    error = StatusRed,
    onError = TigerWhite
)

@Composable
fun TigerSportTheme(
    darkTheme: Boolean = true, // Tiger Sports branding is designed around dark theme
    content: @Composable () -> Unit
) {
    val colorScheme = TigerSportColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = TigerDark.toArgb()
            window.navigationBarColor = TigerDark.toArgb()
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = false
            insetsController.isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
