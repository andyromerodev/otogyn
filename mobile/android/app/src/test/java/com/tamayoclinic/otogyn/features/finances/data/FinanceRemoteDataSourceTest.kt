package com.tamayoclinic.otogyn.features.finances.data

import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.core.session.TokenStorage
import com.tamayoclinic.otogyn.features.finances.data.remote.FinanceRemoteDataSourceImpl
import com.tamayoclinic.otogyn.features.finances.data.repository.FinanceRepositoryImpl
import com.tamayoclinic.otogyn.features.finances.domain.model.ExpenseDraft
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentDraft
import com.tamayoclinic.otogyn.features.finances.domain.model.PaymentMethod
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

private fun paymentPage(id: String, page: Int) =
    """{"items":[{"id":"$id","patientName":null,"amount":150,"method":"efectivo","concept":"Consulta",
    "paidAt":"2026-12-01T05:00:00.000Z","notes":null}],"total":2,"page":$page,"pageSize":50,"totalPages":2}"""

class FinanceRemoteDataSourceTest {
    private class FakeTokenStorage : TokenStorage {
        override fun read(): String = "stored"

        override fun save(token: String) = Unit

        override fun clear() = Unit
    }

    private val server = MockWebServer()
    private lateinit var repository: FinanceRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val apiClient = ApiClient(server.url("/").toString(), FakeTokenStorage()) {}
        repository = FinanceRepositoryImpl(FinanceRemoteDataSourceImpl(apiClient))
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun respond(body: String) {
        server.enqueue(MockResponse.Builder().code(200).body(body).build())
    }

    @Test
    fun summary_readsTheSeries() = runBlocking {
        respond(
            """{"monthKey":"2026-12","monthLabel":"x","income":1,"expenses":0,"balance":1,"series":[
            {"monthKey":"2026-12","monthLabel":"x","monthShortLabel":"x","income":4000,"expenses":470,"balance":3530}]}""",
        )

        val month = repository.summary().months.single()

        assertEquals("2026-12", month.monthKey)
        assertEquals(3530.0, month.balance, 0.0)
        assertEquals("/api/finances/summary", server.takeRequest().url.encodedPath)
    }

    @Test
    fun payments_fetchesEveryPage() = runBlocking {
        respond(paymentPage("a", 1))
        respond(paymentPage("b", 2))

        val items = repository.payments("2026-12-01T05:00:00.000Z", "2027-01-01T04:59:59.999Z")

        assertEquals(listOf("a", "b"), items.map { it.id })
        val first = server.takeRequest().url
        assertEquals("/api/payments", first.encodedPath)
        assertEquals("2026-12-01T05:00:00.000Z", first.queryParameter("paidAtFrom"))
        assertEquals("2027-01-01T04:59:59.999Z", first.queryParameter("paidAtTo"))
        assertEquals("1", first.queryParameter("page"))
        assertEquals("50", first.queryParameter("pageSize"))
        assertEquals("2", server.takeRequest().url.queryParameter("page"))
    }

    @Test
    fun expenses_sendsTheDateRange() = runBlocking {
        respond("""{"items":[],"total":0,"page":1,"pageSize":50,"totalPages":0}""")

        assertEquals(emptyList<Any>(), repository.expenses("from", "to"))

        val url = server.takeRequest().url
        assertEquals("/api/expenses", url.encodedPath)
        assertEquals("from", url.queryParameter("expenseDateFrom"))
        assertEquals("to", url.queryParameter("expenseDateTo"))
    }

    @Test
    fun registerPayment_postsOnlyFilledFields() = runBlocking {
        respond("{}")

        repository.registerPayment(PaymentDraft("Consulta", 150.5, PaymentMethod.Cash, "2026-12-01", null, null))

        val sent = server.takeRequest()
        assertEquals("POST", sent.method)
        assertEquals("/api/payments", sent.url.encodedPath)
        assertEquals(
            """{"concept":"Consulta","amount":150.5,"method":"efectivo","paidAt":"2026-12-01T05:00:00.000Z"}""",
            sent.body?.utf8(),
        )
    }

    private fun assertSent(method: String, path: String, body: String? = null) {
        val sent = server.takeRequest()
        assertEquals(method, sent.method)
        assertEquals(path, sent.url.encodedPath)
        if (body != null) assertEquals(body, sent.body?.utf8())
    }

    @Test
    fun updatePayment_sendsNullToClearAndNoLinkedRecords() = runBlocking {
        respond("{}")

        val draft = PaymentDraft("Consulta", 150.0, PaymentMethod.Card, "2026-12-01", null, null)
        repository.updatePayment("p1", draft, includeDate = false)

        assertSent(
            "PATCH",
            "/api/payments/p1",
            """{"concept":"Consulta","amount":150.0,"method":"tarjeta","patientId":null,"notes":null}""",
        )
    }

    @Test
    fun updateExpense_sendsCategoryAndDateOnlyWhenGiven() = runBlocking {
        respond("{}")
        respond("{}")

        repository.updateExpense("e1", ExpenseDraft("Luz", 90.0, null, "2026-12-02", null), includeDate = false)
        repository.updateExpense("e1", ExpenseDraft("Luz", 90.0, "c2", "2026-12-02", "Nota"), includeDate = true)

        assertSent("PATCH", "/api/expenses/e1", """{"description":"Luz","amount":90.0,"notes":null}""")
        assertSent(
            "PATCH",
            "/api/expenses/e1",
            """{"description":"Luz","amount":90.0,"notes":"Nota","categoryId":"c2",""" +
                """"expenseDate":"2026-12-02T05:00:00.000Z"}""",
        )
    }

    @Test
    fun registerExpense_postsTheDayAtLimaMidnight() = runBlocking {
        respond("{}")
        respond("{}")

        repository.registerExpense(ExpenseDraft("Luz", 90.0, "c2", "2026-12-02", null))
        repository.registerExpense(ExpenseDraft("Luz", 90.0, "c2", "2026-12-02", "Nota"))

        val body = """{"categoryId":"c2","amount":90.0,"description":"Luz","expenseDate":"2026-12-02T05:00:00.000Z""""
        assertSent("POST", "/api/expenses", "$body}")
        assertSent("POST", "/api/expenses", """$body,"notes":"Nota"}""")
    }

    @Test
    fun delete_callsEachResource() = runBlocking {
        respond("""{"success":true}""")
        respond("""{"success":true}""")

        repository.deletePayment("p1")
        repository.deleteExpense("e1")

        assertSent("DELETE", "/api/payments/p1")
        assertSent("DELETE", "/api/expenses/e1")
    }

    @Test
    fun expenseCategories_readsTheList() = runBlocking {
        respond("""[{"id":"c1","organizationId":"o","name":"Alquiler","isActive":true}]""")

        assertEquals(listOf("Alquiler"), repository.expenseCategories().map { it.name })
        assertSent("GET", "/api/expense-categories")
    }
}
