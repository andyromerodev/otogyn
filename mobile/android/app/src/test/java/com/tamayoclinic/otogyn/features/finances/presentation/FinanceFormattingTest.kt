package com.tamayoclinic.otogyn.features.finances.presentation

import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentMethod
import com.tamayoclinic.otogyn.features.finances.testExpense
import com.tamayoclinic.otogyn.features.finances.testPayment
import java.time.Instant
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FinanceFormattingTest {
    @Test
    fun moneyIgnoresTheDeviceLocale() {
        val previous = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("es-ES"))
        try {
            assertEquals("S/ 1,234.50", formatMoney(1234.5))
            assertEquals("S/ 0.00", formatMoney(0.0))
            assertEquals("- S/ 1,000,000.01", formatMoney(-1_000_000.01))
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun monthNamesAreSpanish() {
        assertEquals("Diciembre", monthName("2026-12"))
        assertEquals("Enero", monthName("2027-01"))
    }

    @Test
    fun deltaComparesWithThePreviousMonth() {
        assertEquals("+ S/ 410.00 vs noviembre", balanceDelta(3530.0, 3120.0, "2026-11"))
        assertEquals("- S/ 20.50 vs octubre", balanceDelta(100.0, 120.5, "2026-10"))
        assertEquals("+ S/ 0.00 vs octubre", balanceDelta(5.0, 5.0, "2026-10"))
    }

    @Test
    fun paymentRowWithPatient() {
        val row = testPayment()

        assertEquals("Paciente Ficticio", movementTitle(row))
        assertEquals("Consulta · Efectivo", movementSubtitle(row))
        assertEquals("+ S/ 150.00", movementAmount(row))
    }

    @Test
    fun paymentRowWithoutPatientUsesTheLimaDay() {
        // 03:00 UTC is still the previous day in Lima.
        val row = testPayment(at = "2026-12-02T03:00:00.000Z", patientName = null)

        assertEquals("Consulta", movementTitle(row))
        assertEquals("Efectivo · 1 dic", movementSubtitle(row))
    }

    @Test
    fun expenseRow() {
        val row = testExpense()

        assertEquals("Alquiler", movementTitle(row))
        assertEquals("Gasto · 1 dic", movementSubtitle(row))
        assertEquals("- S/ 900.00", movementAmount(row))
    }

    @Test
    fun methodLabels() {
        assertEquals(
            listOf("Efectivo", "Tarjeta", "Transferencia"),
            PaymentMethod.entries.map(::paymentMethodLabel),
        )
    }

    @Test
    fun amountAcceptsCommaOrPointWithUpToTwoDecimals() {
        assertEquals(12.5, parsePaymentAmount(" 12,5 "))
        assertEquals(12.05, parsePaymentAmount("12.05"))
        assertEquals(150.0, parsePaymentAmount("150"))
        assertNull(parsePaymentAmount("1,234.50"))
        assertNull(parsePaymentAmount("1,500"))
        assertNull(parsePaymentAmount("-3"))
        assertNull(parsePaymentAmount("abc"))
        assertNull(parsePaymentAmount(""))
    }

    @Test
    fun todayIsTheLimaDay() {
        assertEquals("2026-12-31", limaPaymentDate(Instant.parse("2027-01-01T04:59:00Z")))
        assertEquals("01/12/2026", paymentDateDisplay("2026-12-01"))
    }
}
