package com.tamayoclinic.otogyn.features.patients.data

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.core.session.TokenStorage
import com.tamayoclinic.otogyn.features.patients.data.remote.PatientRemoteDataSourceImpl
import com.tamayoclinic.otogyn.features.patients.data.repository.PatientRepositoryImpl
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientFilter
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientInput
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class PatientRemoteDataSourceTest {
    private class FakeTokenStorage : TokenStorage {
        override fun read(): String? = "t1"
        override fun save(token: String) = Unit
        override fun clear() = Unit
    }

    private val server = MockWebServer()
    private lateinit var repository: PatientRepositoryImpl

    private val input = PatientInput(
        fullName = "Paciente Ficticio",
        phone = "900000000",
        email = null,
        birthDate = null,
        documentId = null,
        administrativeNotes = null,
        isUrgent = false,
    )

    @Before
    fun setUp() {
        server.start()
        val apiClient = ApiClient(server.url("/").toString(), FakeTokenStorage()) {}
        repository = PatientRepositoryImpl(PatientRemoteDataSourceImpl(apiClient))
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun respond(body: String) {
        server.enqueue(MockResponse.Builder().code(200).body(body).build())
    }

    private fun patientJson() =
        """{"id":"p1","organizationId":"o1","fullName":"Paciente Ficticio","phone":"900000000",
            "email":null,"birthDate":null,"documentId":null,"administrativeNotes":null,
            "isUrgent":false,"createdAt":"2026-01-01T00:00:00.000Z","deletedAt":null}"""

    private fun sentBody() = Json.parseToJsonElement(server.takeRequest().body!!.utf8()).jsonObject

    @Test
    fun list_sendsQuery() = runBlocking {
        respond("""{"items":[],"total":0,"allTotal":7,"page":2,"pageSize":20,"totalPages":2}""")

        val page = repository.list("Peña & Núñez+", PatientFilter.FollowUp, 2)

        val sent = server.takeRequest()
        assertEquals("GET", sent.method)
        assertEquals("/api/patients", sent.url.encodedPath)
        assertEquals("Peña & Núñez+", sent.url.queryParameter("search"))
        assertEquals(
            "search=Pe%C3%B1a%20%26%20N%C3%BA%C3%B1ez%2B&filter=follow_up&page=2&pageSize=20",
            sent.url.encodedQuery,
        )
        assertEquals(7, page.allTotal)
        assertEquals(2, page.page)
    }

    @Test
    fun list_sendsEveryFilterName()= runBlocking {
        val expected = listOf("all", "today", "urgent", "follow_up")
        PatientFilter.entries.zip(expected).forEach { (filter, value) ->
            respond("""{"items":[],"total":0,"allTotal":0,"page":1,"pageSize":20,"totalPages":1}""")
            repository.list("", filter, 1)
            assertEquals(value, server.takeRequest().url.queryParameter("filter"))
        }
    }

    @Test
    fun detail_getsById(): Unit = runBlocking {
        respond(patientJson())

        assertEquals("p1", repository.detail("p1").id)

        val sent = server.takeRequest()
        assertEquals("GET", sent.method)
        assertEquals("/api/patients/p1", sent.url.encodedPath)
    }

    @Test
    fun create_postsToCollection() = runBlocking {
        respond(patientJson())

        repository.create(input)

        val sent = server.takeRequest()
        assertEquals("POST", sent.method)
        assertEquals("/api/patients", sent.url.encodedPath)
    }

    @Test
    fun update_sendsEveryField() = runBlocking {
        respond(patientJson())
        respond(patientJson())

        repository.update(
            "p1",
            input.copy(
                email = "ficticio@example.test",
                birthDate = LocalDate.of(1990, 3, 1),
                documentId = "DOC-1",
                administrativeNotes = "seguimiento",
                isUrgent = true,
            ),
        )
        repository.update("p1", input)

        val first = server.takeRequest()
        assertEquals("PATCH", first.method)
        assertEquals("/api/patients/p1", first.url.encodedPath)
        assertEquals(
            Json.parseToJsonElement(
                """{"fullName":"Paciente Ficticio","phone":"900000000","email":"ficticio@example.test",
                    "birthDate":"1990-03-01","documentId":"DOC-1","administrativeNotes":"seguimiento",
                    "isUrgent":true}""",
            ),
            Json.parseToJsonElement(first.body!!.utf8()),
        )
        val empty = sentBody()
        assertEquals(7, empty.size)
        listOf("email", "birthDate", "documentId", "administrativeNotes").forEach {
            assertEquals(JsonNull, empty[it])
        }
        assertEquals(JsonPrimitive(false), empty["isUrgent"])
    }

    @Test
    fun invalidJson_throwsServer() = runBlocking {
        val calls = listOf<suspend () -> Any>(
            { repository.list("", PatientFilter.All, 1) },
            { repository.detail("p1") },
            { repository.create(input) },
            { repository.update("p1", input) },
        )
        calls.forEach { call ->
            listOf("<html>", "{}", "", """{"id":"p1","fullName":"Paciente"}""").forEach { body ->
                respond(body)
                assertEquals(AppError.Server, runCatching { call() }.exceptionOrNull())
            }
        }
    }
}
