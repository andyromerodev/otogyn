package com.tamayoclinic.otogyn.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object OtoGynColors {
    val Primary = Color(0xFF0F766E)
    val PrimarySoft = Color(0xFFD7F4EF)
    val OnPrimaryContainer = Color(0xFF0A3D39)
    val Background = Color(0xFFF5FCFB)
    val Text = Color(0xFF103B39)
    val TextSecondary = Color(0xFF5B7775)
    val TonalSurface = Color(0xFFE9F6F4)
    val Completed = Color(0xFFDFF0ED)
    val PendingSoft = Color(0xFFFFE3C7)
    val OnPendingSoft = Color(0xFF5A3200)
    val UrgentSoft = Color(0xFFF9DEDC)
    val OnUrgentSoft = Color(0xFF410E0B)
    val Card = Color(0xFFFFFFFF)
    val FieldBorder = Color(0xFFABCFCD)
    val UrgentBadge = Color(0xFFB3261E)
    val Error = Color(0xFFB3261E)
    // Light tint paired with Error (~5.14:1 WCAG AA contrast).
    val ErrorSoft = UrgentSoft
}

private val LightColors = lightColorScheme(
    primary = OtoGynColors.Primary,
    onPrimary = Color.White,
    primaryContainer = OtoGynColors.PrimarySoft,
    onPrimaryContainer = OtoGynColors.OnPrimaryContainer,
    secondary = OtoGynColors.Primary,
    onSecondary = Color.White,
    secondaryContainer = OtoGynColors.PrimarySoft,
    onSecondaryContainer = OtoGynColors.OnPrimaryContainer,
    tertiary = OtoGynColors.Primary,
    onTertiary = Color.White,
    tertiaryContainer = OtoGynColors.PrimarySoft,
    onTertiaryContainer = OtoGynColors.OnPrimaryContainer,
    error = OtoGynColors.Error,
    onError = Color.White,
    errorContainer = OtoGynColors.ErrorSoft,
    onErrorContainer = OtoGynColors.OnUrgentSoft,
    background = OtoGynColors.Background,
    onBackground = OtoGynColors.Text,
    surface = OtoGynColors.Background,
    onSurface = OtoGynColors.Text,
    surfaceVariant = OtoGynColors.PrimarySoft,
    onSurfaceVariant = OtoGynColors.TextSecondary,
    surfaceBright = OtoGynColors.Card,
    surfaceDim = OtoGynColors.Background,
    surfaceContainerLowest = OtoGynColors.Card,
    surfaceContainerLow = OtoGynColors.Card,
    surfaceContainer = OtoGynColors.Card,
    surfaceContainerHigh = OtoGynColors.Card,
    surfaceContainerHighest = OtoGynColors.Card,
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
