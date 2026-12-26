package com.tamayoclinic.otogyn.core.designsystem

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

enum class AppointmentStatusBadgeTone {
    Neutral,
    Error,
}

/** Selects the badge tone from the wire status code, never from the display label. */
fun appointmentStatusBadgeTone(status: String?): AppointmentStatusBadgeTone =
    if (status == "cancelled") AppointmentStatusBadgeTone.Error else AppointmentStatusBadgeTone.Neutral

@Composable
fun AppointmentStatusBadge(
    label: String,
    status: String?,
    modifier: Modifier = Modifier,
) {
    val tone = appointmentStatusBadgeTone(status)
    val containerColor = when (tone) {
        AppointmentStatusBadgeTone.Error -> MaterialTheme.colorScheme.errorContainer
        AppointmentStatusBadgeTone.Neutral -> MaterialTheme.colorScheme.primaryContainer
    }
    val contentColor = when (tone) {
        AppointmentStatusBadgeTone.Error -> MaterialTheme.colorScheme.onErrorContainer
        AppointmentStatusBadgeTone.Neutral -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    Surface(
        modifier = modifier,
        color = containerColor,
        contentColor = contentColor,
        shape = CircleShape,
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = OtoGynTypography.badge,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}
