package com.tamayoclinic.otogyn.features.finances.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class FinanceSummaryDto(val series: List<MonthSummaryDto>)

@Serializable
data class MonthSummaryDto(
    val monthKey: String,
    val income: Double,
    val expenses: Double,
    val balance: Double,
)

@Serializable
data class PaymentPageDto(val items: List<PaymentDto>, val totalPages: Int)

@Serializable
data class PaymentDto(
    val id: String,
    val patientName: String? = null,
    val amount: Double,
    val method: String,
    val concept: String,
    val paidAt: String,
)

@Serializable
data class ExpensePageDto(val items: List<ExpenseDto>, val totalPages: Int)

@Serializable
data class ExpenseDto(
    val id: String,
    val amount: Double,
    val description: String,
    val expenseDate: String,
)

/** Null fields are left out of the body. */
@Serializable
data class PaymentRequestDto(
    val concept: String,
    val amount: Double,
    val method: String,
    val paidAt: String,
    val patientId: String? = null,
    val notes: String? = null,
)
