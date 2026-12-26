package com.tamayoclinic.otogyn.features.forms.domain.usecase

import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalForm
import com.tamayoclinic.otogyn.features.forms.domain.repository.FormsRepository

class ReviewPresurgicalFormUseCase(private val repository: FormsRepository) {
    suspend operator fun invoke(id: String): PresurgicalForm = repository.reviewPresurgical(id)
}
