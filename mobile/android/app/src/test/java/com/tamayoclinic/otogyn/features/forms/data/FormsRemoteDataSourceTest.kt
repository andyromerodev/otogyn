package com.tamayoclinic.otogyn.features.forms.data

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.core.session.TokenStorage
import com.tamayoclinic.otogyn.features.forms.data.remote.FormsRemoteDataSourceImpl
import com.tamayoclinic.otogyn.features.forms.data.repository.FormsRepositoryImpl
import com.tamayoclinic.otogyn.features.forms.domain.model.FormFilter
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

private const val PRE_FORM =
    """{"id":"f1","patientId":null,"fullName":"Paciente Demo","phone":"900000000","status":"pending_review",
    "attachmentKeys":["a.pdf"],"understandsVirtualConditions":false,"createdAt":"2026-12-26T05:07:00.000Z"}"""

private const val PRESURGICAL =
    """{"id":"p1","patientId":"u1","fullName":"Paciente Demo","documentId":"00000000","phone":"900000000",
    "proposedProcedure":"Septoplastia","weightKg":70,"declarantName":"Paciente Demo","declarantDocumentId":"00000000",
    "consentAcceptedAt":"2026-12-26T05:07:00.000Z","consentTextVersion":"v1","status":"reviewed",
    "createdAt":"2026-12-26T05:07:00.000Z","answers":{"symptoms":{"chestPain":"yes"},
    "conditions":["asthma"],"history":{"surgeries":[{"procedure":"Amigdalectomía","anesthesiaType":null}]},
    "allergies":{"items":[{"substance":"Látex"}]},"medications":{"flags":["glp1"],"items":[{"name":"Demo"}]}}}"""

class FormsRemoteDataSourceTest {
    private class FakeTokenStorage : TokenStorage {
        override fun read(): String = "stored"

        override fun save(token: String) = Unit

        override fun clear() = Unit
    }

    private val server = MockWebServer()
    private lateinit var repository: FormsRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val apiClient = ApiClient(server.url("/").toString(), FakeTokenStorage()) {}
        repository = FormsRepositoryImpl(FormsRemoteDataSourceImpl(apiClient))
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun respond(body: String, code: Int = 200) {
        server.enqueue(MockResponse.Builder().code(code).body(body).build())
    }

    @Test
    fun listPreEvaluations_sendsTheQueryAndReadsThePage() = runBlocking {
        respond("""{"items":[$PRE_FORM],"total":1,"allTotal":7,"page":2,"pageSize":10,"totalPages":3}""")

        val page = repository.listPreEvaluations("ana", FormFilter.Pending, 2)

        assertEquals(7, page.allTotal)
        assertEquals(3, page.totalPages)
        assertEquals(listOf("a.pdf"), page.items.single().attachmentKeys)
        val url = server.takeRequest().url
        assertEquals("/api/pre-evaluation-forms", url.encodedPath)
        assertEquals("ana", url.queryParameter("search"))
        assertEquals("pending_review", url.queryParameter("filter"))
        assertEquals("2", url.queryParameter("page"))
        assertEquals("10", url.queryParameter("pageSize"))
    }

    @Test
    fun actions_useTheServerRoutes() = runBlocking {
        respond(PRE_FORM)
        respond("""{"success":true}""")
        respond(PRE_FORM)
        respond("""{"patient":{"id":"u9","fullName":"Paciente Demo"},"form":$PRE_FORM}""")

        repository.preEvaluation("f1")
        repository.deletePreEvaluation("f1")
        repository.linkPreEvaluation("f1", "u1")
        val created = repository.createPatientFromPreEvaluation("f1")

        assertEquals("u9", created.patientId)
        val requests = List(4) { server.takeRequest() }
        assertEquals(
            listOf(
                "GET /api/pre-evaluation-forms/f1",
                "DELETE /api/pre-evaluation-forms/f1",
                "POST /api/pre-evaluation-forms/f1/link",
                "POST /api/pre-evaluation-forms/f1/create-patient",
            ),
            requests.map { "${it.method} ${it.url.encodedPath}" },
        )
        assertEquals("""{"patientId":"u1"}""", requests[2].body?.utf8())
    }

    @Test
    fun presurgical_listDetailAndReview() = runBlocking {
        respond("""{"items":[$PRESURGICAL],"total":1,"allTotal":1,"page":1,"pageSize":20,"totalPages":1}""")
        respond(PRESURGICAL)
        respond(PRESURGICAL)

        val listed = repository.listPresurgicals("", FormFilter.All, 1).items.single()
        repository.presurgical("p1")
        val reviewed = repository.reviewPresurgical("p1")

        assertEquals("yes", listed.answers.symptoms.chestPain)
        assertEquals("reviewed", reviewed.status)
        assertEquals("all", server.takeRequest().url.queryParameter("filter"))
        assertEquals("/api/presurgical-forms/p1", server.takeRequest().url.encodedPath)
        val review = server.takeRequest()
        assertEquals("POST /api/presurgical-forms/p1/review", "${review.method} ${review.url.encodedPath}")
    }

    @Test
    fun attachment_keepsTheBytesAndSendsTheSession() = runBlocking {
        val bytes = byteArrayOf(0x25, 0x50, 0x44, 0x46, -1, -40, 0, 127)
        server.enqueue(
            MockResponse.Builder()
                .addHeader("Content-Type", "application/pdf")
                .body(Buffer().write(bytes))
                .build(),
        )

        val attachment = repository.attachment("f1", "a.pdf")

        assertEquals("application/pdf", attachment.contentType)
        assertArrayEquals(bytes, attachment.bytes)
        val request = server.takeRequest()
        assertEquals("/api/pre-evaluation-forms/f1/attachments/a.pdf", request.url.encodedPath)
        assertEquals("Bearer stored", request.headers["Authorization"])
    }

    @Test
    fun serverMessage_isKept() = runBlocking {
        respond("""{"message":"Paciente no encontrado."}""", code = 400)

        val failure = runCatching { repository.linkPreEvaluation("f1", "u1") }.exceptionOrNull()

        assertEquals(AppError.Validation("Paciente no encontrado."), failure)
    }

    @Test
    fun unreadableAnswer_isAServerError() = runBlocking {
        respond("<html>")

        val failure = runCatching { repository.preEvaluation("f1") }.exceptionOrNull()

        assertEquals(AppError.Server, failure)
    }
}
