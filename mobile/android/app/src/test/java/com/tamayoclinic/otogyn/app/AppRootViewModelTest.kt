package com.tamayoclinic.otogyn.app

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.session.SessionManager
import com.tamayoclinic.otogyn.features.auth.domain.usecase.GetCurrentSessionUseCase
import com.tamayoclinic.otogyn.features.auth.domain.usecase.HasStoredSessionUseCase
import com.tamayoclinic.otogyn.features.auth.domain.usecase.SignOutUseCase
import kotlin.concurrent.thread
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private const val EXPIRED = "Tu sesión venció. Vuelve a entrar."

@OptIn(ExperimentalCoroutinesApi::class)
class AppRootViewModelTest {
    private val repository = FakeAuthRepository()
    private val sessionManager = SessionManager()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = AppRootViewModel(
        GetCurrentSessionUseCase(repository),
        HasStoredSessionUseCase(repository),
        SignOutUseCase(repository),
        sessionManager.expired,
    )

    private fun started() = viewModel().apply { onIntent(AppRootIntent.Start) }

    /** What ApiClient does on a 401: it clears the token and then notifies. */
    private fun expire() {
        repository.hasToken = false
        sessionManager.notifyExpired()
    }

    @Test
    fun init_doesNoWork() {
        val viewModel = viewModel()

        assertEquals(AppRootState.Loading, viewModel.state.value)
        assertEquals(0, repository.currentSessionCalls)
    }

    @Test
    fun start_withoutToken_isSignedOut() {
        assertEquals(AppRootState.SignedOut(), started().state.value)
    }

    @Test
    fun start_withValidToken_isSignedIn() {
        repository.hasToken = true

        assertEquals(AppRootState.SignedIn(testSession), started().state.value)
    }

    @Test
    fun start_twice_loadsOnce() {
        val viewModel = started()

        viewModel.onIntent(AppRootIntent.Start)

        assertEquals(1, repository.currentSessionCalls)
    }

    @Test
    fun start_offlineWithToken_isFailed_andRetryWorks() {
        repository.hasToken = true
        repository.currentSessionAnswer = { throw AppError.Network }

        val viewModel = started()

        assertEquals(
            AppRootState.Failed("Sin conexión. Revisa tu internet e inténtalo de nuevo."),
            viewModel.state.value,
        )
        assertTrue(repository.hasToken)
        assertEquals(0, repository.signOutCalls)

        repository.currentSessionAnswer = { testSession }
        viewModel.onIntent(AppRootIntent.Retry)

        assertEquals(AppRootState.SignedIn(testSession), viewModel.state.value)
    }

    @Test
    fun start_serverError_isFailed() {
        repository.hasToken = true
        repository.currentSessionAnswer = { throw AppError.Server }

        assertEquals(
            AppRootState.Failed("Ocurrió un error en el servidor. Inténtalo de nuevo."),
            started().state.value,
        )
    }

    @Test
    fun start_unauthorized_isSignedOut() {
        repository.hasToken = true
        repository.currentSessionAnswer = {
            expire()
            throw AppError.Unauthorized
        }

        assertEquals(AppRootState.SignedOut(EXPIRED), started().state.value)
    }

    @Test
    fun start_deactivatedUser_signsOutWithMessage() {
        repository.hasToken = true
        repository.currentSessionAnswer = { throw AppError.Forbidden }

        val viewModel = started()

        assertEquals(
            AppRootState.SignedOut("Tu usuario fue desactivado. Contacta a la doctora administradora."),
            viewModel.state.value,
        )
        assertEquals(1, repository.signOutCalls)
    }

    @Test
    fun sessionExpired_showsMessage() {
        repository.hasToken = true
        val viewModel = started()

        expire()

        assertEquals(AppRootState.SignedOut(EXPIRED), viewModel.state.value)
    }

    @Test
    fun sessionExpired_fromBackgroundThread_showsMessage() {
        repository.hasToken = true
        val viewModel = started()

        thread { expire() }.join()

        assertEquals(AppRootState.SignedOut(EXPIRED), viewModel.state.value)
    }

    @Test
    fun sessionExpired_whileSignedOut_showsNoMessage() {
        val viewModel = started()

        // A 401 from session-context during a login.
        expire()

        assertEquals(AppRootState.SignedOut(), viewModel.state.value)
    }

    @Test
    fun sessionExpired_afterNewerLogin_staysSignedIn() {
        repository.hasToken = true
        val viewModel = started()

        sessionManager.notifyExpired()

        assertEquals(AppRootState.SignedIn(testSession), viewModel.state.value)
    }

    @Test
    fun signedInAndSignedOut_changeTheState() {
        val viewModel = started()

        repository.hasToken = true
        viewModel.onIntent(AppRootIntent.SignedIn(testSession))
        assertEquals(AppRootState.SignedIn(testSession), viewModel.state.value)

        viewModel.onIntent(AppRootIntent.SignedOut)
        assertEquals(AppRootState.SignedOut(), viewModel.state.value)
    }

    @Test
    fun signedOut_afterExpiry_keepsMessage() {
        repository.hasToken = true
        val viewModel = started()
        expire()

        viewModel.onIntent(AppRootIntent.SignedOut)

        assertEquals(AppRootState.SignedOut(EXPIRED), viewModel.state.value)
    }
}
