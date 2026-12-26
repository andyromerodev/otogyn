package com.tamayoclinic.otogyn.features.forms.data.repository

import com.tamayoclinic.otogyn.features.forms.data.dto.LinkPatientRequestDto
import com.tamayoclinic.otogyn.features.forms.data.mapper.toDomain
import com.tamayoclinic.otogyn.features.forms.data.remote.FormsRemoteDataSource
import com.tamayoclinic.otogyn.features.forms.domain.model.CreatedPatientForm
import com.tamayoclinic.otogyn.features.forms.domain.model.FormAttachment
import com.tamayoclinic.otogyn.features.forms.domain.model.FormFilter
import com.tamayoclinic.otogyn.features.forms.domain.model.FormPage
import com.tamayoclinic.otogyn.features.forms.domain.model.PreEvaluationForm
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalForm
import com.tamayoclinic.otogyn.features.forms.domain.repository.FormsRepository

class FormsRepositoryImpl(private val remote: FormsRemoteDataSource) : FormsRepository {
    override suspend fun listPreEvaluations(search: String, filter: FormFilter, page: Int): FormPage<PreEvaluationForm> =
        remote.listPreEvaluations(search, filter, page).toDomain()

    override suspend fun preEvaluation(id: String): PreEvaluationForm = remote.preEvaluation(id).toDomain()

    override suspend fun deletePreEvaluation(id: String) = remote.deletePreEvaluation(id)

    override suspend fun linkPreEvaluation(id: String, patientId: String): PreEvaluationForm =
        remote.linkPreEvaluation(id, LinkPatientRequestDto(patientId)).toDomain()

    override suspend fun createPatientFromPreEvaluation(id: String): CreatedPatientForm =
        remote.createPatientFromPreEvaluation(id).toDomain()

    override suspend fun attachment(formId: String, key: String): FormAttachment =
        remote.attachment(formId, key).toDomain()

    override suspend fun listPresurgicals(search: String, filter: FormFilter, page: Int): FormPage<PresurgicalForm> =
        remote.listPresurgicals(search, filter, page).toDomain()

    override suspend fun presurgical(id: String): PresurgicalForm = remote.presurgical(id).toDomain()

    override suspend fun reviewPresurgical(id: String): PresurgicalForm = remote.reviewPresurgical(id).toDomain()
}
