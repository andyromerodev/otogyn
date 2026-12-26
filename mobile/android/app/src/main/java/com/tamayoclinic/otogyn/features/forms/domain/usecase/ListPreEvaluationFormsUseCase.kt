package com.tamayoclinic.otogyn.features.forms.domain.usecase

import com.tamayoclinic.otogyn.features.forms.domain.model.FormFilter
import com.tamayoclinic.otogyn.features.forms.domain.model.FormPage
import com.tamayoclinic.otogyn.features.forms.domain.model.PreEvaluationForm
import com.tamayoclinic.otogyn.features.forms.domain.repository.FormsRepository

/** The API rejects a longer search. */
internal const val MAX_FORM_SEARCH_LENGTH = 120

class ListPreEvaluationFormsUseCase(private val repository: FormsRepository) {
    suspend operator fun invoke(search: String, filter: FormFilter, page: Int): FormPage<PreEvaluationForm> =
        repository.listPreEvaluations(search.trim().take(MAX_FORM_SEARCH_LENGTH), filter, page)
}
