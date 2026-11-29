package com.example.studentappgpm.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = GpmPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = GpmPrimaryDark,
    onPrimaryContainer = Color.White,
    secondary = GpmIconTint,
    onSecondary = Color.White,
    background = Color(0xFF141324),
    surface = Color(0xFF1E1C33),
    onBackground = Color(0xFFF1EFFE),
    onSurface = Color(0xFFF1EFFE)
)

private val LightColorScheme = lightColorScheme(
    primary = GpmPrimaryPurple,
    onPrimary = Color.White,
    primaryContainer = GpmLavenderContainer,
    onPrimaryContainer = GpmPrimaryDark,
    secondary = GpmIconTint,
    onSecondary = Color.White,
    background = GpmLavenderBackground,
    surface = GpmLavenderSurface,
    onBackground = GpmTextPrimary,
    onSurface = GpmTextPrimary,
    surfaceVariant = GpmLavenderContainer,
    onSurfaceVariant = GpmTextSecondary,
    outline = GpmLavenderBorder
)

@Composable
fun StudentAppGPMTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // We retain the consistent GPM brand aesthetic from the PDF
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = Color.Transparent.toArgb()
                window.navigationBarColor = Color.Transparent.toArgb()
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}