package com.tamayoclinic.otogyn.features.calendar.data.remote

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.core.network.ApiRequest
import com.tamayoclinic.otogyn.core.network.HttpMethod
import com.tamayoclinic.otogyn.features.calendar.data.dto.CalendarDayDto
import com.tamayoclinic.otogyn.features.calendar.data.dto.CalendarMonthDto
import kotlinx.serialization.json.Json

private const val MONTH_PATH = "/api/calendar/month"
private const val DAY_PATH = "/api/calendar/day"

interface CalendarRemoteDataSource {
    suspend fun month(date: String): CalendarMonthDto

    suspend fun day(date: String): CalendarDayDto
}

class CalendarRemoteDataSourceImpl(private val apiClient: ApiClient) : CalendarRemoteDataSource {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun month(date: String): CalendarMonthDto = send(
        ApiRequest(method = HttpMethod.GET, path = MONTH_PATH, query = mapOf("date" to date)),
    )

    override suspend fun day(date: String): CalendarDayDto = send(
        ApiRequest(method = HttpMethod.GET, path = DAY_PATH, query = mapOf("date" to date)),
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
}
