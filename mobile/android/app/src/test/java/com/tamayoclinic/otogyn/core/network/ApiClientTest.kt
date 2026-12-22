package com.tamayoclinic.otogyn.core.network

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.session.TokenStorage
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ApiClientTest {
    private class FakeTokenStorage(@Volatile var token: String? = null) : TokenStorage {
        override fun read(): String? = token
        override fun save(token: String) {
            this.token = token
        }

        override fun clear() {
            token = null
        }
    }

    private val server = MockWebServer()
    private val storage = FakeTokenStorage("t1")
    private var expiredCount = 0
    private lateinit var client: ApiClient

    @Before
    fun setUp() {
        server.start()
        client = ApiClient(server.url("/").toString(), storage) { expiredCount++ }
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun get(requiresAuth: Boolean = true) =
        ApiRequest(HttpMethod.GET, "/api/patients", requiresAuth = requiresAuth)

    private fun respond(code: Int, body: String = "{}", vararg headers: Pair<String, String>) {
        val response = MockResponse.Builder().code(code).body(body)
        headers.forEach { (name, value) -> response.addHeader(name, value) }
        server.enqueue(response.build())
    }

    private suspend fun errorFrom(request: ApiRequest = get()): AppError? =
        try {
            client.send(request)
            null
        } catch (error: AppError) {
            error
        }

    @Test
    fun sendsBearerToken_whenRequiresAuth() = runBlocking {
        respond(200, """{"ok":true}""", "Set-Auth-Token" to "signed.token")

        val response = client.send(
            ApiRequest(HttpMethod.PATCH, "/api/patients/1", mapOf("q" to "a b&c"), """{"a":1}"""),
        )

        val sent = server.takeRequest()
        assertEquals("Bearer t1", sent.headers["Authorization"])
        assertEquals("PATCH", sent.method)
        assertEquals("/api/patients/1", sent.url.encodedPath)
        assertEquals("a b&c", sent.url.queryParameter("q"))
        assertEquals("""{"a":1}""", sent.body?.utf8())
        assertTrue(sent.headers["Content-Type"].orEmpty().startsWith("application/json"))
        assertEquals("""{"ok":true}""", response.body)
        assertEquals("signed.token", response.headers["set-auth-token"])
    }

    @Test
    fun omitsToken_whenAuthNotRequired() = runBlocking {
        respond(401, """{"message":"Invalid email or password"}""")

        val error = errorFrom(get(requiresAuth = false))

        assertNull(server.takeRequest().headers["Authorization"])
        assertEquals(AppError.Unauthorized, error)
        assertEquals("t1", storage.token)
        assertEquals(0, expiredCount)
    }

    @Test
    fun mapsStatusCodes() = runBlocking {
        val expected = listOf(
            401 to AppError.Unauthorized,
            403 to AppError.Forbidden,
            404 to AppError.NotFound,
            400 to AppError.Validation("bad"),
            422 to AppError.Validation("bad"),
            500 to AppError.Server,
        )

        expected.forEach { (code, error) ->
            storage.token = "t1"
            respond(code, """{"statusMessage":"bad"}""")
            assertEquals("status $code", error, errorFrom())
        }
        respond(400, "<html>")
        assertEquals("invalid JSON", AppError.Server, errorFrom())
    }

    @Test
    fun validationMessage_usesStatusMessage_thenMessage() = runBlocking {
        respond(400, """{"statusMessage":"phone: Too short","message":"other"}""")
        respond(400, """{"message":"Invalid email or password"}""")

        assertEquals(AppError.Validation("phone: Too short"), errorFrom())
        assertEquals(AppError.Validation("Invalid email or password"), errorFrom())
    }

    @Test
    fun noConnection_mapsToNetwork() = runBlocking {
        server.close()

        assertEquals(AppError.Network, errorFrom())
        assertEquals("t1", storage.token)
        assertEquals(0, expiredCount)
    }

    @Test
    fun cancellation_isNotMappedToNetwork() = runBlocking {
        server.enqueue(MockResponse.Builder().headersDelay(10, TimeUnit.SECONDS).build())
        var thrown: Throwable? = null
        val job = launch(Dispatchers.Default) {
            try {
                client.send(get())
            } catch (error: Throwable) {
                thrown = error
                throw error
            }
        }
        assertNotNull(server.takeRequest(5, TimeUnit.SECONDS))

        withTimeout(2_000) { job.cancelAndJoin() }

        assertTrue("was $thrown", thrown is CancellationException)
    }

    @Test
    fun unauthorized_clearsTokenAndNotifies() = runBlocking {
        respond(401)

        assertEquals(AppError.Unauthorized, errorFrom())
        assertNull(storage.token)
        assertEquals(1, expiredCount)
    }

    @Test
    fun unauthorized_fromOldToken_keepsNewToken() = runBlocking {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                storage.save("t2")
                return MockResponse.Builder().code(401).build()
            }
        }

        assertEquals(AppError.Unauthorized, errorFrom())
        assertEquals("Bearer t1", server.takeRequest().headers["Authorization"])
        assertEquals("t2", storage.token)
        assertEquals(0, expiredCount)
    }

    @Test
    fun doesNotSendCookies() = runBlocking {
        respond(200, "{}", "Set-Cookie" to "session=abc; Path=/")
        respond(200)

        client.send(get())
        client.send(get())

        server.takeRequest()
        assertNull(server.takeRequest().headers["Cookie"])
    }
}
