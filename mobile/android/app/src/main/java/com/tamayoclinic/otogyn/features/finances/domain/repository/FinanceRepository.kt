package com.tamayoclinic.otogyn.features.finances.domain.repository

import com.tamayoclinic.otogyn.features.finances.domain.model.FinanceSummary
import com.tamayoclinic.otogyn.features.finances.domain.model.Movement
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentDraft

interface FinanceRepository {
    suspend fun summary(): FinanceSummary

    /** Every payment between the two ISO instants, both included. */
    suspend fun payments(from: String, to: String): List<Movement.Payment>

    /** Every expense between the two ISO instants, both included. */
    suspend fun expenses(from: String, to: String): List<Movement.Expense>

    suspend fun registerPayment(draft: PaymentDraft)
}
