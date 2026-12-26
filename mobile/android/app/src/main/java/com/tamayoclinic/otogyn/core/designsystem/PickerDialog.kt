package com.tamayoclinic.otogyn.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** A dialog to search and pick one option. */
@Composable
fun <T> PickerDialog(
    title: String,
    searchLabel: String,
    search: String,
    onSearchChange: (String) -> Unit,
    isLoading: Boolean,
    error: String?,
    emptyMessage: String,
    options: List<T>,
    optionKey: (T) -> String,
    optionLabel: (T) -> String,
    onOptionSelected: (T) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FormField(
                    label = searchLabel,
                    value = search,
                    onValueChange = onSearchChange,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                )
                when {
                    isLoading -> LoadingView()
                    error != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = error,
                            color = OtoGynColors.Error,
                            style = OtoGynTypography.body,
                        )
                        TextButton(onClick = onRetry) { Text("Reintentar") }
                    }
                    options.isEmpty() -> Text(
                        text = emptyMessage,
                        color = OtoGynColors.Text,
                        style = OtoGynTypography.body,
                    )
                    else -> LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                    ) {
                        items(options, key = { optionKey(it) }) { option ->
                            TextButton(
                                onClick = { onOptionSelected(option) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                            ) {
                                Text(text = optionLabel(option))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
    )
}
