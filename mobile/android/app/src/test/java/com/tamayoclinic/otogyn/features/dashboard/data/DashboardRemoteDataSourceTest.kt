package com.tamayoclinic.otogyn.features.dashboard.data

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.core.session.TokenStorage
import com.tamayoclinic.otogyn.features.dashboard.data.remote.DashboardRemoteDataSourceImpl
import com.tamayoclinic.otogyn.features.dashboard.data.repository.DashboardRepositoryImpl
import com.tamayoclinic.otogyn.features.dashboard.domain.model.DashboardData
import com.tamayoclinic.otogyn.features.dashboard.domain.model.DashboardSummary
import com.tamayoclinic.otogyn.features.dashboard.domain.model.TodayAppointment
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class DashboardRemoteDataSourceTest {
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
    private lateinit var dataSource: DashboardRemoteDataSourceImpl
    private lateinit var repository: DashboardRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val apiClient = ApiClient(server.url("/").toString(), storage) { expirations.incrementAndGet() }
        dataSource = DashboardRemoteDataSourceImpl(apiClient)
        repository = DashboardRepositoryImpl(dataSource)
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun respond(body: String, code: Int = 200) {
        server.enqueue(MockResponse.Builder().code(code).body(body).build())
    }

    @Test
    fun summary_getsSummaryEndpoint() = runBlocking {
        respond(SUMMARY_JSON)

        val dto = dataSource.summary()

        assertEquals(6, dto.totalToday)
        assertEquals("10:30", dto.activeConsultationLabel)
        val sent = server.takeRequest()
        assertEquals("GET", sent.method)
        assertEquals("/api/dashboard/summary", sent.url.encodedPath)
        assertEquals("Bearer stored", sent.headers["Authorization"])
    }

    @Test
    fun todayAppointments_getsTodayEndpoint() = runBlocking {
        respond(APPOINTMENTS_JSON)

        val dto = dataSource.todayAppointments().single()

        assertEquals("a1", dto.id)
        assertEquals("Paciente Ficticio", dto.patientName)
        assertEquals("Consulta ORL", dto.serviceName)
        assertEquals("10:30 - 11:00", dto.timeLabel)
        assertEquals("scheduled", dto.status)
        assertEquals("Programada", dto.statusLabel)
        assertEquals(false, dto.isUrgent)
        val sent = server.takeRequest()
        assertEquals("GET", sent.method)
        assertEquals("/api/appointments/today", sent.url.encodedPath)
    }

    @Test
    fun load_combinesSummaryAndAppointments() = runBlocking {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when (request.url.encodedPath) {
                "/api/dashboard/summary" -> MockResponse.Builder().code(200).body(SUMMARY_JSON).build()
                "/api/appointments/today" -> MockResponse.Builder().code(200).body(APPOINTMENTS_JSON).build()
                else -> MockResponse.Builder().code(404).build()
            }
        }

        val data = repository.load()

        assertEquals(
            DashboardData(
                DashboardSummary(
                    totalToday = 6,
                    completedToday = 2,
                    pendingToday = 3,
                    urgentToday = 1,
                    activeConsultationLabel = "10:30",
                ),
                listOf(
                    TodayAppointment(
                        id = "a1",
                        patientName = "Paciente Ficticio",
                        serviceName = "Consulta ORL",
                        timeLabel = "10:30 - 11:00",
                        status = "scheduled",
                        statusLabel = "Programada",
                        isUrgent = false,
                    ),
                ),
            ),
            data,
        )
    }

    @Test
    fun invalidJson_throwsServer() = runBlocking {
        listOf("<html>", "{}", "", """{"totalToday":1}""").forEach { body ->
            respond(body)
            assertEquals(AppError.Server, runCatching { dataSource.summary() }.exceptionOrNull())
            respond(body)
            assertEquals(AppError.Server, runCatching { dataSource.todayAppointments() }.exceptionOrNull())
            // `load` makes both requests in parallel.
            respond(body)
            respond(body)
            assertEquals(AppError.Server, runCatching { repository.load() }.exceptionOrNull())
        }
    }

    @Test
    fun unauthorizedEndsSession() = runBlocking {
        respond("{}", code = 401)

        assertEquals(AppError.Unauthorized, runCatching { dataSource.summary() }.exceptionOrNull())
        assertNull(storage.token)
        assertEquals(1, expirations.get())
    }

    private companion object {
        const val SUMMARY_JSON =
            """{"totalToday":6,"completedToday":2,"pendingToday":3,"urgentToday":1,"activeConsultationLabel":"10:30"}"""
        const val APPOINTMENTS_JSON =
            """[{"id":"a1","patientId":"p1","serviceId":"s1","professionalId":null,"patientName":"Paciente Ficticio","serviceName":"Consulta ORL","startAt":"2026-06-19T15:30:00.000Z","endAt":"2026-06-19T16:00:00.000Z","timeLabel":"10:30 - 11:00","status":"scheduled","statusLabel":"Programada","isUrgent":false,"reason":null,"notes":null}]"""
    }
}
