package com.tamayoclinic.otogyn.features.appointments.data

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.core.session.TokenStorage
import com.tamayoclinic.otogyn.features.appointments.data.remote.AppointmentRemoteDataSourceImpl
import com.tamayoclinic.otogyn.features.appointments.data.repository.AppointmentRepositoryImpl
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDraft
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentFilter
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentQuery
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentStatus
import com.tamayoclinic.otogyn.features.appointments.domain.model.PatientOption
import com.tamayoclinic.otogyn.features.appointments.domain.model.Service
import com.tamayoclinic.otogyn.features.appointments.domain.model.Slot
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class AppointmentRemoteDataSourceTest {
    private class FakeTokenStorage(var token: String? = "stored") : TokenStorage {
        @Synchronized
        override fun read(): String? = token

        @Synchronized
        override fun save(token: String) {
            this.token = token
        }

        @Synchronized
        override fun clear() {
            token = null
        }
    }

    private val server = MockWebServer()
    private val storage = FakeTokenStorage()
    private val expirations = AtomicInteger()
    private lateinit var dataSource: AppointmentRemoteDataSourceImpl
    private lateinit var repository: AppointmentRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val apiClient = ApiClient(server.url("/").toString(), storage) { expirations.incrementAndGet() }
        dataSource = AppointmentRemoteDataSourceImpl(apiClient)
        repository = AppointmentRepositoryImpl(dataSource)
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun respond(body: String, code: Int = 200) {
        server.enqueue(MockResponse.Builder().code(code).body(body).build())
    }

    @Test
    fun list_sendsQuery() = runBlocking {
        respond(PAGE_JSON)

        val page = repository.list(
            AppointmentQuery(search = "Peña & Núñez+", filter = AppointmentFilter.CurrentWeek, page = 2),
        )

        assertEquals("a1", page.items.single().id)
        assertEquals(30, page.allTotal)
        assertEquals(2, page.page)
        val sent = server.takeRequest()
        assertEquals("GET", sent.method)
        assertEquals("/api/appointments", sent.url.encodedPath)
        assertEquals("Bearer stored", sent.headers["Authorization"])
        assertEquals("Peña & Núñez+", sent.url.queryParameter("search"))
        assertEquals("current_week", sent.url.queryParameter("filter"))
        assertEquals("2", sent.url.queryParameter("page"))
        assertEquals("20", sent.url.queryParameter("pageSize"))
        assertEquals(
            "search=Pe%C3%B1a%20%26%20N%C3%BA%C3%B1ez%2B&filter=current_week&page=2&pageSize=20",
            sent.url.encodedQuery,
        )
    }

    @Test
    fun list_sendsEveryFilterName() = runBlocking {
        val expected = listOf("all", "today", "current_week", "last_week", "current_month", "last_month")
        AppointmentFilter.entries.zip(expected).forEach { (filter, value) ->
            respond(PAGE_JSON)
            repository.list(AppointmentQuery(filter = filter))
            assertEquals(value, server.takeRequest().url.queryParameter("filter"))
        }
    }

    @Test
    fun detail_getsById() = runBlocking {
        respond(DETAIL_JSON)

        val detail = repository.get("a1")

        assertEquals("a1", detail.id)
        assertEquals(AppointmentStatus.Confirmed, detail.status)
        assertEquals("Confirmada", detail.statusLabel)
        assertEquals(150.5, detail.agreedPrice)
        val sent = server.takeRequest()
        assertEquals("GET", sent.method)
        assertEquals("/api/appointments/a1", sent.url.encodedPath)
    }

    @Test
    fun changeStatus_postsStatus() = runBlocking {
        respond("{}")

        repository.changeStatus("a1", AppointmentStatus.Confirmed)

        val sent = server.takeRequest()
        assertEquals("POST", sent.method)
        assertEquals("/api/appointments/a1/status", sent.url.encodedPath)
        assertEquals(
            Json.parseToJsonElement("""{"status":"confirmed"}"""),
            Json.parseToJsonElement(sent.body!!.utf8()),
        )
    }

    @Test
    fun cancel_postsToCancel() = runBlocking {
        respond("{}")

        repository.cancel("a1")

        val sent = server.takeRequest()
        assertEquals("POST", sent.method)
        assertEquals("/api/appointments/a1/cancel", sent.url.encodedPath)
    }

    @Test
    fun listPatients_sendsSearch() = runBlocking {
        respond("""[{"id":"p1","fullName":"Paciente Ficticio","phone":"900000000"}]""")

        val patients = repository.listPatients("ana")

        assertEquals(listOf(PatientOption("p1", "Paciente Ficticio")), patients)
        val sent = server.takeRequest()
        assertEquals("GET", sent.method)
        assertEquals("/api/appointments/patients", sent.url.encodedPath)
        assertEquals("ana", sent.url.queryParameter("search"))
        assertEquals("Bearer stored", sent.headers["Authorization"])
    }

    @Test
    fun listServices_sendsSearch() = runBlocking {
        respond(
            """[{"id":"s1","name":"Consulta ORL","defaultDurationMinutes":30,"price":120.5,"isActive":true}]""",
        )

        val services = repository.listServices("cons")

        assertEquals(listOf(Service("s1", "Consulta ORL", 30, 120.5, isActive = true)), services)
        val sent = server.takeRequest()
        assertEquals("GET", sent.method)
        assertEquals("/api/services", sent.url.encodedPath)
        assertEquals("cons", sent.url.queryParameter("search"))
    }

    @Test
    fun availableSlots_sendsQuery() = runBlocking {
        respond(
            """[{"startsAt":"2026-06-19T15:30:00.000Z","endsAt":"2026-06-19T16:00:00.000Z","durationMinutes":30}]""",
        )

        val slots = repository.availableSlots("s1", "2026-06-19", "a1")

        assertEquals(
            listOf(Slot("2026-06-19T15:30:00.000Z", "2026-06-19T16:00:00.000Z", 30)),
            slots,
        )
        val sent = server.takeRequest()
        assertEquals("GET", sent.method)
        assertEquals("/api/appointments/available-slots", sent.url.encodedPath)
        assertEquals("s1", sent.url.queryParameter("serviceId"))
        assertEquals("2026-06-19", sent.url.queryParameter("date"))
        assertEquals("a1", sent.url.queryParameter("excludeAppointmentId"))
    }

    @Test
    fun availableSlots_withoutExcludeOmitsParameter() = runBlocking {
        respond("""[]""")

        repository.availableSlots("s1", "2026-06-19", null)

        val sent = server.takeRequest()
        assertEquals("s1", sent.url.queryParameter("serviceId"))
        assertEquals("2026-06-19", sent.url.queryParameter("date"))
        assertNull(sent.url.queryParameter("excludeAppointmentId"))
    }

    @Test
    fun create_sendsTheWholeRecord() = runBlocking {
        respond("{}")

        repository.create(DRAFT)

        val sent = server.takeRequest()
        assertEquals("POST", sent.method)
        assertEquals("/api/appointments", sent.url.encodedPath)
        assertEquals(
            Json.parseToJsonElement(
                """{"patientId":"p1","serviceId":"s1","agreedPrice":150.5,"professionalId":"d1","startAt":"2026-06-19T09:00","isUrgent":true,"reason":"Motivo inventado","notes":"Nota inventada"}""",
            ),
            Json.parseToJsonElement(sent.body!!.utf8()),
        )
    }

    @Test
    fun update_patchesTheWholeRecordIncludingNulls() = runBlocking {
        respond("{}")

        repository.update("a1", DRAFT.copy(agreedPrice = null, professionalId = null, reason = null, notes = null))

        val sent = server.takeRequest()
        assertEquals("PATCH", sent.method)
        assertEquals("/api/appointments/a1", sent.url.encodedPath)
        assertEquals(
            Json.parseToJsonElement(
                """{"patientId":"p1","serviceId":"s1","agreedPrice":null,"professionalId":null,"startAt":"2026-06-19T09:00","isUrgent":true,"reason":null,"notes":null}""",
            ),
            Json.parseToJsonElement(sent.body!!.utf8()),
        )
    }

    @Test
    fun saveRejection_keepsItsMessage() = runBlocking {
        respond(
            """{"statusMessage":"No puede existir una cita que choque con otra cita activa."}""",
            code = 400,
        )

        val error = runCatching { repository.create(DRAFT) }.exceptionOrNull()

        assertEquals(
            AppError.Validation("No puede existir una cita que choque con otra cita activa."),
            error,
        )
    }

    @Test
    fun optionsInvalidJson_throwsServer() = runBlocking {
        listOf("<html>", "{}", "", """[{"id":"p1"}]""").forEach { body ->
            respond(body)
            assertEquals(AppError.Server, runCatching { repository.listPatients("") }.exceptionOrNull())
            respond(body)
            assertEquals(AppError.Server, runCatching { repository.listServices("") }.exceptionOrNull())
            respond(body)
            assertEquals(
                AppError.Server,
                runCatching { repository.availableSlots("s1", "2026-06-19", null) }.exceptionOrNull(),
            )
        }
    }

    @Test
    fun serverRejection_keepsItsMessage() = runBlocking {
        respond(
            """{"statusMessage":"Solo admin_doctor puede cambiar el estado de una cita completada."}""",
            code = 400,
        )

        val error = runCatching { repository.changeStatus("a1", AppointmentStatus.Completed) }
            .exceptionOrNull()

        assertEquals(
            AppError.Validation("Solo admin_doctor puede cambiar el estado de una cita completada."),
            error,
        )
    }

    @Test
    fun invalidJson_throwsServer() = runBlocking {
        listOf("<html>", "{}", "", """{"items":[]}""").forEach { body ->
            respond(body)
            assertEquals(AppError.Server, runCatching { repository.list(AppointmentQuery()) }.exceptionOrNull())
            respond(body)
            assertEquals(AppError.Server, runCatching { repository.get("a1") }.exceptionOrNull())
        }
    }

    @Test
    fun unauthorizedEndsSession() = runBlocking {
        respond("{}", code = 401)

        assertEquals(AppError.Unauthorized, runCatching { repository.get("a1") }.exceptionOrNull())
        assertNull(storage.token)
        assertEquals(1, expirations.get())
    }

    private companion object {
        const val PAGE_JSON =
            """{"items":[{"id":"a1","patientId":"p1","serviceId":"s1","professionalId":null,"patientName":"Paciente Ficticio","serviceName":"Consulta ORL","startAt":"2026-06-19T15:30:00.000Z","endAt":"2026-06-19T16:00:00.000Z","timeLabel":"10:30 - 11:00","status":"scheduled","statusLabel":"Programada","isUrgent":false,"reason":null,"notes":null,"paymentStatus":"pending","linkedPayment":null}],"total":21,"allTotal":30,"page":2,"pageSize":20,"totalPages":2}"""
        const val DETAIL_JSON =
            """{"id":"a1","patientId":"p1","serviceId":"s1","professionalId":null,"patientName":"Paciente Ficticio","serviceName":"Consulta ORL","startAt":"2026-06-19T15:30:00.000Z","endAt":"2026-06-19T16:00:00.000Z","timeLabel":"10:30 - 11:00","status":"confirmed","statusLabel":"Confirmada","isUrgent":false,"reason":null,"notes":null,"agreedPrice":150.5,"linkedPayment":null}"""
        val DRAFT = AppointmentDraft(
            patientId = "p1",
            serviceId = "s1",
            agreedPrice = 150.5,
            professionalId = "d1",
            startAt = "2026-06-19T09:00",
            isUrgent = true,
            reason = "Motivo inventado",
            notes = "Nota inventada",
        )
    }
}
