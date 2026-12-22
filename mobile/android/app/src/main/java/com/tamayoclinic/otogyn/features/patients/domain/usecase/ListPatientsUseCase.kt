package com.tamayoclinic.otogyn.features.patients.domain.usecase

import com.tamayoclinic.otogyn.features.patients.domain.model.PatientFilter
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientPage
import com.tamayoclinic.otogyn.features.patients.domain.repository.PatientRepository

class ListPatientsUseCase(private val repository: PatientRepository) {
    suspend operator fun invoke(search: String, filter: PatientFilter, page: Int): PatientPage =
        repository.list(search, filter, page)
}
