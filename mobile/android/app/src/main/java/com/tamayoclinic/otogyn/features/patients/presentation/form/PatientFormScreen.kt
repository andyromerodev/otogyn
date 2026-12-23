package com.tamayoclinic.otogyn.features.patients.presentation.form

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tamayoclinic.otogyn.core.designsystem.ErrorView
import com.tamayoclinic.otogyn.core.designsystem.FormField
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeleton
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeletonVariant
import com.tamayoclinic.otogyn.core.designsystem.PrimaryButton
import com.tamayoclinic.otogyn.core.mvi.CollectEffects
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** How the patient screens show a birth date. */
internal val BIRTH_DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

// The Material picker works with midnight UTC: any other zone would move the day.
internal fun birthDateFromPickerMillis(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

internal fun pickerMillisFromBirthDate(date: LocalDate): Long =
    date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientFormScreen(
    viewModel: PatientFormViewModel,
    onSaved: () -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    // While saving, leaving would hide whether the patient was saved.
    val leave = {
        when {
            state.isSaving -> Unit
            state.hasChanges -> confirmDiscard = true
            else -> onBack()
        }
    }

    LaunchedEffect(viewModel) { viewModel.onIntent(PatientFormIntent.Load) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is PatientFormEffect.Saved -> onSaved()
        }
    }
    BackHandler(enabled = state.hasChanges || state.isSaving) { leave() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        TopAppBar(
            title = {
                Text(
                    text = if (state.patientId == null) "Registrar paciente" else "Editar paciente",
                    modifier = Modifier.semantics { heading() },
                )
            },
            navigationIcon = {
                TextButton(onClick = leave, enabled = !state.isSaving) { Text("Cancelar") }
            },
        )
        when {
            state.isReady -> Fields(state = state, onIntent = viewModel::onIntent)
            state.showSkeleton -> LoadingSkeleton(
                variant = LoadingSkeletonVariant.PatientForm,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            )
            else -> state.error?.let { message ->
                ErrorView(message = message, onRetry = { viewModel.onIntent(PatientFormIntent.Load) })
            }
        }
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("¿Descartar los cambios?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDiscard = false
                        onBack()
                    },
                ) { Text("Descartar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDiscard = false }) { Text("Seguir editando") }
            },
        )
    }
}

@Composable
private fun Fields(state: PatientFormState, onIntent: (PatientFormIntent) -> Unit) {
    val focusManager = LocalFocusManager.current
    val enabled = !state.isSaving
    val field = Modifier.fillMaxWidth()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // The keyboard must not learn patient data: no autocorrection anywhere.
        FormField(
            label = "Nombre completo",
            value = state.fullName,
            onValueChange = { onIntent(PatientFormIntent.FullNameChanged(it)) },
            modifier = field,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                autoCorrectEnabled = false,
            ),
        )
        FormField(
            label = "Teléfono",
            value = state.phone,
            onValueChange = { onIntent(PatientFormIntent.PhoneChanged(it)) },
            modifier = field,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Phone,
            ),
        )
        FormField(
            label = "Email",
            value = state.email,
            onValueChange = { onIntent(PatientFormIntent.EmailChanged(it)) },
            modifier = field,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Email,
            ),
        )
        BirthDateField(
            value = state.birthDate,
            enabled = enabled,
            onChange = { onIntent(PatientFormIntent.BirthDateChanged(it)) },
        )
        FormField(
            label = "Documento",
            value = state.documentId,
            onValueChange = { onIntent(PatientFormIntent.DocumentIdChanged(it)) },
            modifier = field,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
        )
        FormField(
            label = "Notas administrativas",
            value = state.administrativeNotes,
            onValueChange = { onIntent(PatientFormIntent.NotesChanged(it)) },
            modifier = field,
            enabled = enabled,
            singleLine = false,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                autoCorrectEnabled = false,
            ),
        )
        Row(
            modifier = field
                .heightIn(min = 48.dp)
                .toggleable(
                    value = state.isUrgent,
                    enabled = enabled,
                    role = Role.Checkbox,
                    onValueChange = { onIntent(PatientFormIntent.UrgentChanged(it)) },
                ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = state.isUrgent, onCheckedChange = null, enabled = enabled)
            Text("Marcar paciente como urgente")
        }
        state.error?.let { ErrorView(message = it) }
        PrimaryButton(
            title = when {
                state.isSaving -> "Guardando..."
                state.patientId == null -> "Registrar paciente"
                else -> "Guardar cambios"
            },
            onClick = {
                focusManager.clearFocus()
                onIntent(PatientFormIntent.Save)
            },
            isEnabled = enabled,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BirthDateField(value: LocalDate?, enabled: Boolean, onChange: (LocalDate?) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    Column {
        Text(text = "Fecha de nacimiento", style = MaterialTheme.typography.labelLarge)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = {
                    focusManager.clearFocus()
                    picking = true
                },
                modifier = Modifier.heightIn(min = 48.dp),
                enabled = enabled,
            ) {
                Text(value?.format(BIRTH_DATE_FORMAT) ?: "Seleccionar fecha")
            }
            if (value != null) {
                TextButton(onClick = { onChange(null) }, enabled = enabled) { Text("Borrar fecha") }
            }
        }
    }

    if (picking) {
        val locale = LocalConfiguration.current.locales[0]
        // Not the saveable state: the birth date must not end up in the saved instance state.
        val pickerState = remember {
            val millis = value?.let(::pickerMillisFromBirthDate)
            val years = DatePickerDefaults.YearRange
            val year = value?.year ?: years.first
            DatePickerState(
                locale = locale,
                initialSelectedDateMillis = millis,
                initialDisplayedMonthMillis = millis,
                // A stored date outside the default range must still open.
                yearRange = minOf(years.first, year)..maxOf(years.last, year),
            )
        }
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { onChange(birthDateFromPickerMillis(it)) }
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
