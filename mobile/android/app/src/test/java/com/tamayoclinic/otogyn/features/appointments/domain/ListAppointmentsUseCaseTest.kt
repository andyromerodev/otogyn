package com.tamayoclinic.otogyn.features.appointments.domain

import com.tamayoclinic.otogyn.features.appointments.FakeAppointmentRepository
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentFilter
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentQuery
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ListAppointmentsUseCase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class ListAppointmentsUseCaseTest {
    private val repository = FakeAppointmentRepository()
    private val listAppointments = ListAppointmentsUseCase(repository)

    private suspend fun sent(search: String): String {
        listAppointments(
            AppointmentQuery(search = search, filter = AppointmentFilter.LastMonth, page = 3),
        )
        val call = repository.listCalls.last()
        assertEquals(AppointmentFilter.LastMonth, call.filter)
        assertEquals(3, call.page)
        return call.search
    }

    @Test
    fun searchIsTrimmedAndCapped() = runBlocking {
        val filler = "a".repeat(119)

        assertEquals("ana", sent("  ana \n"))
        assertEquals("", sent("   "))
        assertEquals(filler + "b", sent(filler + "bc"))
        // Trimmed before capping, so leading spaces do not eat the limit.
        assertEquals(filler + "b", sent("   " + filler + "b"))
        // "😀" is two UTF-16 units: it does not fit in the last one, so it goes whole.
        assertEquals(filler, sent(filler + "😀z"))
        assertEquals(120, sent("a".repeat(118) + "😀z").length)
    }
}
