package com.tamayoclinic.otogyn.features.patients.domain.usecase

import com.tamayoclinic.otogyn.features.patients.domain.model.PatientFilter
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientPage
import com.tamayoclinic.otogyn.features.patients.domain.repository.PatientRepository

/** The API rejects a longer search. */
private const val MAX_SEARCH_LENGTH = 120

class ListPatientsUseCase(private val repository: PatientRepository) {
    suspend operator fun invoke(search: String, filter: PatientFilter, page: Int): PatientPage =
        repository.list(search.trim().capped(), filter, page)

    /** At most [MAX_SEARCH_LENGTH] UTF-16 units, without leaving half a surrogate pair. */
    private fun String.capped(): String {
        if (length <= MAX_SEARCH_LENGTH) return this
        val cut = take(MAX_SEARCH_LENGTH)
        return if (cut.last().isHighSurrogate()) cut.dropLast(1) else cut
    }
}
