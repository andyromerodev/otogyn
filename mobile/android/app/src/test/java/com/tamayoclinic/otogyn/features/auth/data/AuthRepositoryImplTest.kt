package com.tamayoclinic.otogyn.features.auth.data

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.core.session.TokenStorage
import com.tamayoclinic.otogyn.features.auth.data.remote.AuthRemoteDataSourceImpl
import com.tamayoclinic.otogyn.features.auth.data.repository.AuthRepositoryImpl
import com.tamayoclinic.otogyn.features.auth.domain.model.UserRole
import com.tamayoclinic.otogyn.features.auth.domain.model.UserSession
import java.security.KeyStoreException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class AuthRepositoryImplTest {
    private class FakeTokenStorage(var token: String? = null) : TokenStorage {
        var saveError: Exception? = null

        override fun read(): String? = token
        override fun save(token: String) {
            saveError?.let { throw it }
            this.token = token
        }

        override fun clear() {
            token = null
        }
    }

    private val server = MockWebServer()
    private val storage = FakeTokenStorage()
    private lateinit var repository: AuthRepositoryImpl

    @Before
    fun setUp() {
        server.start()
        val apiClient = ApiClient(server.url("/").toString(), storage) {}
        repository = AuthRepositoryImpl(AuthRemoteDataSourceImpl(apiClient), storage)
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun respond(code: Int = 200, body: String = "{}", token: String? = null) {
        val response = MockResponse.Builder().code(code).body(body)
        if (token != null) response.addHeader("set-auth-token", token)
        server.enqueue(response.build())
    }

    private fun sessionJson(role: String = "admin_doctor") =
        """{"userId":"u1","organizationId":"o1","role":"$role","email":"demo@example.test","name":"Demo"}"""

    private fun failureOf(block: suspend () -> Unit): Throwable? =
        runCatching { runBlocking { block() } }.exceptionOrNull()

    private fun signIn() = runBlocking { repository.signIn("demo@example.test", "fake-password") }

    private fun signInFailure() = failureOf { repository.signIn("demo@example.test", "fake-password") }

    @Test
    fun signIn_savesTokenAndReturnsSession() {
        respond(token = "abc.def%3D")
        respond(body = sessionJson())

        val session = signIn()

        assertEquals(UserSession("u1", "Demo", "demo@example.test", UserRole.AdminDoctor), session)
        assertEquals("abc.def%3D", storage.token)
        val login = server.takeRequest()
        assertEquals("POST", login.method)
        assertEquals("/api/auth/sign-in/email", login.url.encodedPath)
        assertNull(login.headers["Authorization"])
        assertEquals(
            Json.parseToJsonElement(
                """{"email":"demo@example.test","password":"fake-password","rememberMe":true}""",
            ),
            Json.parseToJsonElement(login.body!!.utf8()),
        )
        val context = server.takeRequest()
        assertEquals("/api/auth/session-context", context.url.encodedPath)
        assertEquals("Bearer abc.def%3D", context.headers["Authorization"])
    }

    @Test
    fun signIn_withoutTokenHeader_throwsServer() {
        respond()

        assertEquals(AppError.Server, signInFailure())
        assertNull(storage.token)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun signIn_wrongCredentials_throwsUnauthorized() {
        respond(code = 401, body = """{"message":"Invalid email or password"}""")

        assertEquals(AppError.Unauthorized, signInFailure())
    }

    @Test
    fun signIn_whenSessionContextFails_clearsToken() {
        respond(token = "t1")
        respond(code = 403, body = """{"statusMessage":"User account is deactivated."}""")

        assertEquals(AppError.Forbidden, signInFailure())
        assertNull(storage.token)
    }

    @Test
    fun signIn_withInvalidSessionJson_throwsServerAndClearsToken() {
        respond(token = "t1")
        respond(body = "<html>")

        assertEquals(AppError.Server, signInFailure())
        assertNull(storage.token)
    }

    @Test
    fun signIn_withUnknownRole_throwsServerAndClearsToken() {
        respond(token = "t1")
        respond(body = sessionJson(role = "patient"))

        assertEquals(AppError.Server, signInFailure())
        assertNull(storage.token)
    }

    @Test
    fun signIn_whenTokenCannotBeSaved_throwsServer() {
        storage.saveError = KeyStoreException("unavailable")
        respond(token = "t1")

        assertEquals(AppError.Server, signInFailure())
        assertEquals(1, server.requestCount)
    }

    @Test
    fun signOut_clearsToken_evenWhenServerFails() {
        storage.token = "t1"
        respond(code = 500)

        assertNull(failureOf { repository.signOut() })
        assertNull(storage.token)
        assertEquals("/api/auth/sign-out", server.takeRequest().url.encodedPath)
    }

    @Test
    fun hasStoredSession_followsTheStoredToken() {
        assertEquals(false, repository.hasStoredSession())
        storage.token = "t1"
        assertEquals(true, repository.hasStoredSession())
    }

    @Test
    fun currentSession_withoutToken_returnsNull_withoutCallingServer() {
        assertNull(runBlocking { repository.currentSession() })
        assertEquals(0, server.requestCount)
    }

    @Test
    fun currentSession_withToken_returnsSession() {
        storage.token = "t1"
        respond(body = sessionJson(role = "assistant"))

        assertEquals(UserRole.Assistant, runBlocking { repository.currentSession() }?.role)
    }
}
