package com.tamayoclinic.otogyn.features.forms.di

import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ListPatientOptionsUseCase
import com.tamayoclinic.otogyn.features.forms.data.remote.FormsRemoteDataSourceImpl
import com.tamayoclinic.otogyn.features.forms.data.repository.FormsRepositoryImpl
import com.tamayoclinic.otogyn.features.forms.domain.repository.FormsRepository
import com.tamayoclinic.otogyn.features.forms.domain.usecase.CreatePatientFromPreEvaluationUseCase
import com.tamayoclinic.otogyn.features.forms.domain.usecase.DeletePreEvaluationFormUseCase
import com.tamayoclinic.otogyn.features.forms.domain.usecase.GetFormAttachmentUseCase
import com.tamayoclinic.otogyn.features.forms.domain.usecase.GetPreEvaluationFormUseCase
import com.tamayoclinic.otogyn.features.forms.domain.usecase.GetPresurgicalFormUseCase
import com.tamayoclinic.otogyn.features.forms.domain.usecase.LinkPreEvaluationFormUseCase
import com.tamayoclinic.otogyn.features.forms.domain.usecase.ListPreEvaluationFormsUseCase
import com.tamayoclinic.otogyn.features.forms.domain.usecase.ListPresurgicalFormsUseCase
import com.tamayoclinic.otogyn.features.forms.domain.usecase.ReviewPresurgicalFormUseCase
import com.tamayoclinic.otogyn.features.forms.presentation.preevaluation.PreEvaluationDetailViewModel
import com.tamayoclinic.otogyn.features.forms.presentation.preevaluation.PreEvaluationListViewModel
import com.tamayoclinic.otogyn.features.forms.presentation.presurgical.PresurgicalDetailViewModel
import com.tamayoclinic.otogyn.features.forms.presentation.presurgical.PresurgicalListViewModel
import com.tamayoclinic.otogyn.features.patients.domain.usecase.GetPatientDetailUseCase

class FormsContainer(
    apiClient: ApiClient,
    private val listPatientOptions: ListPatientOptionsUseCase,
    private val getPatientDetail: GetPatientDetailUseCase,
) {
    private val repository: FormsRepository = FormsRepositoryImpl(FormsRemoteDataSourceImpl(apiClient))

    val listPreEvaluationForms = ListPreEvaluationFormsUseCase(repository)
    val getPreEvaluationForm = GetPreEvaluationFormUseCase(repository)
    val deletePreEvaluationForm = DeletePreEvaluationFormUseCase(repository)
    val linkPreEvaluationForm = LinkPreEvaluationFormUseCase(repository)
    val createPatientFromPreEvaluation = CreatePatientFromPreEvaluationUseCase(repository)
    val getFormAttachment = GetFormAttachmentUseCase(repository)
    val listPresurgicalForms = ListPresurgicalFormsUseCase(repository)
    val getPresurgicalForm = GetPresurgicalFormUseCase(repository)
    val reviewPresurgicalForm = ReviewPresurgicalFormUseCase(repository)

    fun preEvaluationListViewModel(): PreEvaluationListViewModel =
        PreEvaluationListViewModel(listPreEvaluationForms, deletePreEvaluationForm)

    fun preEvaluationDetailViewModel(id: String): PreEvaluationDetailViewModel = PreEvaluationDetailViewModel(
        formId = id,
        getForm = getPreEvaluationForm,
        getPatientDetail = getPatientDetail,
        listPatientOptions = listPatientOptions,
        linkForm = linkPreEvaluationForm,
        createPatient = createPatientFromPreEvaluation,
        deleteForm = deletePreEvaluationForm,
        getAttachment = getFormAttachment,
    )

    fun presurgicalListViewModel(): PresurgicalListViewModel = PresurgicalListViewModel(listPresurgicalForms)

    fun presurgicalDetailViewModel(id: String): PresurgicalDetailViewModel =
        PresurgicalDetailViewModel(id, getPresurgicalForm, reviewPresurgicalForm)
}
