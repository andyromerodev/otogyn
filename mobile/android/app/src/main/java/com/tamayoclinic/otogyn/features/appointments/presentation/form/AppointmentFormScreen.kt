package com.tamayoclinic.otogyn.features.appointments.presentation.form

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.FilterChip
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
import com.tamayoclinic.otogyn.core.designsystem.LoadingView
import com.tamayoclinic.otogyn.core.designsystem.PrimaryButton
import com.tamayoclinic.otogyn.core.mvi.CollectEffects
import com.tamayoclinic.otogyn.features.appointments.domain.model.Slot
import com.tamayoclinic.otogyn.features.appointments.presentation.appointmentDateDisplay
import com.tamayoclinic.otogyn.features.appointments.presentation.limaTimeLabel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeParseException

// The Material picker works with midnight UTC: any other zone would move the day.
internal fun appointmentDateFromPickerMillis(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()

internal fun pickerMillisFromAppointmentDate(date: String): Long? = try {
    LocalDate.parse(date).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
} catch (_: DateTimeParseException) {
    null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppointmentFormScreen(
    viewModel: AppointmentFormViewModel,
    onSaved: () -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    // While saving, leaving would hide whether the appointment was saved.
    val leave = {
        when {
            state.isSaving -> Unit
            state.hasChanges -> confirmDiscard = true
            else -> onBack()
        }
    }

    LaunchedEffect(viewModel) { viewModel.onIntent(AppointmentFormIntent.Load) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            AppointmentFormEffect.Saved -> onSaved()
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
                    text = if (state.isEditing) "Editar cita" else "Nueva cita",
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
                variant = LoadingSkeletonVariant.AppointmentForm,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            )
            else -> state.error?.let { message ->
                ErrorView(message = message, onRetry = { viewModel.onIntent(AppointmentFormIntent.Load) })
            }
        }
    }

    if (state.isPatientPickerOpen) {
        PickerDialog(
            title = "Seleccionar paciente",
            searchLabel = "Buscar paciente por nombre",
            search = state.patientSearch,
            onSearchChange = { viewModel.onIntent(AppointmentFormIntent.PatientSearchChanged(it)) },
            isLoading = state.isLoadingPatients,
            error = state.patientsError,
            emptyMessage = "No se encontraron pacientes con ese nombre.",
            options = state.patientOptions,
            optionKey = { it.id },
            optionLabel = { it.fullName },
            onOptionSelected = { viewModel.onIntent(AppointmentFormIntent.PatientSelected(it)) },
            onRetry = { viewModel.onIntent(AppointmentFormIntent.PatientPickerOpened) },
            onDismiss = { viewModel.onIntent(AppointmentFormIntent.PatientPickerClosed) },
        )
    }
    if (state.isServicePickerOpen) {
        PickerDialog(
            title = "Seleccionar servicio",
            searchLabel = "Buscar servicio por nombre",
            search = state.serviceSearch,
            onSearchChange = { viewModel.onIntent(AppointmentFormIntent.ServiceSearchChanged(it)) },
            isLoading = state.isLoadingServices,
            error = state.servicesError,
            emptyMessage = "No se encontraron servicios con ese nombre.",
            options = state.serviceOptions,
            optionKey = { it.id },
            optionLabel = { "${it.name} · ${it.defaultDurationMinutes} min" },
            onOptionSelected = { viewModel.onIntent(AppointmentFormIntent.ServiceSelected(it)) },
            onRetry = { viewModel.onIntent(AppointmentFormIntent.ServicePickerOpened) },
            onDismiss = { viewModel.onIntent(AppointmentFormIntent.ServicePickerClosed) },
        )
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
private fun Fields(state: AppointmentFormState, onIntent: (AppointmentFormIntent) -> Unit) {
    val focusManager = LocalFocusManager.current
    val enabled = !state.isSaving
    val field = Modifier.fillMaxWidth()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PickerField(
            label = "Paciente",
            value = state.patientName.ifEmpty { "Selecciona un paciente" },
            enabled = enabled,
            onClick = { onIntent(AppointmentFormIntent.PatientPickerOpened) },
        )
        PickerField(
            label = "Servicio",
            value = state.serviceName.ifEmpty { "Selecciona un servicio" },
            enabled = enabled,
            onClick = { onIntent(AppointmentFormIntent.ServicePickerOpened) },
        )
        FormField(
            label = "Precio acordado (MXN)",
            value = state.agreedPrice,
            onValueChange = { onIntent(AppointmentFormIntent.PriceChanged(it)) },
            modifier = field,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Decimal,
            ),
        )
        DateField(
            date = state.date,
            enabled = enabled,
            onSelect = { onIntent(AppointmentFormIntent.DateSelected(it)) },
        )
        SlotsField(state = state, enabled = enabled, onIntent = onIntent)
        Row(
            modifier = field
                .heightIn(min = 48.dp)
                .toggleable(
                    value = state.isUrgent,
                    enabled = enabled,
                    role = Role.Checkbox,
                    onValueChange = { onIntent(AppointmentFormIntent.UrgentChanged(it)) },
                ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = state.isUrgent, onCheckedChange = null, enabled = enabled)
            Text("Marcar como urgente")
        }
        FormField(
            label = "Motivo breve",
            value = state.reason,
            onValueChange = { onIntent(AppointmentFormIntent.ReasonChanged(it)) },
            modifier = field,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                autoCorrectEnabled = false,
            ),
        )
        FormField(
            label = "Notas administrativas",
            value = state.notes,
            onValueChange = { onIntent(AppointmentFormIntent.NotesChanged(it)) },
            modifier = field,
            enabled = enabled,
            singleLine = false,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                autoCorrectEnabled = false,
            ),
        )
        state.error?.let { ErrorView(message = it) }
        PrimaryButton(
            title = when {
                state.isSaving -> "Guardando..."
                state.isEditing -> "Guardar cambios"
                else -> "Registrar cita"
            },
            onClick = {
                focusManager.clearFocus()
                onIntent(AppointmentFormIntent.Save)
            },
            isEnabled = enabled,
        )
    }
}

