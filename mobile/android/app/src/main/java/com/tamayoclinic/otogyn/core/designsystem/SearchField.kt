package com.tamayoclinic.otogyn.core.designsystem

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tamayoclinic.otogyn.R

/** Filled pill search field used at the top of the Citas and Pacientes lists. */
@Composable
fun SearchField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = label },
        placeholder = {
            Text(
                text = label,
                color = OtoGynColors.TextSecondary,
                style = OtoGynTypography.searchText,
                maxLines = 1,
            )
        },
        leadingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null,
                tint = OtoGynColors.TextSecondary,
                modifier = Modifier.size(20.dp),
            )
        },
        trailingIcon = if (value.isNotEmpty()) {
            {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = "Borrar búsqueda",
                        tint = OtoGynColors.TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        } else {
            null
        },
        singleLine = true,
        textStyle = OtoGynTypography.searchText,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = OtoGynColors.Completed,
            unfocusedContainerColor = OtoGynColors.Completed,
            disabledContainerColor = OtoGynColors.Completed,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            focusedTextColor = OtoGynColors.Text,
            unfocusedTextColor = OtoGynColors.Text,
            disabledTextColor = OtoGynColors.Text,
            cursorColor = OtoGynColors.Primary,
        ),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
    )
}
