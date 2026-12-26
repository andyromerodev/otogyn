package com.tamayoclinic.otogyn.features.finances.presentation

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.finances.FakeFinanceRepository
import com.tamayoclinic.otogyn.features.finances.domain.model.ExpenseCategory
import com.tamayoclinic.otogyn.features.finances.domain.model.ExpenseDraft
import com.tamayoclinic.otogyn.features.finances.domain.model.Movement
import com.tamayoclinic.otogyn.features.finances.domain.usecase.DeleteExpenseUseCase
import com.tamayoclinic.otogyn.features.finances.domain.usecase.ListExpenseCategoriesUseCase
import com.tamayoclinic.otogyn.features.finances.domain.usecase.RegisterExpenseUseCase
import com.tamayoclinic.otogyn.features.finances.domain.usecase.UpdateExpenseUseCase
import com.tamayoclinic.otogyn.features.finances.presentation.expense.ExpenseFormEffect
import com.tamayoclinic.otogyn.features.finances.presentation.expense.ExpenseFormIntent
import com.tamayoclinic.otogyn.features.finances.presentation.expense.ExpenseFormViewModel
import com.tamayoclinic.otogyn.features.finances.testExpense
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExpenseFormViewModelTest {
    private val repository = FakeFinanceRepository()
    private val original = testExpense().copy(categoryId = "c1", categoryName = "Alquiler", notes = "Antes")

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun creating() = viewModel(null)

    private fun viewModel(edited: Movement.Expense? = original) = ExpenseFormViewModel(
        original = edited,
        initialDate = "2026-12-26",
        registerExpense = RegisterExpenseUseCase(repository),
        updateExpense = UpdateExpenseUseCase(repository),
        deleteExpense = DeleteExpenseUseCase(repository),
        listCategories = ListExpenseCategoriesUseCase(repository),
    )

    private fun ExpenseFormViewModel.fill() {
        onIntent(ExpenseFormIntent.DescriptionChanged("Luz"))
        onIntent(ExpenseFormIntent.CategorySelected(ExpenseCategory("c2", "Insumos", true)))
        onIntent(ExpenseFormIntent.AmountChanged("90,50"))
    }

    @Test
    fun create_startsEmptyOnTodayWithoutChanges() {
        val state = creating().state.value

        assertFalse(state.isEditing)
        assertEquals("", state.description)
        assertEquals("", state.amount)
        assertNull(state.categoryId)
        assertEquals("2026-12-26", state.date)
        assertFalse(state.hasChanges)
    }

    @Test
    fun create_registersOnceAndLeaves() = runTest {
        val gate = CompletableDeferred<Unit>()
        repository.onRegisterExpense = { gate.await() }
        val viewModel = creating()
        viewModel.fill()
        assertTrue(viewModel.state.value.hasChanges)

        viewModel.onIntent(ExpenseFormIntent.Save)
        viewModel.onIntent(ExpenseFormIntent.Save)

        assertTrue(viewModel.state.value.isBusy)
        assertEquals(listOf(ExpenseDraft("Luz", 90.5, "c2", "2026-12-26", null)), repository.registeredExpenses)
        assertTrue(repository.expenseUpdates.isEmpty())
        gate.complete(Unit)
        assertEquals(ExpenseFormEffect.Saved, withTimeoutOrNull(100) { viewModel.effects.first() })
    }

    @Test
    fun create_keepsTheFormOpenOnErrors() {
        val viewModel = creating()
        viewModel.onIntent(ExpenseFormIntent.DescriptionChanged("Luz"))
        viewModel.onIntent(ExpenseFormIntent.Save)
        assertEquals("Selecciona una categoría.", viewModel.state.value.error)

        viewModel.fill()
        repository.onRegisterExpense = { throw AppError.Validation("Categoría inactiva.") }
        viewModel.onIntent(ExpenseFormIntent.Save)

        assertEquals("Categoría inactiva.", viewModel.state.value.error)
        assertEquals("Luz", viewModel.state.value.description)
        assertFalse(viewModel.state.value.isBusy)
    }

    @Test
    fun create_cannotDelete() {
        val viewModel = creating()

        viewModel.onIntent(ExpenseFormIntent.DeleteClicked)
        viewModel.onIntent(ExpenseFormIntent.DeleteConfirmed)

        assertFalse(viewModel.state.value.isConfirmingDelete)
        assertFalse(viewModel.state.value.isBusy)
        assertTrue(repository.deletedExpenses.isEmpty())
    }

    @Test
    fun startsPrefilledWithoutChanges() {
        val state = viewModel().state.value

        assertTrue(state.isEditing)
        assertEquals("Alquiler", state.description)
        assertEquals("900.00", state.amount)
        assertEquals("c1", state.categoryId)
        assertEquals("Alquiler", state.categoryName)
        assertEquals("2026-12-01", state.date)
        assertEquals("Antes", state.notes)
        assertFalse(state.hasChanges)
    }

    @Test
    fun save_omitsTheUnchangedCategoryAndClearsNotes() = runTest {
        val viewModel = viewModel()
        viewModel.onIntent(ExpenseFormIntent.AmountChanged("90,50"))
        viewModel.onIntent(ExpenseFormIntent.NotesChanged("  "))

        viewModel.onIntent(ExpenseFormIntent.Save)

        val update = repository.expenseUpdates.single()
        assertEquals("e1", update.id)
        assertEquals(ExpenseDraft("Alquiler", 90.5, null, "2026-12-01", null), update.draft)
        assertFalse(update.includeDate)
        assertEquals(ExpenseFormEffect.Saved, withTimeoutOrNull(100) { viewModel.effects.first() })
    }

    @Test
    fun save_sendsAChangedCategoryAndDate() {
        val viewModel = viewModel()
        viewModel.onIntent(ExpenseFormIntent.CategorySelected(ExpenseCategory("c2", "Insumos", true)))
        viewModel.onIntent(ExpenseFormIntent.DateSelected("2026-11-30"))
        assertTrue(viewModel.state.value.hasChanges)

        viewModel.onIntent(ExpenseFormIntent.Save)

        val update = repository.expenseUpdates.single()
        assertEquals("c2", update.draft.categoryId)
        assertTrue(update.includeDate)
    }

    @Test
    fun save_showsValidationAndServerMessages() {
        val viewModel = viewModel()
        viewModel.onIntent(ExpenseFormIntent.DescriptionChanged(" "))
        viewModel.onIntent(ExpenseFormIntent.Save)
        assertEquals("Ingresa la descripción.", viewModel.state.value.error)
        assertTrue(repository.expenseUpdates.isEmpty())

        viewModel.onIntent(ExpenseFormIntent.DescriptionChanged("Luz"))
        repository.onUpdate = { throw AppError.Validation("Gasto no encontrado.") }
        viewModel.onIntent(ExpenseFormIntent.Save)

        assertEquals("Gasto no encontrado.", viewModel.state.value.error)
        assertFalse(viewModel.state.value.isBusy)
    }

    @Test
    fun categoryPicker_loadsFiltersAndRetries() {
        repository.onCategories = { throw AppError.Network }
        val viewModel = viewModel()

        viewModel.onIntent(ExpenseFormIntent.CategoryPickerOpened)
        assertEquals(FINANCE_OFFLINE_ERROR, viewModel.state.value.categoriesError)

        repository.onCategories = {
            listOf(ExpenseCategory("c1", "Alquiler", true), ExpenseCategory("c2", "Insumos", true))
        }
        viewModel.onIntent(ExpenseFormIntent.CategoryPickerOpened)
        assertNull(viewModel.state.value.categoriesError)
        viewModel.onIntent(ExpenseFormIntent.CategorySearchChanged("insu"))
        assertEquals(listOf("c2"), viewModel.state.value.categoryOptions.map { it.id })
        viewModel.onIntent(ExpenseFormIntent.CategoryPickerClosed)
        assertFalse(viewModel.state.value.isCategoryPickerOpen)
    }

    @Test
    fun delete_asksFirstThenDeletesOnce() = runTest {
        val gate = CompletableDeferred<Unit>()
        repository.onDelete = { gate.await() }
        val viewModel = viewModel()

        viewModel.onIntent(ExpenseFormIntent.DeleteClicked)
        assertTrue(viewModel.state.value.isConfirmingDelete)
        viewModel.onIntent(ExpenseFormIntent.DeleteDismissed)
        assertFalse(viewModel.state.value.isConfirmingDelete)
        assertTrue(repository.deletedExpenses.isEmpty())

        viewModel.onIntent(ExpenseFormIntent.DeleteClicked)
        viewModel.onIntent(ExpenseFormIntent.DeleteConfirmed)
        viewModel.onIntent(ExpenseFormIntent.DeleteConfirmed)

        assertTrue(viewModel.state.value.isBusy)
        assertEquals(listOf("e1"), repository.deletedExpenses)
        gate.complete(Unit)
        assertEquals(ExpenseFormEffect.Saved, withTimeoutOrNull(100) { viewModel.effects.first() })
    }
}
