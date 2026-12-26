package com.tamayoclinic.otogyn.features.forms.domain.repository

import com.tamayoclinic.otogyn.features.forms.domain.model.CreatedPatientForm
import com.tamayoclinic.otogyn.features.forms.domain.model.FormAttachment
import com.tamayoclinic.otogyn.features.forms.domain.model.FormFilter
import com.tamayoclinic.otogyn.features.forms.domain.model.FormPage
import com.tamayoclinic.otogyn.features.forms.domain.model.PreEvaluationForm
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalForm

interface FormsRepository {
    suspend fun listPreEvaluations(search: String, filter: FormFilter, page: Int): FormPage<PreEvaluationForm>

    suspend fun preEvaluation(id: String): PreEvaluationForm

    suspend fun deletePreEvaluation(id: String)

    suspend fun linkPreEvaluation(id: String, patientId: String): PreEvaluationForm

    suspend fun createPatientFromPreEvaluation(id: String): CreatedPatientForm

    suspend fun attachment(formId: String, key: String): FormAttachment

    suspend fun listPresurgicals(search: String, filter: FormFilter, page: Int): FormPage<PresurgicalForm>

    suspend fun presurgical(id: String): PresurgicalForm

    suspend fun reviewPresurgical(id: String): PresurgicalForm
}
