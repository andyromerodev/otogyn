package com.tamayoclinic.otogyn.features.finances.presentation.expense

import androidx.lifecycle.viewModelScope
import com.tamayoclinic.otogyn.core.mvi.MviViewModel
import com.tamayoclinic.otogyn.features.finances.domain.model.ExpenseDraft
import com.tamayoclinic.otogyn.features.finances.domain.model.Movement
import com.tamayoclinic.otogyn.features.finances.domain.usecase.DeleteExpenseUseCase
import com.tamayoclinic.otogyn.features.finances.domain.usecase.ListExpenseCategoriesUseCase
import com.tamayoclinic.otogyn.features.finances.domain.usecase.RegisterExpenseUseCase
import com.tamayoclinic.otogyn.features.finances.domain.usecase.UpdateExpenseUseCase
import com.tamayoclinic.otogyn.features.finances.presentation.amountInput
import com.tamayoclinic.otogyn.features.finances.presentation.financeErrorMessage
import com.tamayoclinic.otogyn.features.finances.presentation.limaPaymentDate
import com.tamayoclinic.otogyn.features.finances.presentation.parsePaymentAmount
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/** Registers a new expense, or edits [original] when there is one. */
class ExpenseFormViewModel(
    private val registerExpense: RegisterExpenseUseCase,
    private val updateExpense: UpdateExpenseUseCase,
    private val deleteExpense: DeleteExpenseUseCase,
    private val listCategories: ListExpenseCategoriesUseCase,
    initialDate: String = limaPaymentDate(),
    private val original: Movement.Expense? = null,
) : MviViewModel<ExpenseFormState, ExpenseFormIntent, ExpenseFormEffect>(openedForm(original, initialDate)) {
    private val opened = openedForm(original, initialDate)
    private var categoriesJob: Job? = null

    override fun onIntent(intent: ExpenseFormIntent) {
        when (intent) {
            is ExpenseFormIntent.DescriptionChanged -> edit { copy(description = intent.value) }
            is ExpenseFormIntent.AmountChanged -> edit { copy(amount = intent.value) }
            is ExpenseFormIntent.DateSelected -> edit { copy(date = intent.value) }
            is ExpenseFormIntent.NotesChanged -> edit { copy(notes = intent.value) }
            ExpenseFormIntent.CategoryPickerOpened -> openCategoryPicker()
            ExpenseFormIntent.CategoryPickerClosed -> closeCategoryPicker()
            is ExpenseFormIntent.CategorySearchChanged -> setState { copy(categorySearch = intent.value) }
            is ExpenseFormIntent.CategorySelected -> {
                closeCategoryPicker()
                edit { copy(categoryId = intent.category.id, categoryName = intent.category.name) }
            }
            ExpenseFormIntent.Save -> save()
            ExpenseFormIntent.DeleteClicked -> {
                if (original != null && !state.value.isBusy) setState { copy(isConfirmingDelete = true) }
            }
            ExpenseFormIntent.DeleteDismissed -> setState { copy(isConfirmingDelete = false) }
            ExpenseFormIntent.DeleteConfirmed -> delete()
        }
    }

    private fun edit(change: ExpenseFormState.() -> ExpenseFormState) {
        // The saved values must be the ones on screen.
        if (state.value.isBusy) return
        setState {
            val changed = change()
            changed.copy(
                hasChanges = changed.description != opened.description ||
                    changed.categoryId != opened.categoryId ||
                    changed.amount != opened.amount ||
                    changed.date != opened.date ||
                    changed.notes != opened.notes,
            )
        }
    }

    private fun openCategoryPicker() {
        setState {
            copy(isCategoryPickerOpen = true, categorySearch = "", isLoadingCategories = true, categoriesError = null)
        }
        categoriesJob?.cancel()
        categoriesJob = viewModelScope.launch {
            try {
                val categories = listCategories()
                ensureActive()
                setState { copy(categories = categories, isLoadingCategories = false) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                ensureActive()
                setState { copy(isLoadingCategories = false, categoriesError = financeErrorMessage(error)) }
            }
        }
    }

    private fun closeCategoryPicker() {
        categoriesJob?.cancel()
        setState { copy(isCategoryPickerOpen = false, isLoadingCategories = false, categoriesError = null) }
    }

    private fun save() {
        val current = state.value
        if (current.isBusy) return
        setState { copy(isSaving = true, error = null) }
        val draft = ExpenseDraft(
            description = current.description,
            amount = parsePaymentAmount(current.amount),
            categoryId = current.categoryId,
            spentOn = current.date,
            notes = current.notes,
        )
        viewModelScope.launch {
            submit { if (original == null) registerExpense(draft) else updateExpense(original, draft) }
        }
    }

    private fun delete() {
        val id = original?.id ?: return
        if (state.value.isBusy) return
        setState { copy(isConfirmingDelete = false, isDeleting = true, error = null) }
        viewModelScope.launch { submit { deleteExpense(id) } }
    }

    private suspend fun submit(request: suspend () -> Unit) {
        try {
            request()
            // Stays busy: the screen is leaving and a second tap must not send again.
            sendEffect(ExpenseFormEffect.Saved)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            setState { copy(isSaving = false, isDeleting = false, error = financeErrorMessage(error)) }
        }
    }
}

private fun openedForm(original: Movement.Expense?, today: String): ExpenseFormState =
    if (original == null) {
        ExpenseFormState(date = today)
    } else {
        ExpenseFormState(
            description = original.description,
            categoryId = original.categoryId,
            categoryName = original.categoryName.orEmpty(),
            amount = amountInput(original.amount),
            date = limaPaymentDate(original.occurredAt),
            notes = original.notes.orEmpty(),
            isEditing = true,
        )
    }
