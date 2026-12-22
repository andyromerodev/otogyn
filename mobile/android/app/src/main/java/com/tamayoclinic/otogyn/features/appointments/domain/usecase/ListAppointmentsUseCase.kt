package com.tamayoclinic.otogyn.features.appointments.domain.usecase

import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentPage
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentQuery
import com.tamayoclinic.otogyn.features.appointments.domain.repository.AppointmentRepository

/** The API rejects a longer search. */
private const val MAX_SEARCH_LENGTH = 120

class ListAppointmentsUseCase(private val repository: AppointmentRepository) {
    suspend operator fun invoke(query: AppointmentQuery): AppointmentPage =
        repository.list(query.copy(search = query.search.trim().capped()))

    /** At most [MAX_SEARCH_LENGTH] UTF-16 units, without leaving half a surrogate pair. */
    private fun String.capped(): String {
        if (length <= MAX_SEARCH_LENGTH) return this
        val cut = take(MAX_SEARCH_LENGTH)
        return if (cut.last().isHighSurrogate()) cut.dropLast(1) else cut
    }
}
