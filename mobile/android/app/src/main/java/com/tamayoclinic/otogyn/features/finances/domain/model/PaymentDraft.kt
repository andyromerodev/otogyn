package com.tamayoclinic.otogyn.features.finances.domain.model

data class PaymentDraft(
    val concept: String,
    /** Null when what was typed is not an amount. */
    val amount: Double?,
    val method: PaymentMethod,
    /** Lima `yyyy-MM-dd` day of the payment. */
    val paidOn: String,
    val patientId: String?,
    val notes: String?,
)
