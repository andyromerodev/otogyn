package com.tamayoclinic.otogyn.features.calendar.data

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.core.session.TokenStorage
import com.tamayoclinic.otogyn.features.calendar.data.remote.CalendarRemoteDataSourceImpl
import com.tamayoclinic.otogyn.features.calendar.data.repository.CalendarRepositoryImpl
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class CalendarRemoteDataSourceTest {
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
    private lateinit var dataSource: CalendarRemoteDataSourceImpl
    private lateinit var repository: CalendarRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val apiClient = ApiClient(server.url("/").toString(), storage) { expirations.incrementAndGet() }
        dataSource = CalendarRemoteDataSourceImpl(apiClient)
        repository = CalendarRepositoryImpl(dataSource)
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun respond(body: String, code: Int = 200) {
        server.enqueue(MockResponse.Builder().code(code).body(body).build())
    }

    @Test
    fun month_getsMonthEndpointWithDate() = runBlocking {
        respond(MONTH_JSON)

        val month = repository.month("2026-06-12")

        assertEquals("2026-06-12", month.selectedDate)
        assertEquals(2, month.days.last().appointmentsCount)
        val sent = server.takeRequest()
        assertEquals("GET", sent.method)
        assertEquals("/api/calendar/month", sent.url.encodedPath)
        assertEquals("2026-06-12", sent.url.queryParameter("date"))
        assertEquals("Bearer stored", sent.headers["Authorization"])
    }

    @Test
    fun day_getsDayEndpointWithDate() = runBlocking {
        respond(DAY_JSON)

        val day = repository.day("2026-06-12")

        assertEquals("2026-06-12", day.date)
        assertEquals("Paciente Ficticio", day.appointments.single().patientName)
        assertEquals("Reunión inventada", day.blockedSlots.single().reason)
        val sent = server.takeRequest()
        assertEquals("GET", sent.method)
        assertEquals("/api/calendar/day", sent.url.encodedPath)
        assertEquals("2026-06-12", sent.url.queryParameter("date"))
    }

    @Test
    fun invalidJson_throwsServer() = runBlocking {
        listOf("<html>", "{}", "", """{"selectedDate":"2026-06-12"}""").forEach { body ->
            respond(body)
            assertEquals(AppError.Server, runCatching { dataSource.month("2026-06-12") }.exceptionOrNull())
            respond(body)
            assertEquals(AppError.Server, runCatching { dataSource.day("2026-06-12") }.exceptionOrNull())
        }
    }

    @Test
    fun unauthorizedEndsSession() = runBlocking {
        respond("{}", code = 401)

        assertEquals(AppError.Unauthorized, runCatching { dataSource.month("2026-06-12") }.exceptionOrNull())
        assertNull(storage.token)
        assertEquals(1, expirations.get())
    }

    private companion object {
        const val MONTH_JSON =
            """{"monthStart":"2026-06-01","monthEnd":"2026-06-30","selectedDate":"2026-06-12","days":[{"date":"2026-06-01","dayOfMonth":1,"isCurrentMonth":true,"isToday":false,"hasAppointments":false,"appointmentsCount":0},{"date":"2026-06-12","dayOfMonth":12,"isCurrentMonth":true,"isToday":true,"hasAppointments":true,"appointmentsCount":2}]}"""
        const val DAY_JSON =
            """{"date":"2026-06-12","weekday":5,"isWorkday":true,"availabilityWindows":[{"startTime":"09:00","endTime":"13:00"}],"appointments":[{"id":"a1","patientName":"Paciente Ficticio","serviceName":"Consulta ORL","startAt":"2026-06-12T15:30:00.000Z","endAt":"2026-06-12T16:00:00.000Z","durationMinutes":30,"status":"confirmed","statusLabel":"Confirmada","isUrgent":true}],"blockedSlots":[{"id":"b1","startsAt":"2026-06-12T17:00:00.000Z","endsAt":"2026-06-12T17:30:00.000Z","reason":"Reunión inventada"}],"freeSlots":[{"startsAt":"2026-06-12T18:00:00.000Z","endsAt":"2026-06-12T18:30:00.000Z","durationMinutes":30}]}"""
    }
}