@Composable
private fun PickerField(
    label: String,
    value: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
        OutlinedButton(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            enabled = enabled,
        ) {
            Text(text = value)
        }
    }
}

@Composable
private fun SlotsField(
    state: AppointmentFormState,
    enabled: Boolean,
    onIntent: (AppointmentFormIntent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = "Horario", style = MaterialTheme.typography.labelLarge)
        state.currentTimeLabel?.let { currentTime ->
            TextButton(
                onClick = { onIntent(AppointmentFormIntent.CurrentTimeSelected) },
                enabled = enabled,
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                Text(text = currentTime)
            }
        }
        when {
            state.serviceId.isBlank() -> Text(
                text = "Primero elige un servicio para ver horarios.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            state.isLoadingSlots -> LoadingSkeleton(
                variant = LoadingSkeletonVariant.AppointmentSlots,
                modifier = Modifier.fillMaxWidth(),
            )
            state.slotsError != null -> ErrorView(
                message = state.slotsError,
                onRetry = { onIntent(AppointmentFormIntent.RetrySlots) },
            )
            state.slots.isEmpty() -> state.emptySlotsMessage?.let { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            else -> SlotsGrid(
                slots = state.slots,
                selectedStartsAt = state.selectedSlotStartsAt,
                enabled = enabled,
                onSelect = { onIntent(AppointmentFormIntent.SlotSelected(it)) },
            )
        }
    }
}

@Composable
private fun SlotsGrid(
    slots: List<Slot>,
    selectedStartsAt: String?,
    enabled: Boolean,
    onSelect: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        slots.chunked(3).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { slot ->
                    FilterChip(
                        selected = slot.startsAt == selectedStartsAt,
                        onClick = { onSelect(slot.startsAt) },
                        label = { Text(limaTimeLabel(slot.startsAt)) },
                        enabled = enabled,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp),
                    )
                }
                repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(date: String, enabled: Boolean, onSelect: (String) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = "Fecha", style = MaterialTheme.typography.labelLarge)
        OutlinedButton(
            onClick = {
                focusManager.clearFocus()
                picking = true
            },
            modifier = Modifier.heightIn(min = 48.dp),
            enabled = enabled,
        ) {
            Text(date.takeIf { it.isNotBlank() }?.let(::appointmentDateDisplay) ?: "Seleccionar fecha")
        }
    }

    if (picking) {
        val locale = LocalConfiguration.current.locales[0]
        val pickerState = remember {
            val millis = pickerMillisFromAppointmentDate(date)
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
                        pickerState.selectedDateMillis?.let {
                            onSelect(appointmentDateFromPickerMillis(it))
                        }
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

@Composable
private fun <T> PickerDialog(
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
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        TextButton(onClick = onRetry) { Text("Reintentar") }
                    }
                    options.isEmpty() -> Text(
                        text = emptyMessage,
                        style = MaterialTheme.typography.bodyMedium,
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
