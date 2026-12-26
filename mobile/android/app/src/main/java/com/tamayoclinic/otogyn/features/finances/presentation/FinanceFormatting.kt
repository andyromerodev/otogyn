package com.tamayoclinic.otogyn.features.finances.presentation

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.finances.domain.model.Movement
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentMethod
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

internal const val FINANCE_OFFLINE_ERROR = "No se pudo conectar. Revisa tu conexión e inténtalo de nuevo."
internal const val FINANCE_SERVER_ERROR = "Ocurrió un error. Inténtalo de nuevo."

private val LIMA_ZONE: ZoneId = ZoneId.of("America/Lima")
private val DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US)
private val AMOUNT_INPUT = Regex("""\d+([.,]\d{1,2})?""")
private val MONTH_NAMES = listOf(
    "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre",
)

/** "S/ 1,234.50" whatever the device locale is. */
internal fun formatMoney(amount: Double): String {
    val value = BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP)
    val digits = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US)).format(value.abs())
    return if (value.signum() < 0) "- S/ $digits" else "S/ $digits"
}

private fun signedMoney(amount: Double): String =
    formatMoney(amount).let { if (it.startsWith("-")) it else "+ $it" }

/** The Spanish name of the month of a `yyyy-MM` key. */
internal fun monthName(monthKey: String): String =
    monthKey.substringAfter('-').toIntOrNull()?.let { MONTH_NAMES.getOrNull(it - 1) } ?: monthKey

internal fun balanceDelta(balance: Double, previousBalance: Double, previousMonthKey: String): String {
    val difference = BigDecimal.valueOf(balance) - BigDecimal.valueOf(previousBalance)
    return "${signedMoney(difference.toDouble())} vs ${monthName(previousMonthKey).lowercase(Locale.ROOT)}"
}

internal fun paymentMethodLabel(method: PaymentMethod): String = when (method) {
    PaymentMethod.Cash -> "Efectivo"
    PaymentMethod.Card -> "Tarjeta"
    PaymentMethod.Transfer -> "Transferencia"
}

/** "1 dic", in Lima time. */
private fun dayLabel(instant: Instant): String {
    val date = instant.atZone(LIMA_ZONE)
    return "${date.dayOfMonth} ${MONTH_NAMES[date.monthValue - 1].take(3).lowercase(Locale.ROOT)}"
}

internal fun movementTitle(movement: Movement): String = when (movement) {
    is Movement.Payment -> movement.patientName ?: movement.concept
    is Movement.Expense -> movement.description
}

internal fun movementSubtitle(movement: Movement): String = when (movement) {
    is Movement.Payment -> listOfNotNull(
        movement.concept.takeIf { movement.patientName != null },
        movement.method?.let(::paymentMethodLabel),
        dayLabel(movement.occurredAt).takeIf { movement.patientName == null },
    ).joinToString(" · ")
    is Movement.Expense -> "Gasto · ${dayLabel(movement.occurredAt)}"
}

internal fun movementAmount(movement: Movement): String = when (movement) {
    is Movement.Payment -> "+ ${formatMoney(movement.amount)}"
    is Movement.Expense -> "- ${formatMoney(movement.amount)}"
}

/** Accepts "," or "." as the decimal mark; thousands separators would be ambiguous. */
internal fun parsePaymentAmount(text: String): Double? {
    val trimmed = text.trim()
    return if (AMOUNT_INPUT.matches(trimmed)) trimmed.replace(',', '.').toDouble() else null
}

/** A stored amount as the amount field takes it: "1234.50". */
internal fun amountInput(amount: Double): String =
    BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP).toPlainString()

/** The Lima `yyyy-MM-dd` day of [now]. */
internal fun limaPaymentDate(now: Instant = Instant.now()): String = now.atZone(LIMA_ZONE).toLocalDate().toString()

internal fun paymentDateDisplay(date: String): String = try {
    LocalDate.parse(date).format(DATE_FORMAT)
} catch (_: DateTimeParseException) {
    date
}

internal fun financeErrorMessage(error: Exception): String = when (error) {
    is AppError.Validation -> error.message
    AppError.Network -> FINANCE_OFFLINE_ERROR
    else -> FINANCE_SERVER_ERROR
}
