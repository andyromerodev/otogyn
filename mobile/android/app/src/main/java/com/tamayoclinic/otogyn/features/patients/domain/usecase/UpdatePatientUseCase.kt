package com.tamayoclinic.otogyn.features.patients.domain.usecase

import com.tamayoclinic.otogyn.features.patients.domain.model.Patient
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientInput
import com.tamayoclinic.otogyn.features.patients.domain.repository.PatientRepository

class UpdatePatientUseCase(private val repository: PatientRepository) {
    suspend operator fun invoke(id: String, input: PatientInput): Patient =
        repository.update(id, PatientInputValidator.validate(input))
}
