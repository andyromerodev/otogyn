package com.tamayoclinic.otogyn.features.calendar.data

import com.tamayoclinic.otogyn.features.calendar.data.dto.CalendarDayDto
import com.tamayoclinic.otogyn.features.calendar.data.dto.CalendarMonthDto
import com.tamayoclinic.otogyn.features.calendar.data.mapper.toDomain
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarAppointment
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarAvailabilityWindow
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarBlockedSlot
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarDay
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarFreeSlot
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarMonth
import com.tamayoclinic.otogyn.features.calendar.domain.model.CalendarMonthDay
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarMapperTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun mapsMonth() {
        val month = json.decodeFromString<CalendarMonthDto>(
            """{"monthStart":"2026-06-01","monthEnd":"2026-06-30","selectedDate":"2026-06-12",
                "days":[{"date":"2026-06-01","dayOfMonth":1,"isCurrentMonth":true,"isToday":false,
                "hasAppointments":false,"appointmentsCount":0},
                {"date":"2026-06-12","dayOfMonth":12,"isCurrentMonth":true,"isToday":true,
                "hasAppointments":true,"appointmentsCount":2}]}""",
        ).toDomain()

        assertEquals(
            CalendarMonth(
                monthStart = "2026-06-01",
                monthEnd = "2026-06-30",
                selectedDate = "2026-06-12",
                days = listOf(
                    CalendarMonthDay(
                        date = "2026-06-01",
                        dayOfMonth = 1,
                        isCurrentMonth = true,
                        isToday = false,
                        hasAppointments = false,
                        appointmentsCount = 0,
                    ),
                    CalendarMonthDay(
                        date = "2026-06-12",
                        dayOfMonth = 12,
                        isCurrentMonth = true,
                        isToday = true,
                        hasAppointments = true,
                        appointmentsCount = 2,
                    ),
                ),
            ),
            month,
        )
    }

    @Test
    fun mapsDay() {
        val day = json.decodeFromString<CalendarDayDto>(
            """{"date":"2026-06-12","weekday":5,"isWorkday":true,
                "availabilityWindows":[{"startTime":"09:00","endTime":"13:00"}],
                "appointments":[{"id":"a1","patientName":"Paciente Ficticio",
                "serviceName":"Consulta ORL","startAt":"2026-06-12T15:30:00.000Z",
                "endAt":"2026-06-12T16:00:00.000Z","durationMinutes":30,
                "status":"confirmed","statusLabel":"Confirmada","isUrgent":true}],
                "blockedSlots":[{"id":"b1","startsAt":"2026-06-12T17:00:00.000Z",
                "endsAt":"2026-06-12T17:30:00.000Z","reason":"Reunión inventada"}],
                "freeSlots":[{"startsAt":"2026-06-12T18:00:00.000Z",
                "endsAt":"2026-06-12T18:30:00.000Z","durationMinutes":30}]}""",
        ).toDomain()

        assertEquals(
            CalendarDay(
                date = "2026-06-12",
                weekday = 5,
                isWorkday = true,
                availabilityWindows = listOf(CalendarAvailabilityWindow("09:00", "13:00")),
                appointments = listOf(
                    CalendarAppointment(
                        id = "a1",
                        patientName = "Paciente Ficticio",
                        serviceName = "Consulta ORL",
                        startAt = "2026-06-12T15:30:00.000Z",
                        endAt = "2026-06-12T16:00:00.000Z",
                        durationMinutes = 30,
                        status = "confirmed",
                        statusLabel = "Confirmada",
                        isUrgent = true,
                    ),
                ),
                blockedSlots = listOf(
                    CalendarBlockedSlot(
                        id = "b1",
                        startsAt = "2026-06-12T17:00:00.000Z",
                        endsAt = "2026-06-12T17:30:00.000Z",
                        reason = "Reunión inventada",
                    ),
                ),
                freeSlots = listOf(
                    CalendarFreeSlot(
                        startsAt = "2026-06-12T18:00:00.000Z",
                        endsAt = "2026-06-12T18:30:00.000Z",
                        durationMinutes = 30,
                    ),
                ),
            ),
            day,
        )
    }

    @Test
    fun mapsDayWithNullBlockedReason() {
        val day = json.decodeFromString<CalendarDayDto>(
            """{"date":"2026-06-12","weekday":5,"isWorkday":false,
                "availabilityWindows":[],"appointments":[],
                "blockedSlots":[{"id":"b1","startsAt":"2026-06-12T17:00:00.000Z",
                "endsAt":"2026-06-12T17:30:00.000Z","reason":null}],
                "freeSlots":[]}""",
        ).toDomain()

        assertEquals(false, day.isWorkday)
        assertEquals(null, day.blockedSlots.single().reason)
    }
}
