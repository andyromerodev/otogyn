package com.tamayoclinic.otogyn.features.finances.data.mapper

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.finances.data.dto.ExpenseDto
import com.tamayoclinic.otogyn.features.finances.data.dto.FinanceSummaryDto
import com.tamayoclinic.otogyn.features.finances.data.dto.PaymentDto
import com.tamayoclinic.otogyn.features.finances.data.dto.PaymentRequestDto
import com.tamayoclinic.otogyn.features.finances.domain.model.FinanceSummary
import com.tamayoclinic.otogyn.features.finances.domain.model.MonthSummary
import com.tamayoclinic.otogyn.features.finances.domain.model.Movement
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentDraft
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentMethod
import java.time.Instant
import java.time.format.DateTimeParseException

fun FinanceSummaryDto.toDomain(): FinanceSummary = FinanceSummary(
    months = series.map { MonthSummary(it.monthKey, it.income, it.expenses, it.balance) },
)

fun PaymentDto.toDomain(): Movement.Payment = Movement.Payment(
    id = id,
    amount = amount,
    occurredAt = instantOf(paidAt),
    patientName = patientName?.takeIf { it.isNotBlank() },
    concept = concept,
    method = PaymentMethod.entries.firstOrNull { it.wireValue() == method },
)

fun ExpenseDto.toDomain(): Movement.Expense = Movement.Expense(
    id = id,
    amount = amount,
    occurredAt = instantOf(expenseDate),
    description = description,
)

/** The chosen day is sent as its Lima midnight, as the web does. */
fun PaymentDraft.toRequest(): PaymentRequestDto = PaymentRequestDto(
    concept = concept,
    amount = requireNotNull(amount),
    method = method.wireValue(),
    paidAt = "${paidOn}T05:00:00.000Z",
    patientId = patientId,
    notes = notes,
)

private fun PaymentMethod.wireValue(): String = when (this) {
    PaymentMethod.Cash -> "efectivo"
    PaymentMethod.Card -> "tarjeta"
    PaymentMethod.Transfer -> "transferencia"
}

private fun instantOf(value: String): Instant = try {
    Instant.parse(value)
} catch (_: DateTimeParseException) {
    throw AppError.Server
}
