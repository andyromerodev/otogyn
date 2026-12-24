package com.tamayoclinic.otogyn.features.appointments.domain.usecase

import com.tamayoclinic.otogyn.features.appointments.domain.model.Service
import com.tamayoclinic.otogyn.features.appointments.domain.repository.AppointmentRepository

/** The API rejects a longer search. */
private const val MAX_SEARCH_LENGTH = 120

class ListServicesUseCase(private val repository: AppointmentRepository) {
    /**
     * Only active services can be scheduled, so inactive ones are not offered by default.
     * Pass [includeInactive] to read inactive prices (e.g. for an appointment's current service).
     */
    suspend operator fun invoke(search: String, includeInactive: Boolean = false): List<Service> {
        val services = repository.listServices(search.trim().capped())
        return if (includeInactive) services else services.filter { it.isActive }
    }

    /** At most [MAX_SEARCH_LENGTH] UTF-16 units, without leaving half a surrogate pair. */
    private fun String.capped(): String {
        if (length <= MAX_SEARCH_LENGTH) return this
        val cut = take(MAX_SEARCH_LENGTH)
        return if (cut.last().isHighSurrogate()) cut.dropLast(1) else cut
    }
}
