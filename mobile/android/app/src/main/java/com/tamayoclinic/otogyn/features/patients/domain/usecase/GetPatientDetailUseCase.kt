package com.tamayoclinic.otogyn.features.patients.domain.usecase

import com.tamayoclinic.otogyn.features.patients.domain.model.Patient
import com.tamayoclinic.otogyn.features.patients.domain.repository.PatientRepository

class GetPatientDetailUseCase(private val repository: PatientRepository) {
    suspend operator fun invoke(id: String): Patient = repository.detail(id)
}
