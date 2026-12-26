package com.tamayoclinic.otogyn.features.finances.presentation.payment

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tamayoclinic.otogyn.R
import com.tamayoclinic.otogyn.core.designsystem.DatePickerField
import com.tamayoclinic.otogyn.core.designsystem.ErrorView
import com.tamayoclinic.otogyn.core.designsystem.FormField
import com.tamayoclinic.otogyn.core.designsystem.FormPickerField
import com.tamayoclinic.otogyn.core.designsystem.OtoGynColors
import com.tamayoclinic.otogyn.core.designsystem.OtoGynFilterChip
import com.tamayoclinic.otogyn.core.designsystem.OtoGynTypography
import com.tamayoclinic.otogyn.core.designsystem.PickerDialog
import com.tamayoclinic.otogyn.core.designsystem.PrimaryButton
import com.tamayoclinic.otogyn.core.designsystem.ScreenTopBar
import com.tamayoclinic.otogyn.core.mvi.CollectEffects
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentMethod
import com.tamayoclinic.otogyn.features.finances.presentation.paymentDateDisplay
import com.tamayoclinic.otogyn.features.finances.presentation.paymentMethodLabel

@Composable
fun PaymentFormScreen(
    viewModel: PaymentFormViewModel,
    onSaved: () -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            PaymentFormEffect.Saved -> onSaved()
        }
    }

    MovementForm(
        title = if (state.isEditing) "Editar pago" else "Registrar pago",
        isBusy = state.isBusy,
        hasChanges = state.hasChanges,
        onBack = onBack,
    ) {
        Fields(state = state, onIntent = viewModel::onIntent)
    }

    if (state.isPatientPickerOpen) {
        PickerDialog(
            title = "Seleccionar paciente",
            searchLabel = "Buscar paciente por nombre",
            search = state.patientSearch,
            onSearchChange = { viewModel.onIntent(PaymentFormIntent.PatientSearchChanged(it)) },
            isLoading = state.isLoadingPatients,
            error = state.patientsError,
            emptyMessage = "No se encontraron pacientes con ese nombre.",
            options = state.patientOptions,
            optionKey = { it.id },
            optionLabel = { it.fullName },
            onOptionSelected = { viewModel.onIntent(PaymentFormIntent.PatientSelected(it)) },
            onRetry = { viewModel.onIntent(PaymentFormIntent.PatientPickerOpened) },
            onDismiss = { viewModel.onIntent(PaymentFormIntent.PatientPickerClosed) },
        )
    }
    if (state.isConfirmingDelete) {
        DeleteDialog(
            title = "¿Eliminar este pago?",
            onConfirm = { viewModel.onIntent(PaymentFormIntent.DeleteConfirmed) },
            onDismiss = { viewModel.onIntent(PaymentFormIntent.DeleteDismissed) },
        )
    }
}

/** The frame shared by the finance forms: top bar, discard confirmation and busy lock. */
@Composable
internal fun MovementForm(
    title: String,
    isBusy: Boolean,
    hasChanges: Boolean,
    onBack: () -> Unit,
    fields: @Composable () -> Unit,
) {
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    // While busy, leaving would hide whether the change was made.
    val leave = {
        when {
            isBusy -> Unit
            hasChanges -> confirmDiscard = true
            else -> onBack()
        }
    }
    BackHandler(enabled = hasChanges || isBusy) { leave() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        ScreenTopBar(
            title = title,
            icon = R.drawable.ic_close,
            iconContentDescription = "Cancelar",
            onIconClick = leave,
            isEnabled = !isBusy,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
        )
        fields()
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
internal fun DeleteButton(isDeleting: Boolean, enabled: Boolean, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = OtoGynColors.Error),
    ) {
        Text(text = if (isDeleting) "Eliminando..." else "Eliminar", style = OtoGynTypography.buttonLabel)
    }
}

@Composable
internal fun DeleteDialog(title: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text("No se puede deshacer.") },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Eliminar", color = OtoGynColors.Error) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun Fields(state: PaymentFormState, onIntent: (PaymentFormIntent) -> Unit) {
    val focusManager = LocalFocusManager.current
    val enabled = !state.isBusy
    val field = Modifier.fillMaxWidth()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FormField(
            label = "Concepto",
            value = state.concept,
            onValueChange = { onIntent(PaymentFormIntent.ConceptChanged(it)) },
            modifier = field,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        FormField(
            label = "Monto (S/)",
            value = state.amount,
            onValueChange = { onIntent(PaymentFormIntent.AmountChanged(it)) },
            modifier = field,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Decimal),
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = "Método", color = OtoGynColors.Text, style = OtoGynTypography.fieldLabel)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PaymentMethod.entries.forEach { method ->
                    OtoGynFilterChip(
                        label = paymentMethodLabel(method),
                        selected = state.method == method,
                        onClick = { onIntent(PaymentFormIntent.MethodSelected(method)) },
                        enabled = enabled,
                    )
                }
            }
        }
        DatePickerField(
            label = "Fecha de pago",
            date = state.date,
            value = paymentDateDisplay(state.date),
            enabled = enabled,
            onSelect = { onIntent(PaymentFormIntent.DateSelected(it)) },
        )
        Column {
            FormPickerField(
                label = "Paciente",
                value = state.patientName.ifEmpty { "Opcional" },
                isPlaceholder = state.patientName.isEmpty(),
                trailingIcon = R.drawable.ic_chevron_down,
                isEnabled = enabled,
                onClick = {
                    focusManager.clearFocus()
                    onIntent(PaymentFormIntent.PatientPickerOpened)
                },
                modifier = field,
            )
            if (state.patientId != null) {
                TextButton(
                    onClick = { onIntent(PaymentFormIntent.PatientCleared) },
                    enabled = enabled,
                    modifier = Modifier.heightIn(min = 44.dp),
                ) { Text("Quitar paciente") }
            }
        }
        FormField(
            label = "Notas",
            value = state.notes,
            onValueChange = { onIntent(PaymentFormIntent.NotesChanged(it)) },
            modifier = field,
            enabled = enabled,
            singleLine = false,
            placeholder = "Opcional",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        state.error?.let { ErrorView(message = it) }
        PrimaryButton(
            title = when {
                state.isSaving -> "Guardando..."
                state.isEditing -> "Guardar cambios"
                else -> "Guardar pago"
            },
            onClick = {
                focusManager.clearFocus()
                onIntent(PaymentFormIntent.Save)
            },
            isEnabled = enabled,
        )
        if (state.isEditing) {
            DeleteButton(
                isDeleting = state.isDeleting,
                enabled = enabled,
                onClick = {
                    focusManager.clearFocus()
                    onIntent(PaymentFormIntent.DeleteClicked)
                },
            )
        }
    }
}
