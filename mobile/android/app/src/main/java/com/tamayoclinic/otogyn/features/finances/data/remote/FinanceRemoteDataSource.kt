package com.tamayoclinic.otogyn.features.finances.data.remote

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.core.network.ApiRequest
import com.tamayoclinic.otogyn.core.network.HttpMethod
import com.tamayoclinic.otogyn.features.finances.data.dto.ExpensePageDto
import com.tamayoclinic.otogyn.features.finances.data.dto.FinanceSummaryDto
import com.tamayoclinic.otogyn.features.finances.data.dto.PaymentPageDto
import com.tamayoclinic.otogyn.features.finances.data.dto.PaymentRequestDto
import kotlinx.serialization.json.Json

private const val SUMMARY_PATH = "/api/finances/summary"
private const val PAYMENTS_PATH = "/api/payments"
private const val EXPENSES_PATH = "/api/expenses"
private const val PAGE_SIZE = 50

interface FinanceRemoteDataSource {
    suspend fun summary(): FinanceSummaryDto

    suspend fun payments(from: String, to: String, page: Int): PaymentPageDto

    suspend fun expenses(from: String, to: String, page: Int): ExpensePageDto

    suspend fun createPayment(request: PaymentRequestDto)
}

class FinanceRemoteDataSourceImpl(private val apiClient: ApiClient) : FinanceRemoteDataSource {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun summary(): FinanceSummaryDto = send(ApiRequest(HttpMethod.GET, SUMMARY_PATH))

    override suspend fun payments(from: String, to: String, page: Int): PaymentPageDto = send(
        ApiRequest(
            method = HttpMethod.GET,
            path = PAYMENTS_PATH,
            query = pageQuery("paidAtFrom" to from, "paidAtTo" to to, page),
        ),
    )

    override suspend fun expenses(from: String, to: String, page: Int): ExpensePageDto = send(
        ApiRequest(
            method = HttpMethod.GET,
            path = EXPENSES_PATH,
            query = pageQuery("expenseDateFrom" to from, "expenseDateTo" to to, page),
        ),
    )

    override suspend fun createPayment(request: PaymentRequestDto) {
        apiClient.send(
            ApiRequest(method = HttpMethod.POST, path = PAYMENTS_PATH, body = json.encodeToString(request)),
        )
    }

    private fun pageQuery(from: Pair<String, String>, to: Pair<String, String>, page: Int): Map<String, String> =
        mapOf(from, to, "page" to page.toString(), "pageSize" to PAGE_SIZE.toString())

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
