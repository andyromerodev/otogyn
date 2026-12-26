package com.tamayoclinic.otogyn.features.forms.domain.usecase

import com.tamayoclinic.otogyn.features.forms.domain.repository.FormsRepository

class DeletePreEvaluationFormUseCase(private val repository: FormsRepository) {
    suspend operator fun invoke(id: String) = repository.deletePreEvaluation(id)
}
