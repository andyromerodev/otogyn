package com.tamayoclinic.otogyn.features.appointments.data

import com.tamayoclinic.otogyn.features.appointments.data.dto.AppointmentDetailDto
import com.tamayoclinic.otogyn.features.appointments.data.dto.AppointmentDto
import com.tamayoclinic.otogyn.features.appointments.data.dto.AppointmentPageDto
import com.tamayoclinic.otogyn.features.appointments.data.dto.AppointmentRequestDto
import com.tamayoclinic.otogyn.features.appointments.data.dto.PatientOptionDto
import com.tamayoclinic.otogyn.features.appointments.data.dto.ServiceDto
import com.tamayoclinic.otogyn.features.appointments.data.dto.SlotDto
import com.tamayoclinic.otogyn.features.appointments.data.mapper.toDomain
import com.tamayoclinic.otogyn.features.appointments.data.mapper.toRequest
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDetail
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDraft
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentPage
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentStatus
import com.tamayoclinic.otogyn.features.appointments.domain.model.PatientOption
import com.tamayoclinic.otogyn.features.appointments.domain.model.Service
import com.tamayoclinic.otogyn.features.appointments.domain.model.Slot
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppointmentMapperTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun unknownStatusDoesNotCrash() {
        val dto = json.decodeFromString<AppointmentDto>(
            itemJson(status = "teleported", statusLabel = "Estado raro"),
        )

        val appointment = dto.toDomain()

        assertEquals(AppointmentStatus.Unknown, appointment.status)
        assertEquals("Estado raro", appointment.statusLabel)
    }

    @Test
    fun mapsEveryKnownStatus() {
        val statuses = listOf(
            "scheduled" to AppointmentStatus.Scheduled,
            "confirmed" to AppointmentStatus.Confirmed,
            "checked_in" to AppointmentStatus.CheckedIn,
            "in_progress" to AppointmentStatus.InProgress,
            "completed" to AppointmentStatus.Completed,
            "cancelled" to AppointmentStatus.Cancelled,
            "no_show" to AppointmentStatus.NoShow,
        )

        statuses.forEach { (wire, expected) ->
            val dto = json.decodeFromString<AppointmentDto>(itemJson(status = wire))
            assertEquals(wire, expected, dto.toDomain().status)
        }
    }

    @Test
    fun mapsPage() {
        val page = json.decodeFromString<AppointmentPageDto>(
            """{"items":[${itemJson(id = "a1")},${itemJson(id = "a2", isUrgent = true)}],
                "total":21,"allTotal":30,"page":2,"pageSize":20,"totalPages":2}""",
        ).toDomain()

        assertEquals(
            AppointmentPage(
                items = listOf(
                    testMappedAppointment(id = "a1"),
                    testMappedAppointment(id = "a2", isUrgent = true),
                ),
                total = 21,
                allTotal = 30,
                page = 2,
                totalPages = 2,
            ),
            page,
        )
    }

    @Test
    fun mapsDetail() {
        val detail = json.decodeFromString<AppointmentDetailDto>(
            """{"id":"a1","patientId":"p1","serviceId":"s1","professionalId":"d1",
                "patientName":"Paciente Ficticio","serviceName":"Consulta ORL",
                "startAt":"2026-06-19T15:30:00.000Z","endAt":"2026-06-19T16:00:00.000Z",
                "timeLabel":"10:30 - 11:00","status":"confirmed","statusLabel":"Confirmada",
                "isUrgent":true,"reason":"Motivo inventado","notes":"Nota inventada",
                "agreedPrice":150.5,"linkedPayment":null}""",
        ).toDomain()

        assertEquals(
            AppointmentDetail(
                id = "a1",
                patientId = "p1",
                serviceId = "s1",
                professionalId = "d1",
                patientName = "Paciente Ficticio",
                serviceName = "Consulta ORL",
                startAt = "2026-06-19T15:30:00.000Z",
                endAt = "2026-06-19T16:00:00.000Z",
                timeLabel = "10:30 - 11:00",
                status = AppointmentStatus.Confirmed,
                statusLabel = "Confirmada",
                isUrgent = true,
                reason = "Motivo inventado",
                notes = "Nota inventada",
                agreedPrice = 150.5,
            ),
            detail,
        )
    }

    @Test
    fun mapsDetailWithNullPriceAndUnknownStatus() {
        val detail = json.decodeFromString<AppointmentDetailDto>(
            """{"id":"a1","patientId":"p1","serviceId":"s1","professionalId":null,
                "patientName":"Paciente Ficticio","serviceName":"Consulta ORL",
                "startAt":"2026-06-19T15:30:00.000Z","endAt":"2026-06-19T16:00:00.000Z",
                "timeLabel":"10:30 - 11:00","status":"new_status","statusLabel":"Nuevo",
                "isUrgent":false,"reason":null,"notes":null,"agreedPrice":null,"linkedPayment":null}""",
        ).toDomain()

        assertEquals(AppointmentStatus.Unknown, detail.status)
        assertEquals("Nuevo", detail.statusLabel)
        assertNull(detail.agreedPrice)
        assertNull(detail.professionalId)
    }

    @Test
    fun mapsPatientOptions() {
        val options = json.decodeFromString<List<PatientOptionDto>>(
            """[{"id":"p1","fullName":"Paciente Ficticio","phone":"900000000"}]""",
        ).map { it.toDomain() }

        assertEquals(listOf(PatientOption("p1", "Paciente Ficticio")), options)
    }

    @Test
    fun mapsServices() {
        val services = json.decodeFromString<List<ServiceDto>>(
            """[{"id":"s1","name":"Consulta ORL","defaultDurationMinutes":30,"price":120.5,"isActive":true},
                {"id":"s2","name":"Control","defaultDurationMinutes":45,"price":null,"isActive":false}]""",
        ).map { it.toDomain() }

        assertEquals(
            listOf(
                Service("s1", "Consulta ORL", 30, 120.5, isActive = true),
                Service("s2", "Control", 45, null, isActive = false),
            ),
            services,
        )
    }

    @Test
    fun mapsSlots() {
        val slots = json.decodeFromString<List<SlotDto>>(
            """[{"startsAt":"2026-06-19T15:30:00.000Z","endsAt":"2026-06-19T16:00:00.000Z","durationMinutes":30}]""",
        ).map { it.toDomain() }

        assertEquals(
            listOf(Slot("2026-06-19T15:30:00.000Z", "2026-06-19T16:00:00.000Z", 30)),
            slots,
        )
    }

    @Test
    fun mapsDraftToRequest() {
        val request = AppointmentDraft(
            patientId = "p1",
            serviceId = "s1",
            agreedPrice = null,
            professionalId = "d1",
            startAt = "2026-06-19T09:00",
            isUrgent = true,
            reason = null,
            notes = "Nota inventada",
        ).toRequest()

        assertEquals(
            AppointmentRequestDto(
                patientId = "p1",
                serviceId = "s1",
                agreedPrice = null,
                professionalId = "d1",
                startAt = "2026-06-19T09:00",
                isUrgent = true,
                reason = null,
                notes = "Nota inventada",
            ),
            request,
        )
    }

    private fun testMappedAppointment(id: String, isUrgent: Boolean = false) = com.tamayoclinic.otogyn.features.appointments.domain.model.Appointment(
        id = id,
        patientId = "p1",
        serviceId = "s1",
        professionalId = null,
        patientName = "Paciente Ficticio",
        serviceName = "Consulta ORL",
        startAt = "2026-06-19T15:30:00.000Z",
        endAt = "2026-06-19T16:00:00.000Z",
        timeLabel = "10:30 - 11:00",
        status = AppointmentStatus.Scheduled,
        statusLabel = "Programada",
        isUrgent = isUrgent,
        reason = null,
        notes = null,
    )

    private fun itemJson(
        id: String = "a1",
        status: String = "scheduled",
        statusLabel: String = "Programada",
        isUrgent: Boolean = false,
    ) = """{"id":"$id","patientId":"p1","serviceId":"s1","professionalId":null,
        "patientName":"Paciente Ficticio","serviceName":"Consulta ORL",
        "startAt":"2026-06-19T15:30:00.000Z","endAt":"2026-06-19T16:00:00.000Z",
        "timeLabel":"10:30 - 11:00","status":"$status","statusLabel":"$statusLabel",
        "isUrgent":$isUrgent,"reason":null,"notes":null,"paymentStatus":"pending","linkedPayment":null}"""
}
