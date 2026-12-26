package com.tamayoclinic.otogyn.features.finances.domain.usecase

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentDraft
import com.tamayoclinic.otogyn.features.finances.domain.repository.FinanceRepository

private const val MAX_CONCEPT_LENGTH = 255
private const val MAX_NOTES_LENGTH = 2000
private const val MAX_AMOUNT = 99_999_999.99

class RegisterPaymentUseCase(private val repository: FinanceRepository) {
    /** Throws [AppError.Validation] without calling the server when a field is invalid. */
    suspend operator fun invoke(draft: PaymentDraft) {
        val concept = draft.concept.trim()
        val notes = draft.notes?.trim()?.takeIf { it.isNotEmpty() }
        val amount = draft.amount
        val problem = when {
            concept.isEmpty() -> "Ingresa el concepto."
            concept.length > MAX_CONCEPT_LENGTH -> "El concepto no puede superar 255 caracteres."
            amount == null || !amount.isFinite() || amount <= 0 -> "Ingresa un monto mayor a 0."
            amount > MAX_AMOUNT -> "El monto no puede superar 99,999,999.99."
            notes != null && notes.length > MAX_NOTES_LENGTH -> "Las notas no pueden superar 2000 caracteres."
            else -> null
        }
        if (problem != null) throw AppError.Validation(problem)
        repository.registerPayment(draft.copy(concept = concept, notes = notes))
    }
}
