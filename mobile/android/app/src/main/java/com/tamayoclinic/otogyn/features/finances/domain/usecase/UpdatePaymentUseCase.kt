package com.tamayoclinic.otogyn.features.finances.domain.usecase

import com.tamayoclinic.otogyn.features.finances.domain.model.Movement
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentDraft
import com.tamayoclinic.otogyn.features.finances.domain.repository.FinanceRepository
import java.time.Instant
import java.time.ZoneId

class UpdatePaymentUseCase(private val repository: FinanceRepository) {
    /** Validates like a new payment. An unchanged day is not sent, so the stored time survives. */
    suspend operator fun invoke(original: Movement.Payment, draft: PaymentDraft) {
        repository.updatePayment(
            id = original.id,
            draft = draft.validated(),
            includeDate = draft.paidOn != limaDay(original.occurredAt),
        )
    }
}

internal fun limaDay(instant: Instant): String = instant.atZone(ZoneId.of("America/Lima")).toLocalDate().toString()
