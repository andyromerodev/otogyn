package com.tamayoclinic.otogyn.features.forms.domain.usecase

import com.tamayoclinic.otogyn.features.forms.domain.model.FormFilter
import com.tamayoclinic.otogyn.features.forms.domain.model.FormPage
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalForm
import com.tamayoclinic.otogyn.features.forms.domain.repository.FormsRepository

class ListPresurgicalFormsUseCase(private val repository: FormsRepository) {
    suspend operator fun invoke(search: String, filter: FormFilter, page: Int): FormPage<PresurgicalForm> =
        repository.listPresurgicals(search.trim().take(MAX_FORM_SEARCH_LENGTH), filter, page)
}
