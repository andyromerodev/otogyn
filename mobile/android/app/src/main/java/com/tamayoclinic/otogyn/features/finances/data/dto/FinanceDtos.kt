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
    val patientId: String? = null,
    val notes: String? = null,
)

@Serializable
data class ExpensePageDto(val items: List<ExpenseDto>, val totalPages: Int)

@Serializable
data class ExpenseDto(
    val id: String,
    val amount: Double,
    val description: String,
    val expenseDate: String,
    val categoryId: String? = null,
    val categoryName: String? = null,
    val notes: String? = null,
)

@Serializable
data class ExpenseCategoryDto(val id: String, val name: String, val isActive: Boolean)

/** Fields without a default are sent even when null, which clears them; the others are left out. */
@Serializable
data class PaymentUpdateDto(
    val concept: String,
    val amount: Double,
    val method: String,
    val patientId: String?,
    val notes: String?,
    val paidAt: String? = null,
)

@Serializable
data class ExpenseUpdateDto(
    val description: String,
    val amount: Double,
    val notes: String?,
    val categoryId: String? = null,
    val expenseDate: String? = null,
)

/** Null notes are left out of the body. */
@Serializable
data class ExpenseRequestDto(
    val categoryId: String,
    val amount: Double,
    val description: String,
    val expenseDate: String,
    val notes: String? = null,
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
