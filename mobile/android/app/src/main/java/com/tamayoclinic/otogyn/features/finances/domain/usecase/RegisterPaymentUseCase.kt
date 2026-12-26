package com.tamayoclinic.otogyn.features.finances.domain.usecase

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentDraft
import com.tamayoclinic.otogyn.features.finances.domain.repository.FinanceRepository

private const val MAX_TEXT_LENGTH = 255
private const val MAX_NOTES_LENGTH = 2000
private const val MAX_AMOUNT = 99_999_999.99

class RegisterPaymentUseCase(private val repository: FinanceRepository) {
    /** Throws [AppError.Validation] without calling the server when a field is invalid. */
    suspend operator fun invoke(draft: PaymentDraft) {
        repository.registerPayment(draft.validated())
    }
}

/** The draft with its texts trimmed, or [AppError.Validation] for the first invalid field. */
internal fun PaymentDraft.validated(): PaymentDraft {
    val concept = concept.trim()
    val notes = cleanNotes(notes)
    reject(
        when {
            concept.isEmpty() -> "Ingresa el concepto."
            concept.length > MAX_TEXT_LENGTH -> "El concepto admite hasta 255 caracteres."
            else -> amountProblem(amount) ?: notesProblem(notes)
        },
    )
    return copy(concept = concept, notes = notes)
}

internal fun textTooLong(text: String): Boolean = text.length > MAX_TEXT_LENGTH

internal fun cleanNotes(notes: String?): String? = notes?.trim()?.takeIf { it.isNotEmpty() }

internal fun amountProblem(amount: Double?): String? = when {
    amount == null || !amount.isFinite() -> "Ingresa un monto válido."
    amount <= 0 -> "El monto debe ser mayor a cero."
    amount > MAX_AMOUNT -> "El monto no puede superar 99,999,999.99."
    else -> null
}

internal fun notesProblem(notes: String?): String? =
    "Las notas admiten hasta 2000 caracteres.".takeIf { notes != null && notes.length > MAX_NOTES_LENGTH }

internal fun reject(problem: String?) {
    if (problem != null) throw AppError.Validation(problem)
}
