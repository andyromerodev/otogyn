package com.tamayoclinic.otogyn.features.forms.domain.usecase

import com.tamayoclinic.otogyn.features.forms.domain.model.PreEvaluationForm
import com.tamayoclinic.otogyn.features.forms.domain.repository.FormsRepository

class GetPreEvaluationFormUseCase(private val repository: FormsRepository) {
    suspend operator fun invoke(id: String): PreEvaluationForm = repository.preEvaluation(id)
}
