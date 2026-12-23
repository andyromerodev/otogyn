package com.tamayoclinic.otogyn.app

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.session.TokenStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppContainerTest {
    private val server = MockWebServer()
    private val storage = object : TokenStorage {
        private var token: String? = "t1"
        override fun read(): String? = token
        override fun save(token: String) {
            this.token = token
        }

        override fun clear() {
            token = null
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        server.start()
    }

    @After
    fun tearDown() {
        server.close()
        Dispatchers.resetMain()
    }

    @Test
    fun unauthorizedRequest_reachesTheRootAsAnExpiredSession() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .body("""{"userId":"u1","role":"assistant","email":"demo@example.test","name":"Demo"}""")
                .build(),
        )
        server.enqueue(MockResponse.Builder().code(401).build())
        val container = AppContainer(server.url("/").toString(), storage)
        val viewModel = container.appRootViewModel()
        viewModel.onIntent(AppRootIntent.Start)
        withTimeout(5_000) { viewModel.state.first { it is AppRootState.SignedIn } }

        val failure = runCatching { container.auth.getCurrentSession() }.exceptionOrNull()

        assertEquals(AppError.Unauthorized, failure)
        val state = withTimeout(5_000) { viewModel.state.first { it is AppRootState.SignedOut } }
        assertEquals(AppRootState.SignedOut("Tu sesión venció. Vuelve a entrar."), state)
    }
}
