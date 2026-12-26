package com.tamayoclinic.otogyn.features.finances.domain.model

import java.time.Instant

sealed interface Movement {
    val id: String
    val amount: Double
    val occurredAt: Instant

    data class Payment(
        override val id: String,
        override val amount: Double,
        override val occurredAt: Instant,
        val patientName: String?,
        val concept: String,
        /** Null for a method this version does not know. */
        val method: PaymentMethod?,
        val patientId: String? = null,
        val notes: String? = null,
    ) : Movement

    data class Expense(
        override val id: String,
        override val amount: Double,
        override val occurredAt: Instant,
        val description: String,
        val categoryId: String? = null,
        val categoryName: String? = null,
        val notes: String? = null,
    ) : Movement
}
