package com.tamayoclinic.otogyn.features.finances.domain.usecase

import com.tamayoclinic.otogyn.features.finances.domain.model.FinanceSummary
import com.tamayoclinic.otogyn.features.finances.domain.repository.FinanceRepository

class GetFinanceSummaryUseCase(private val repository: FinanceRepository) {
    suspend operator fun invoke(): FinanceSummary = repository.summary()
}
