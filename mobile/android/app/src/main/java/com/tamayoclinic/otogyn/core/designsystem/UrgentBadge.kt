package com.tamayoclinic.otogyn.core.designsystem

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun UrgentBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = OtoGynColors.UrgentBadge,
        contentColor = Color.White,
        shape = CircleShape,
    ) {
        Text(
            text = "Urgente",
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = OtoGynTypography.badge,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}
