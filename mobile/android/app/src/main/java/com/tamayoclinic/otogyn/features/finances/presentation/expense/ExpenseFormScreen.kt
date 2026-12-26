package com.tamayoclinic.otogyn.features.finances.presentation.expense

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.tamayoclinic.otogyn.core.designsystem.PickerDialog
import com.tamayoclinic.otogyn.core.designsystem.PrimaryButton
import com.tamayoclinic.otogyn.core.mvi.CollectEffects
import com.tamayoclinic.otogyn.features.finances.presentation.payment.DeleteButton
import com.tamayoclinic.otogyn.features.finances.presentation.payment.DeleteDialog
import com.tamayoclinic.otogyn.features.finances.presentation.payment.MovementForm
import com.tamayoclinic.otogyn.features.finances.presentation.paymentDateDisplay

@Composable
fun ExpenseFormScreen(
    viewModel: ExpenseFormViewModel,
    onSaved: () -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            ExpenseFormEffect.Saved -> onSaved()
        }
    }

    MovementForm(
        title = if (state.isEditing) "Editar gasto" else "Registrar gasto",
        isBusy = state.isBusy,
        hasChanges = state.hasChanges,
        onBack = onBack,
    ) {
        Fields(state = state, onIntent = viewModel::onIntent)
    }

    if (state.isCategoryPickerOpen) {
        PickerDialog(
            title = "Seleccionar categoría",
            searchLabel = "Buscar categoría",
            search = state.categorySearch,
            onSearchChange = { viewModel.onIntent(ExpenseFormIntent.CategorySearchChanged(it)) },
            isLoading = state.isLoadingCategories,
            error = state.categoriesError,
            emptyMessage = "No se encontraron categorías.",
            options = state.categoryOptions,
            optionKey = { it.id },
            optionLabel = { it.name },
            onOptionSelected = { viewModel.onIntent(ExpenseFormIntent.CategorySelected(it)) },
            onRetry = { viewModel.onIntent(ExpenseFormIntent.CategoryPickerOpened) },
            onDismiss = { viewModel.onIntent(ExpenseFormIntent.CategoryPickerClosed) },
        )
    }
    if (state.isConfirmingDelete) {
        DeleteDialog(
            title = "¿Eliminar este gasto?",
            onConfirm = { viewModel.onIntent(ExpenseFormIntent.DeleteConfirmed) },
            onDismiss = { viewModel.onIntent(ExpenseFormIntent.DeleteDismissed) },
        )
    }
}

@Composable
private fun Fields(state: ExpenseFormState, onIntent: (ExpenseFormIntent) -> Unit) {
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
            label = "Descripción",
            value = state.description,
            onValueChange = { onIntent(ExpenseFormIntent.DescriptionChanged(it)) },
            modifier = field,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        FormPickerField(
            label = "Categoría",
            value = state.categoryName.ifEmpty { "Selecciona una categoría" },
            isPlaceholder = state.categoryName.isEmpty(),
            trailingIcon = R.drawable.ic_chevron_down,
            isEnabled = enabled,
            onClick = {
                focusManager.clearFocus()
                onIntent(ExpenseFormIntent.CategoryPickerOpened)
            },
            modifier = field,
        )
        FormField(
            label = "Monto (S/)",
            value = state.amount,
            onValueChange = { onIntent(ExpenseFormIntent.AmountChanged(it)) },
            modifier = field,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Decimal),
        )
        DatePickerField(
            label = "Fecha del gasto",
            date = state.date,
            value = paymentDateDisplay(state.date),
            enabled = enabled,
            onSelect = { onIntent(ExpenseFormIntent.DateSelected(it)) },
        )
        FormField(
            label = "Notas",
            value = state.notes,
            onValueChange = { onIntent(ExpenseFormIntent.NotesChanged(it)) },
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
                else -> "Guardar gasto"
            },
            onClick = {
                focusManager.clearFocus()
                onIntent(ExpenseFormIntent.Save)
            },
            isEnabled = enabled,
        )
        if (state.isEditing) {
            DeleteButton(
                isDeleting = state.isDeleting,
                enabled = enabled,
                onClick = {
                    focusManager.clearFocus()
                    onIntent(ExpenseFormIntent.DeleteClicked)
                },
            )
        }
    }
}
