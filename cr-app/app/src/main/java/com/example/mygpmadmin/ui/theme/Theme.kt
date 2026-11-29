package com.example.mygpmadmin.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val AdminLightScheme = lightColorScheme(
    primary = MyGPMDeepBlue,
    onPrimary = MyGPMWhite,
    secondary = MyGPMDeepTeal,
    onSecondary = MyGPMWhite,
    tertiary = MyGPMBlue,
    background = GPMBackground,
    onBackground = MyGPMText,
    surface = GPMCard,
    onSurface = MyGPMText,
    error = GPMErrorRed,
    onError = MyGPMWhite
)

@Composable
fun MyGPMAdminTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AdminLightScheme, typography = MyGPMTypography, content = content)
}
