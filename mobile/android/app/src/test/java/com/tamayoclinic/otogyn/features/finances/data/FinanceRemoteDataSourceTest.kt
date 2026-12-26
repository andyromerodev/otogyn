package com.tamayoclinic.otogyn.features.finances.data

import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.core.session.TokenStorage
import com.tamayoclinic.otogyn.features.finances.data.remote.FinanceRemoteDataSourceImpl
import com.tamayoclinic.otogyn.features.finances.data.repository.FinanceRepositoryImpl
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
}
