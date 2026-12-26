package com.tamayoclinic.otogyn.features.finances.data.remote

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.core.network.ApiRequest
import com.tamayoclinic.otogyn.core.network.HttpMethod
import com.tamayoclinic.otogyn.features.finances.data.dto.ExpenseCategoryDto
import com.tamayoclinic.otogyn.features.finances.data.dto.ExpensePageDto
import com.tamayoclinic.otogyn.features.finances.data.dto.ExpenseRequestDto
import com.tamayoclinic.otogyn.features.finances.data.dto.ExpenseUpdateDto
import com.tamayoclinic.otogyn.features.finances.data.dto.FinanceSummaryDto
import com.tamayoclinic.otogyn.features.finances.data.dto.PaymentPageDto
import com.tamayoclinic.otogyn.features.finances.data.dto.PaymentRequestDto
import com.tamayoclinic.otogyn.features.finances.data.dto.PaymentUpdateDto
import kotlinx.serialization.json.Json

private const val SUMMARY_PATH = "/api/finances/summary"
private const val CATEGORIES_PATH = "/api/expense-categories"
private const val PAYMENTS_PATH = "/api/payments"
private const val EXPENSES_PATH = "/api/expenses"
private const val PAGE_SIZE = 50

interface FinanceRemoteDataSource {
    suspend fun summary(): FinanceSummaryDto

    suspend fun payments(from: String, to: String, page: Int): PaymentPageDto

    suspend fun expenses(from: String, to: String, page: Int): ExpensePageDto

    suspend fun createPayment(request: PaymentRequestDto)

    suspend fun updatePayment(id: String, request: PaymentUpdateDto)

    suspend fun deletePayment(id: String)

    suspend fun createExpense(request: ExpenseRequestDto)

    suspend fun updateExpense(id: String, request: ExpenseUpdateDto)

    suspend fun deleteExpense(id: String)

    suspend fun expenseCategories(): List<ExpenseCategoryDto>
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

    override suspend fun updatePayment(id: String, request: PaymentUpdateDto) {
        apiClient.send(
            ApiRequest(method = HttpMethod.PATCH, path = "$PAYMENTS_PATH/$id", body = json.encodeToString(request)),
        )
    }

    override suspend fun deletePayment(id: String) {
        apiClient.send(ApiRequest(HttpMethod.DELETE, "$PAYMENTS_PATH/$id"))
    }

    override suspend fun createExpense(request: ExpenseRequestDto) {
        apiClient.send(
            ApiRequest(method = HttpMethod.POST, path = EXPENSES_PATH, body = json.encodeToString(request)),
        )
    }

    override suspend fun updateExpense(id: String, request: ExpenseUpdateDto) {
        apiClient.send(
            ApiRequest(method = HttpMethod.PATCH, path = "$EXPENSES_PATH/$id", body = json.encodeToString(request)),
        )
    }

    override suspend fun deleteExpense(id: String) {
        apiClient.send(ApiRequest(HttpMethod.DELETE, "$EXPENSES_PATH/$id"))
    }

    override suspend fun expenseCategories(): List<ExpenseCategoryDto> =
        send(ApiRequest(HttpMethod.GET, CATEGORIES_PATH))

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
