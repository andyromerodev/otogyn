package com.tamayoclinic.otogyn.features.forms.data.remote

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.core.network.ApiRequest
import com.tamayoclinic.otogyn.core.network.HttpMethod
import com.tamayoclinic.otogyn.features.forms.data.dto.CreatedPatientFormDto
import com.tamayoclinic.otogyn.features.forms.data.dto.FormAttachmentDto
import com.tamayoclinic.otogyn.features.forms.data.dto.LinkPatientRequestDto
import com.tamayoclinic.otogyn.features.forms.data.dto.PreEvaluationFormDto
import com.tamayoclinic.otogyn.features.forms.data.dto.PreEvaluationPageDto
import com.tamayoclinic.otogyn.features.forms.data.dto.PresurgicalFormDto
import com.tamayoclinic.otogyn.features.forms.data.dto.PresurgicalPageDto
import com.tamayoclinic.otogyn.features.forms.domain.model.FormFilter
import kotlinx.serialization.json.Json

private const val PRE_EVALUATION_PATH = "/api/pre-evaluation-forms"
private const val PRESURGICAL_PATH = "/api/presurgical-forms"
private const val PAGE_SIZE = 10

interface FormsRemoteDataSource {
    suspend fun listPreEvaluations(search: String, filter: FormFilter, page: Int): PreEvaluationPageDto

    suspend fun preEvaluation(id: String): PreEvaluationFormDto

    suspend fun deletePreEvaluation(id: String)

    suspend fun linkPreEvaluation(id: String, request: LinkPatientRequestDto): PreEvaluationFormDto

    suspend fun createPatientFromPreEvaluation(id: String): CreatedPatientFormDto

    suspend fun attachment(formId: String, key: String): FormAttachmentDto

    suspend fun listPresurgicals(search: String, filter: FormFilter, page: Int): PresurgicalPageDto

    suspend fun presurgical(id: String): PresurgicalFormDto

    suspend fun reviewPresurgical(id: String): PresurgicalFormDto
}

class FormsRemoteDataSourceImpl(private val apiClient: ApiClient) : FormsRemoteDataSource {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun listPreEvaluations(search: String, filter: FormFilter, page: Int): PreEvaluationPageDto =
        send(listRequest(PRE_EVALUATION_PATH, search, filter, page))

    override suspend fun preEvaluation(id: String): PreEvaluationFormDto =
        send(ApiRequest(HttpMethod.GET, "$PRE_EVALUATION_PATH/$id"))

    override suspend fun deletePreEvaluation(id: String) {
        apiClient.send(ApiRequest(HttpMethod.DELETE, "$PRE_EVALUATION_PATH/$id"))
    }

    override suspend fun linkPreEvaluation(id: String, request: LinkPatientRequestDto): PreEvaluationFormDto = send(
        ApiRequest(HttpMethod.POST, "$PRE_EVALUATION_PATH/$id/link", body = json.encodeToString(request)),
    )

    override suspend fun createPatientFromPreEvaluation(id: String): CreatedPatientFormDto =
        send(ApiRequest(HttpMethod.POST, "$PRE_EVALUATION_PATH/$id/create-patient"))

    override suspend fun attachment(formId: String, key: String): FormAttachmentDto {
        val response = apiClient.send(
            ApiRequest(HttpMethod.GET, "$PRE_EVALUATION_PATH/$formId/attachments/$key", binary = true),
        )
        return FormAttachmentDto(response.headers["content-type"].orEmpty(), response.bytes)
    }

    override suspend fun listPresurgicals(search: String, filter: FormFilter, page: Int): PresurgicalPageDto =
        send(listRequest(PRESURGICAL_PATH, search, filter, page))

    override suspend fun presurgical(id: String): PresurgicalFormDto =
        send(ApiRequest(HttpMethod.GET, "$PRESURGICAL_PATH/$id"))

    override suspend fun reviewPresurgical(id: String): PresurgicalFormDto =
        send(ApiRequest(HttpMethod.POST, "$PRESURGICAL_PATH/$id/review"))

    private fun listRequest(path: String, search: String, filter: FormFilter, page: Int) = ApiRequest(
        method = HttpMethod.GET,
        path = path,
        query = mapOf(
            "search" to search,
            "filter" to filter.wireValue(),
            "page" to page.toString(),
            "pageSize" to PAGE_SIZE.toString(),
        ),
    )

    private suspend inline fun <reified T> send(request: ApiRequest): T {
        val response = apiClient.send(request)
        return try {
            json.decodeFromString<T>(response.body)
        } catch (_: IllegalArgumentException) {
            // Includes SerializationException.
            throw AppError.Server
        }
    }

    private fun FormFilter.wireValue(): String = when (this) {
        FormFilter.All -> "all"
        FormFilter.Pending -> "pending_review"
        FormFilter.Reviewed -> "reviewed"
    }
}
