package com.tamayoclinic.otogyn.features.finances.presentation.expense

import com.tamayoclinic.otogyn.features.finances.domain.model.ExpenseCategory

data class ExpenseFormState(
    val description: String = "",
    val categoryId: String? = null,
    val categoryName: String = "",
    val amount: String = "",
    /** Lima `yyyy-MM-dd` day of the expense. */
    val date: String = "",
    val notes: String = "",
    /** True when the form holds a stored expense. */
    val isEditing: Boolean = false,
    val isCategoryPickerOpen: Boolean = false,
    val categorySearch: String = "",
    val categories: List<ExpenseCategory> = emptyList(),
    val isLoadingCategories: Boolean = false,
    val categoriesError: String? = null,
    val isSaving: Boolean = false,
    val isConfirmingDelete: Boolean = false,
    val isDeleting: Boolean = false,
    val error: String? = null,
    /** True when a field differs from the form as opened, so leaving must be confirmed. */
    val hasChanges: Boolean = false,
) {
    val isBusy: Boolean get() = isSaving || isDeleting

    val categoryOptions: List<ExpenseCategory>
        get() = categories.filter { it.name.contains(categorySearch.trim(), ignoreCase = true) }
}

sealed interface ExpenseFormIntent {
    data class DescriptionChanged(val value: String) : ExpenseFormIntent

    data class AmountChanged(val value: String) : ExpenseFormIntent

    data class DateSelected(val value: String) : ExpenseFormIntent

    data class NotesChanged(val value: String) : ExpenseFormIntent

    /** Also the retry: it loads the categories again. */
    data object CategoryPickerOpened : ExpenseFormIntent

    data object CategoryPickerClosed : ExpenseFormIntent

    data class CategorySearchChanged(val value: String) : ExpenseFormIntent

    data class CategorySelected(val category: ExpenseCategory) : ExpenseFormIntent

    data object Save : ExpenseFormIntent

    data object DeleteClicked : ExpenseFormIntent

    data object DeleteDismissed : ExpenseFormIntent

    data object DeleteConfirmed : ExpenseFormIntent
}

sealed interface ExpenseFormEffect {
    /** The expense was saved or deleted. */
    data object Saved : ExpenseFormEffect
}
