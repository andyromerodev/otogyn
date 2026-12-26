package com.tamayoclinic.otogyn.core.designsystem

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import com.tamayoclinic.otogyn.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeParseException

// The Material picker works with midnight UTC: any other zone would move the day.
private fun dateFromPickerMillis(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()

private fun pickerMillisFromDate(date: String): Long? = try {
    LocalDate.parse(date).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
} catch (_: DateTimeParseException) {
    null
}

/** A form field that picks a `yyyy-MM-dd` day; [value] is the text shown for [date]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
    label: String,
    date: String,
    value: String,
    enabled: Boolean,
    onSelect: (String) -> Unit,
) {
    var picking by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    FormPickerField(
        label = label,
        value = value,
        isPlaceholder = date.isBlank(),
        trailingIcon = R.drawable.ic_calendar,
        isEnabled = enabled,
        onClick = {
            focusManager.clearFocus()
            picking = true
        },
    )

    if (picking) {
        val locale = LocalConfiguration.current.locales[0]
        val pickerState = remember {
            val millis = pickerMillisFromDate(date)
            val years = DatePickerDefaults.YearRange
            val year = date.take(4).toIntOrNull() ?: years.first
            DatePickerState(
                locale = locale,
                initialSelectedDateMillis = millis,
                initialDisplayedMonthMillis = millis,
                yearRange = minOf(years.first, year)..maxOf(years.last, year),
            )
        }
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { onSelect(dateFromPickerMillis(it)) }
                        picking = false
                    },
                ) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text("Cancelar") } },
        ) {
            DatePicker(state = pickerState)
        }
    }
}
