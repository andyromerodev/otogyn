package com.tamayoclinic.otogyn.features.finances.data

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.finances.data.dto.ExpenseDto
import com.tamayoclinic.otogyn.features.finances.data.dto.PaymentDto
import com.tamayoclinic.otogyn.features.finances.data.mapper.toDomain
import com.tamayoclinic.otogyn.features.finances.data.mapper.toRequest
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentDraft
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentMethod
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class FinanceMapperTest {
    private val payment = PaymentDto(
        id = "p1",
        patientName = null,
        amount = 150.0,
        method = "transferencia",
        concept = "Consulta",
        paidAt = "2026-12-01T05:00:00.000Z",
    )

    @Test
    fun mapsPaymentsAndExpenses() {
        val mapped = payment.toDomain()

        assertEquals(PaymentMethod.Transfer, mapped.method)
        assertEquals(Instant.parse("2026-12-01T05:00:00Z"), mapped.occurredAt)
        assertNull(mapped.patientName)
        assertEquals(PaymentMethod.Cash, payment.copy(method = "efectivo").toDomain().method)
        assertEquals(PaymentMethod.Card, payment.copy(method = "tarjeta").toDomain().method)
        assertEquals(
            "Alquiler",
            ExpenseDto("e1", 900.0, "Alquiler", "2026-12-02T05:00:00.000Z").toDomain().description,
        )
    }

    @Test
    fun unreadableDateIsAServerError() {
        assertThrows(AppError.Server::class.java) { payment.copy(paidAt = "ayer").toDomain() }
    }

    @Test
    fun paymentDayIsSentAsLimaMidnight() {
        val request = PaymentDraft("Consulta", 150.0, PaymentMethod.Card, "2026-12-05", "pat1", null).toRequest()

        assertEquals("2026-12-05T05:00:00.000Z", request.paidAt)
        assertEquals("tarjeta", request.method)
        assertEquals("pat1", request.patientId)
        assertNull(request.notes)
    }
}
