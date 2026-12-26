package com.tamayoclinic.otogyn.features.finances.domain.model

/** One calendar month in Lima time; [monthKey] is `yyyy-MM`. */
data class MonthSummary(
    val monthKey: String,
    val income: Double,
    val expenses: Double,
    val balance: Double,
)

/** Months in ascending order; the last one is the current month. */
data class FinanceSummary(val months: List<MonthSummary>)
