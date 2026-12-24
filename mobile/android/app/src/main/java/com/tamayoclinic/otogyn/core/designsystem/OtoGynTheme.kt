package com.tamayoclinic.otogyn.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object OtoGynColors {
    val Primary = Color(0xFF0F766E)
    val PrimarySoft = Color(0xFFD7F4EF)
    val Background = Color(0xFFF5FCFB)
    val Text = Color(0xFF103B39)
    val TextSecondary = Color(0xFF5B7775)
    val Error = Color(0xFFB3261E)
    // Light tint paired with Error (~5.14:1 WCAG AA contrast).
    val ErrorSoft = Color(0xFFF9DEDC)
}

private val LightColors = lightColorScheme(
    primary = OtoGynColors.Primary,
    onPrimary = Color.White,
    primaryContainer = OtoGynColors.PrimarySoft,
    onPrimaryContainer = OtoGynColors.Text,
    secondary = OtoGynColors.Primary,
    onSecondary = Color.White,
    secondaryContainer = OtoGynColors.PrimarySoft,
    onSecondaryContainer = OtoGynColors.Text,
    tertiary = OtoGynColors.Primary,
    onTertiary = Color.White,
    tertiaryContainer = OtoGynColors.PrimarySoft,
    onTertiaryContainer = OtoGynColors.Text,
    error = OtoGynColors.Error,
    onError = Color.White,
    errorContainer = OtoGynColors.ErrorSoft,
    onErrorContainer = OtoGynColors.Error,
    background = OtoGynColors.Background,
    onBackground = OtoGynColors.Text,
    surface = OtoGynColors.Background,
    onSurface = OtoGynColors.Text,
    surfaceVariant = OtoGynColors.PrimarySoft,
    onSurfaceVariant = OtoGynColors.TextSecondary,
    surfaceBright = Color.White,
    surfaceDim = OtoGynColors.Background,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
    outline = OtoGynColors.TextSecondary,
    outlineVariant = OtoGynColors.PrimarySoft,
)

@Composable
fun OtoGynTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content,
    )
}
