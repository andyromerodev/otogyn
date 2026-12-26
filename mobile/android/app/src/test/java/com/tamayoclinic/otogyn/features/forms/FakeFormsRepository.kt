package com.tamayoclinic.otogyn.features.forms

import com.tamayoclinic.otogyn.features.forms.domain.model.CreatedPatientForm
import com.tamayoclinic.otogyn.features.forms.domain.model.FormAttachment
import com.tamayoclinic.otogyn.features.forms.domain.model.FormFilter
import com.tamayoclinic.otogyn.features.forms.domain.model.FormPage
import com.tamayoclinic.otogyn.features.forms.domain.model.PreEvaluationForm
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalAnswers
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalForm
import com.tamayoclinic.otogyn.features.forms.domain.repository.FormsRepository
import java.time.Instant

fun preEvaluation(id: String = "f1", patientId: String? = null, status: String = "pending_review") =
    PreEvaluationForm(
        id = id,
        patientId = patientId,
        fullName = "Paciente Demo",
        phone = "900 000 000",
        status = status,
        createdAt = Instant.parse("2026-12-26T05:07:00Z"),
    )

fun presurgical(id: String = "p1", patientId: String? = null, status: String = "pending_review") =
    PresurgicalForm(
        id = id,
        patientId = patientId,
        fullName = "Paciente Demo",
        documentId = "00000000",
        phone = "900 000 000",
        proposedProcedure = "Septoplastia",
        answers = PresurgicalAnswers(),
        declarantName = "Paciente Demo",
        declarantDocumentId = "00000000",
        consentAcceptedAt = Instant.parse("2026-12-26T05:07:00Z"),
        consentTextVersion = "v1",
        status = status,
        createdAt = Instant.parse("2026-12-26T05:07:00Z"),
    )

fun <T> formPage(vararg items: T, page: Int = 1, totalPages: Int = 1, allTotal: Int = items.size) =
    FormPage(items.toList(), allTotal, page, totalPages)

data class FormListCall(val search: String, val filter: FormFilter, val page: Int)

class FakeFormsRepository : FormsRepository {
    val preEvaluationCalls = mutableListOf<FormListCall>()
    val presurgicalCalls = mutableListOf<FormListCall>()
    val actions = mutableListOf<String>()

    var preEvaluations: suspend (FormListCall) -> FormPage<PreEvaluationForm> = { formPage(preEvaluation()) }
    var presurgicals: suspend (FormListCall) -> FormPage<PresurgicalForm> = { formPage(presurgical()) }
    var preEvaluationAnswer: suspend () -> PreEvaluationForm = { preEvaluation() }
    var presurgicalAnswer: suspend () -> PresurgicalForm = { presurgical() }
    var actionAnswer: suspend () -> Unit = {}
    var attachmentAnswer: suspend () -> FormAttachment = { FormAttachment("image/png", byteArrayOf(1)) }

    override suspend fun listPreEvaluations(search: String, filter: FormFilter, page: Int): FormPage<PreEvaluationForm> {
        val call = FormListCall(search, filter, page)
        preEvaluationCalls += call
        return preEvaluations(call)
    }

    override suspend fun preEvaluation(id: String): PreEvaluationForm = preEvaluationAnswer()

    override suspend fun deletePreEvaluation(id: String) {
        actions += "delete $id"
        actionAnswer()
    }

    override suspend fun linkPreEvaluation(id: String, patientId: String): PreEvaluationForm {
        actions += "link $id $patientId"
        actionAnswer()
        return preEvaluation(id, patientId, "reviewed")
    }

    override suspend fun createPatientFromPreEvaluation(id: String): CreatedPatientForm {
        actions += "create $id"
        actionAnswer()
        return CreatedPatientForm(preEvaluation(id, "new", "reviewed"), "new", "Paciente Demo")
    }

    override suspend fun attachment(formId: String, key: String): FormAttachment {
        actions += "attachment $formId $key"
        return attachmentAnswer()
    }

    override suspend fun listPresurgicals(search: String, filter: FormFilter, page: Int): FormPage<PresurgicalForm> {
        val call = FormListCall(search, filter, page)
        presurgicalCalls += call
        return presurgicals(call)
    }

    override suspend fun presurgical(id: String): PresurgicalForm = presurgicalAnswer()

    override suspend fun reviewPresurgical(id: String): PresurgicalForm {
        actions += "review $id"
        actionAnswer()
        return presurgical(id, status = "reviewed")
    }
}
