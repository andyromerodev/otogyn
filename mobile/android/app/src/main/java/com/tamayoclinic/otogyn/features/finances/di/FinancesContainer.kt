package com.tamayoclinic.otogyn.features.finances.di

import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ListPatientOptionsUseCase
import com.tamayoclinic.otogyn.features.finances.data.remote.FinanceRemoteDataSourceImpl
import com.tamayoclinic.otogyn.features.finances.data.repository.FinanceRepositoryImpl
import com.tamayoclinic.otogyn.features.finances.domain.model.Movement
import com.tamayoclinic.otogyn.features.finances.domain.repository.FinanceRepository
import com.tamayoclinic.otogyn.features.finances.domain.usecase.DeleteExpenseUseCase
import com.tamayoclinic.otogyn.features.finances.domain.usecase.DeletePaymentUseCase
import com.tamayoclinic.otogyn.features.finances.domain.usecase.GetFinanceSummaryUseCase
import com.tamayoclinic.otogyn.features.finances.domain.usecase.GetMonthMovementsUseCase
import com.tamayoclinic.otogyn.features.finances.domain.usecase.ListExpenseCategoriesUseCase
import com.tamayoclinic.otogyn.features.finances.domain.usecase.RegisterExpenseUseCase
import com.tamayoclinic.otogyn.features.finances.domain.usecase.RegisterPaymentUseCase
import com.tamayoclinic.otogyn.features.finances.domain.usecase.UpdateExpenseUseCase
import com.tamayoclinic.otogyn.features.finances.domain.usecase.UpdatePaymentUseCase
import com.tamayoclinic.otogyn.features.finances.presentation.expense.ExpenseFormViewModel
import com.tamayoclinic.otogyn.features.finances.presentation.overview.FinanceOverviewViewModel
import com.tamayoclinic.otogyn.features.finances.presentation.payment.PaymentFormViewModel

class FinancesContainer(apiClient: ApiClient, private val listPatientOptions: ListPatientOptionsUseCase) {
    private val repository: FinanceRepository =
        FinanceRepositoryImpl(FinanceRemoteDataSourceImpl(apiClient))

    val getFinanceSummary = GetFinanceSummaryUseCase(repository)
    val getMonthMovements = GetMonthMovementsUseCase(repository)
    val registerPayment = RegisterPaymentUseCase(repository)
    val registerExpense = RegisterExpenseUseCase(repository)
    val updatePayment = UpdatePaymentUseCase(repository)
    val deletePayment = DeletePaymentUseCase(repository)
    val updateExpense = UpdateExpenseUseCase(repository)
    val deleteExpense = DeleteExpenseUseCase(repository)
    val listExpenseCategories = ListExpenseCategoriesUseCase(repository)

    fun financeOverviewViewModel(): FinanceOverviewViewModel =
        FinanceOverviewViewModel(getFinanceSummary, getMonthMovements)

    /** Without [original] the form registers a new payment. */
    fun paymentFormViewModel(original: Movement.Payment? = null): PaymentFormViewModel = PaymentFormViewModel(
        registerPayment = registerPayment,
        updatePayment = updatePayment,
        deletePayment = deletePayment,
        listPatientOptions = listPatientOptions,
        original = original,
    )

    /** Without [original] the form registers a new expense. */
    fun expenseFormViewModel(original: Movement.Expense? = null): ExpenseFormViewModel = ExpenseFormViewModel(
        registerExpense = registerExpense,
        updateExpense = updateExpense,
        deleteExpense = deleteExpense,
        listCategories = listExpenseCategories,
        original = original,
    )
}
