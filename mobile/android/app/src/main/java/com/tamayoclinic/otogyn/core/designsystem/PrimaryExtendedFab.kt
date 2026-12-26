package com.tamayoclinic.otogyn.core.designsystem

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.tamayoclinic.otogyn.R

/** The primary "add" floating button used on Inicio, Citas and Pacientes. */
@Composable
fun PrimaryExtendedFab(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AddExtendedFab(title, onClick, modifier, OtoGynColors.Primary, Color.White)
}

/** A second "add" action, stacked above the primary one. */
@Composable
fun SecondaryExtendedFab(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AddExtendedFab(title, onClick, modifier, OtoGynColors.PrimarySoft, OtoGynColors.OnPrimaryContainer)
}

@Composable
private fun AddExtendedFab(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier,
    containerColor: Color,
    contentColor: Color,
) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        containerColor = containerColor,
        contentColor = contentColor,
    ) {
        Icon(painterResource(R.drawable.ic_add), contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = title, style = OtoGynTypography.fabLabel)
    }
}
