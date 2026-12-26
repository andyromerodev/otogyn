package com.tamayoclinic.otogyn.features.finances.di

import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ListPatientOptionsUseCase
import com.tamayoclinic.otogyn.features.finances.data.remote.FinanceRemoteDataSourceImpl
import com.tamayoclinic.otogyn.features.finances.data.repository.FinanceRepositoryImpl
import com.tamayoclinic.otogyn.features.finances.domain.repository.FinanceRepository
import com.tamayoclinic.otogyn.features.finances.domain.usecase.GetFinanceSummaryUseCase
import com.tamayoclinic.otogyn.features.finances.domain.usecase.GetMonthMovementsUseCase
import com.tamayoclinic.otogyn.features.finances.domain.usecase.RegisterPaymentUseCase
import com.tamayoclinic.otogyn.features.finances.presentation.overview.FinanceOverviewViewModel
import com.tamayoclinic.otogyn.features.finances.presentation.payment.PaymentFormViewModel

class FinancesContainer(apiClient: ApiClient, private val listPatientOptions: ListPatientOptionsUseCase) {
    private val repository: FinanceRepository =
        FinanceRepositoryImpl(FinanceRemoteDataSourceImpl(apiClient))

    val getFinanceSummary = GetFinanceSummaryUseCase(repository)
    val getMonthMovements = GetMonthMovementsUseCase(repository)
    val registerPayment = RegisterPaymentUseCase(repository)

    fun financeOverviewViewModel(): FinanceOverviewViewModel =
        FinanceOverviewViewModel(getFinanceSummary, getMonthMovements)

    fun paymentFormViewModel(): PaymentFormViewModel =
        PaymentFormViewModel(registerPayment, listPatientOptions)
}
