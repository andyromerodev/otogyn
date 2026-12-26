package com.tamayoclinic.otogyn.core.designsystem

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.tamayoclinic.otogyn.R

data class SpeedDialAction(val title: String, val onClick: () -> Unit)

/**
 * One "add" button that unfolds its actions above it. It fills the screen it is placed on,
 * so a tap outside (or the back gesture) closes it.
 */
@Composable
fun SpeedDialFab(
    actions: List<SpeedDialAction>,
    openDescription: String,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = expanded) { expanded = false }

    Box(modifier = modifier.fillMaxSize()) {
        if (expanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(OtoGynColors.Text.copy(alpha = 0.32f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { expanded = false }
                    // Screen readers close it with the button or the back gesture.
                    .clearAndSetSemantics {},
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.End,
        ) {
            if (expanded) {
                actions.forEach { action ->
                    ExtendedFloatingActionButton(
                        onClick = {
                            expanded = false
                            action.onClick()
                        },
                        shape = RoundedCornerShape(20.dp),
                        containerColor = OtoGynColors.PrimarySoft,
                        contentColor = OtoGynColors.OnPrimaryContainer,
                    ) {
                        Icon(painterResource(R.drawable.ic_add), contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = action.title, style = OtoGynTypography.fabLabel)
                    }
                }
            }
            FloatingActionButton(
                onClick = { expanded = !expanded },
                shape = RoundedCornerShape(20.dp),
                containerColor = OtoGynColors.Primary,
                contentColor = Color.White,
            ) {
                Icon(
                    painterResource(if (expanded) R.drawable.ic_close else R.drawable.ic_add),
                    contentDescription = if (expanded) "Cerrar" else openDescription,
                )
            }
        }
    }
}
