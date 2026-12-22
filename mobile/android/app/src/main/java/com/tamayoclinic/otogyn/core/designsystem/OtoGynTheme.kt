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
}

private val LightColors = lightColorScheme(
    primary = OtoGynColors.Primary,
    onPrimary = Color.White,
    primaryContainer = OtoGynColors.PrimarySoft,
    onPrimaryContainer = OtoGynColors.Text,
    background = OtoGynColors.Background,
    onBackground = OtoGynColors.Text,
    surface = OtoGynColors.Background,
    onSurface = OtoGynColors.Text,
    surfaceVariant = OtoGynColors.PrimarySoft,
    onSurfaceVariant = OtoGynColors.TextSecondary,
    outline = OtoGynColors.TextSecondary,
)

@Composable
fun OtoGynTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content,
    )
}
