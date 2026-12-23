package com.tamayoclinic.otogyn.features.auth.presentation

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.auth.domain.model.UserRole
import com.tamayoclinic.otogyn.features.auth.domain.model.UserSession
import com.tamayoclinic.otogyn.features.auth.domain.repository.AuthRepository
import com.tamayoclinic.otogyn.features.auth.domain.usecase.SignInUseCase
import com.tamayoclinic.otogyn.features.auth.presentation.login.LoginEffect
import com.tamayoclinic.otogyn.features.auth.presentation.login.LoginIntent
import com.tamayoclinic.otogyn.features.auth.presentation.login.LoginViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    private val session = UserSession("u1", "Demo", "demo@example.test", UserRole.Assistant)

    private class FakeAuthRepository(var answer: suspend () -> UserSession) : AuthRepository {
        val signIns = mutableListOf<Pair<String, String>>()

        override suspend fun signIn(email: String, password: String): UserSession {
            signIns += email to password
            return answer()
        }

        override suspend fun signOut() = Unit
        override fun hasStoredSession(): Boolean = false
        override suspend fun currentSession(): UserSession? = null
    }

    private val repository = FakeAuthRepository { session }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun filledViewModel() = LoginViewModel(SignInUseCase(repository)).apply {
        onIntent(LoginIntent.EmailChanged("  demo@example.test "))
        onIntent(LoginIntent.PasswordChanged("fake-password"))
    }

    private fun assertMessage(error: Exception, message: String) {
        repository.answer = { throw error }
        val viewModel = filledViewModel()

        viewModel.onIntent(LoginIntent.Submit)

        assertEquals(message, viewModel.state.value.error)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun submit_success_emitsSignedIn() = runTest {
        val viewModel = filledViewModel()

        viewModel.onIntent(LoginIntent.Submit)

        assertEquals(LoginEffect.SignedIn(session), withTimeoutOrNull(100) { viewModel.effects.first() })
        assertEquals(listOf("demo@example.test" to "fake-password"), repository.signIns)
        assertNull(viewModel.state.value.error)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun submit_success_clearsPassword() {
        val viewModel = filledViewModel()

        viewModel.onIntent(LoginIntent.Submit)

        assertEquals("", viewModel.state.value.password)
    }

    @Test
    fun submit_wrongCredentials_showsMessage() =
        assertMessage(AppError.Unauthorized, "Correo o contraseña incorrectos.")

    @Test
    fun submit_deactivatedUser_showsMessage() = assertMessage(
        AppError.Forbidden,
        "Tu usuario fue desactivado. Contacta a la doctora administradora.",
    )

    @Test
    fun submit_offline_showsMessage() =
        assertMessage(AppError.Network, "Sin conexión. Revisa tu internet e inténtalo de nuevo.")

    @Test
    fun submit_validationError_showsFixedMessage() = assertMessage(
        AppError.Validation("Too many requests."),
        "No se pudo iniciar sesión. Revisa el correo e inténtalo en unos segundos.",
    )

    @Test
    fun submit_serverError_showsMessage() =
        assertMessage(AppError.Server, "Ocurrió un error en el servidor. Inténtalo de nuevo.")

    @Test
    fun submit_unexpectedError_showsMessage() =
        assertMessage(IllegalStateException(), "Ocurrió un error en el servidor. Inténtalo de nuevo.")

    @Test
    fun submit_twice_callsUseCaseOnce() = runTest {
        val gate = CompletableDeferred<UserSession>()
        repository.answer = { gate.await() }
        val viewModel = filledViewModel()

        viewModel.onIntent(LoginIntent.Submit)
        viewModel.onIntent(LoginIntent.Submit)

        assertTrue(viewModel.state.value.isLoading)
        assertEquals(1, repository.signIns.size)
        gate.complete(session)
    }
}
