package com.tamayoclinic.otogyn.features.dashboard.data.remote

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.core.network.ApiRequest
import com.tamayoclinic.otogyn.core.network.HttpMethod
import com.tamayoclinic.otogyn.features.dashboard.data.dto.DashboardSummaryDto
import com.tamayoclinic.otogyn.features.dashboard.data.dto.TodayAppointmentDto
import kotlinx.serialization.json.Json

private const val SUMMARY_PATH = "/api/dashboard/summary"
private const val TODAY_PATH = "/api/appointments/today"

interface DashboardRemoteDataSource {
    suspend fun summary(): DashboardSummaryDto

    suspend fun todayAppointments(): List<TodayAppointmentDto>
}

class DashboardRemoteDataSourceImpl(private val apiClient: ApiClient) : DashboardRemoteDataSource {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun summary(): DashboardSummaryDto =
        send(ApiRequest(method = HttpMethod.GET, path = SUMMARY_PATH))

    override suspend fun todayAppointments(): List<TodayAppointmentDto> =
        send(ApiRequest(method = HttpMethod.GET, path = TODAY_PATH))

    private suspend inline fun <reified T> send(request: ApiRequest): T {
        val response = apiClient.send(request)
        return try {
            json.decodeFromString<T>(response.body)
        } catch (_: IllegalArgumentException) {
            // Includes SerializationException.
            throw AppError.Server
        }
    }
}
