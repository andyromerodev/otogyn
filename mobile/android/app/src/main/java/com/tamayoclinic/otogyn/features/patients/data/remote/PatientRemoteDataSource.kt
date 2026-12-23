package com.tamayoclinic.otogyn.features.patients.data.remote

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.core.network.ApiRequest
import com.tamayoclinic.otogyn.core.network.HttpMethod
import com.tamayoclinic.otogyn.features.patients.data.dto.PatientDto
import com.tamayoclinic.otogyn.features.patients.data.dto.PatientPageDto
import com.tamayoclinic.otogyn.features.patients.data.dto.PatientRequestDto
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientFilter
import kotlinx.serialization.json.Json

private const val PATH = "/api/patients"
private const val PAGE_SIZE = 20

interface PatientRemoteDataSource {
    suspend fun list(search: String, filter: PatientFilter, page: Int): PatientPageDto

    suspend fun detail(id: String): PatientDto

    suspend fun create(request: PatientRequestDto): PatientDto

    suspend fun update(id: String, request: PatientRequestDto): PatientDto
}

class PatientRemoteDataSourceImpl(private val apiClient: ApiClient) : PatientRemoteDataSource {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun list(search: String, filter: PatientFilter, page: Int): PatientPageDto = send(
        ApiRequest(
            method = HttpMethod.GET,
            path = PATH,
            query = mapOf(
                "search" to search,
                "filter" to filter.wireValue(),
                "page" to page.toString(),
                "pageSize" to PAGE_SIZE.toString(),
            ),
        ),
    )

    override suspend fun detail(id: String): PatientDto = send(ApiRequest(HttpMethod.GET, "$PATH/$id"))

    override suspend fun create(request: PatientRequestDto): PatientDto =
        send(ApiRequest(HttpMethod.POST, PATH, body = json.encodeToString(request)))

    override suspend fun update(id: String, request: PatientRequestDto): PatientDto =
        send(ApiRequest(HttpMethod.PATCH, "$PATH/$id", body = json.encodeToString(request)))

    private suspend inline fun <reified T> send(request: ApiRequest): T {
        val response = apiClient.send(request)
        return try {
            json.decodeFromString<T>(response.body)
        } catch (_: IllegalArgumentException) {
            // Includes SerializationException.
            throw AppError.Server
        }
    }

    private fun PatientFilter.wireValue(): String = when (this) {
        PatientFilter.All -> "all"
        PatientFilter.Today -> "today"
        PatientFilter.Urgent -> "urgent"
        PatientFilter.FollowUp -> "follow_up"
    }
}
