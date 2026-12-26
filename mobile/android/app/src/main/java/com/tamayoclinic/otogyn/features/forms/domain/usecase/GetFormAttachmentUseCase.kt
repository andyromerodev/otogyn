package com.tamayoclinic.otogyn.features.forms.domain.usecase

import com.tamayoclinic.otogyn.features.forms.domain.model.FormAttachment
import com.tamayoclinic.otogyn.features.forms.domain.repository.FormsRepository

class GetFormAttachmentUseCase(private val repository: FormsRepository) {
    suspend operator fun invoke(formId: String, key: String): FormAttachment =
        repository.attachment(formId, key)
}
