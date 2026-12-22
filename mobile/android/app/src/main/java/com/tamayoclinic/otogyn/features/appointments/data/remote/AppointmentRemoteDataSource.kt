package com.tamayoclinic.otogyn.features.appointments.data.remote

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.core.network.ApiRequest
import com.tamayoclinic.otogyn.core.network.HttpMethod
import com.tamayoclinic.otogyn.features.appointments.data.dto.AppointmentDetailDto
import com.tamayoclinic.otogyn.features.appointments.data.dto.AppointmentPageDto
import com.tamayoclinic.otogyn.features.appointments.data.dto.AppointmentRequestDto
import com.tamayoclinic.otogyn.features.appointments.data.dto.ChangeStatusRequestDto
import com.tamayoclinic.otogyn.features.appointments.data.dto.PatientOptionDto
import com.tamayoclinic.otogyn.features.appointments.data.dto.ServiceDto
import com.tamayoclinic.otogyn.features.appointments.data.dto.SlotDto
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentFilter
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentQuery
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentStatus
import kotlinx.serialization.json.Json

private const val PATH = "/api/appointments"
private const val SERVICES_PATH = "/api/services"
private const val PAGE_SIZE = 20

interface AppointmentRemoteDataSource {
    suspend fun list(query: AppointmentQuery): AppointmentPageDto

    suspend fun detail(id: String): AppointmentDetailDto

    suspend fun changeStatus(id: String, status: AppointmentStatus)

    suspend fun cancel(id: String)

    suspend fun listPatients(search: String): List<PatientOptionDto>

    suspend fun listServices(search: String): List<ServiceDto>

    suspend fun availableSlots(serviceId: String, date: String, excludeId: String?): List<SlotDto>

    suspend fun create(request: AppointmentRequestDto)

    suspend fun update(id: String, request: AppointmentRequestDto)
}

class AppointmentRemoteDataSourceImpl(private val apiClient: ApiClient) : AppointmentRemoteDataSource {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun list(query: AppointmentQuery): AppointmentPageDto = send(
        ApiRequest(
            method = HttpMethod.GET,
            path = PATH,
            query = mapOf(
                "search" to query.search,
                "filter" to query.filter.wireValue(),
                "page" to query.page.toString(),
                "pageSize" to PAGE_SIZE.toString(),
            ),
        ),
    )

    override suspend fun detail(id: String): AppointmentDetailDto =
        send(ApiRequest(HttpMethod.GET, "$PATH/$id"))

    override suspend fun changeStatus(id: String, status: AppointmentStatus) {
        apiClient.send(
            ApiRequest(
                method = HttpMethod.POST,
                path = "$PATH/$id/status",
                body = json.encodeToString(ChangeStatusRequestDto(status.wireValue())),
            ),
        )
    }

    override suspend fun cancel(id: String) {
        apiClient.send(ApiRequest(method = HttpMethod.POST, path = "$PATH/$id/cancel"))
    }

    override suspend fun listPatients(search: String): List<PatientOptionDto> = send(
        ApiRequest(
            method = HttpMethod.GET,
            path = "$PATH/patients",
            query = mapOf("search" to search),
        ),
    )

    override suspend fun listServices(search: String): List<ServiceDto> = send(
        ApiRequest(
            method = HttpMethod.GET,
            path = SERVICES_PATH,
            query = mapOf("search" to search),
        ),
    )

    override suspend fun availableSlots(
        serviceId: String,
        date: String,
        excludeId: String?,
    ): List<SlotDto> {
        val query = buildMap {
            put("serviceId", serviceId)
            put("date", date)
            if (excludeId != null) put("excludeAppointmentId", excludeId)
        }
        return send(ApiRequest(method = HttpMethod.GET, path = "$PATH/available-slots", query = query))
    }

    override suspend fun create(request: AppointmentRequestDto) {
        apiClient.send(
            ApiRequest(
                method = HttpMethod.POST,
                path = PATH,
                body = json.encodeToString(request),
            ),
        )
    }

    override suspend fun update(id: String, request: AppointmentRequestDto) {
        apiClient.send(
            ApiRequest(
                method = HttpMethod.PATCH,
                path = "$PATH/$id",
                body = json.encodeToString(request),
            ),
        )
    }

    private suspend inline fun <reified T> send(request: ApiRequest): T {
        val response = apiClient.send(request)
        return try {
            json.decodeFromString<T>(response.body)
        } catch (_: IllegalArgumentException) {
            // Includes SerializationException.
            throw AppError.Server
        }
    }

    private fun AppointmentFilter.wireValue(): String = when (this) {
        AppointmentFilter.All -> "all"
        AppointmentFilter.Today -> "today"
        AppointmentFilter.CurrentWeek -> "current_week"
        AppointmentFilter.LastWeek -> "last_week"
        AppointmentFilter.CurrentMonth -> "current_month"
        AppointmentFilter.LastMonth -> "last_month"
    }

    private fun AppointmentStatus.wireValue(): String = when (this) {
        AppointmentStatus.Scheduled -> "scheduled"
        AppointmentStatus.Confirmed -> "confirmed"
        AppointmentStatus.CheckedIn -> "checked_in"
        AppointmentStatus.InProgress -> "in_progress"
        AppointmentStatus.Completed -> "completed"
        AppointmentStatus.Cancelled -> "cancelled"
        AppointmentStatus.NoShow -> "no_show"
        AppointmentStatus.Unknown -> "unknown"
    }
}
