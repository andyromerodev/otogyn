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
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    // While saving, leaving would hide whether the payment was saved.
    val leave = {
        when {
            state.isSaving -> Unit
            state.hasChanges -> confirmDiscard = true
            else -> onBack()
        }
    }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            PaymentFormEffect.Saved -> onSaved()
        }
    }
    BackHandler(enabled = state.hasChanges || state.isSaving) { leave() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        ScreenTopBar(
            title = "Registrar pago",
            icon = R.drawable.ic_close,
            iconContentDescription = "Cancelar",
            onIconClick = leave,
            isEnabled = !state.isSaving,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
        )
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
private fun Fields(state: PaymentFormState, onIntent: (PaymentFormIntent) -> Unit) {
    val focusManager = LocalFocusManager.current
    val enabled = !state.isSaving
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
            title = if (state.isSaving) "Guardando..." else "Guardar pago",
            onClick = {
                focusManager.clearFocus()
                onIntent(PaymentFormIntent.Save)
            },
            isEnabled = enabled,
        )
    }
}
