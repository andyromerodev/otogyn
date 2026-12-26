package com.tamayoclinic.otogyn.features.forms.domain.usecase

import com.tamayoclinic.otogyn.features.forms.domain.model.CreatedPatientForm
import com.tamayoclinic.otogyn.features.forms.domain.repository.FormsRepository

class CreatePatientFromPreEvaluationUseCase(private val repository: FormsRepository) {
    suspend operator fun invoke(id: String): CreatedPatientForm =
        repository.createPatientFromPreEvaluation(id)
}
