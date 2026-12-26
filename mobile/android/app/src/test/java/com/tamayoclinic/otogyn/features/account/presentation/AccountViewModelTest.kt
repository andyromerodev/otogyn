package com.tamayoclinic.otogyn.features.account.presentation

import com.tamayoclinic.otogyn.app.FakeAuthRepository
import com.tamayoclinic.otogyn.app.testSession
import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.auth.domain.model.UserRole
import com.tamayoclinic.otogyn.features.auth.domain.usecase.SignOutUseCase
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AccountViewModelTest {
    private val repository = FakeAuthRepository().apply { hasToken = true }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(role: UserRole = UserRole.Assistant) =
        AccountViewModel(testSession.copy(role = role), SignOutUseCase(repository))

    private suspend fun AccountViewModel.nextEffect() = withTimeoutOrNull(100) { effects.first() }

    @Test
    fun state_showsSessionData() {
        assertEquals(
            AccountState("Demo", "demo@example.test", "Asistente"),
            viewModel().state.value,
        )
        // The finances flag has its own test.
        assertEquals("Doctora administradora", viewModel(UserRole.AdminDoctor).state.value.roleLabel)
    }

    @Test
    fun finances_areOfferedOnlyToTheAdminDoctor() {
        assertFalse(viewModel(UserRole.Assistant).state.value.showsFinances)
        assertTrue(viewModel(UserRole.AdminDoctor).state.value.showsFinances)
    }

    @Test
    fun openFinances_emitsTheEffectOnlyForTheAdminDoctor() = runTest {
        val assistant = viewModel(UserRole.Assistant)
        assistant.onIntent(AccountIntent.OpenFinances)
        assertEquals(null, assistant.nextEffect())

        val doctor = viewModel(UserRole.AdminDoctor)
        doctor.onIntent(AccountIntent.OpenFinances)
        assertEquals(AccountEffect.OpenFinances, doctor.nextEffect())
    }

    @Test
    fun openForms_emitsTheEffectForEveryRole() = runTest {
        UserRole.entries.forEach { role ->
            val viewModel = viewModel(role)
            viewModel.onIntent(AccountIntent.OpenForms)
            assertEquals(AccountEffect.OpenForms, viewModel.nextEffect())
        }
    }

    @Test
    fun signOut_emitsSignedOut() = runTest {
        val viewModel = viewModel()

        viewModel.onIntent(AccountIntent.SignOut)

        assertEquals(AccountEffect.SignedOut, viewModel.nextEffect())
        assertEquals(1, repository.signOutCalls)
    }

    @Test
    fun signOut_whenServerFails_stillEmitsSignedOut() = runTest {
        repository.signOutAnswer = { throw AppError.Server }
        val viewModel = viewModel()

        viewModel.onIntent(AccountIntent.SignOut)

        assertEquals(AccountEffect.SignedOut, viewModel.nextEffect())
    }

    @Test
    fun signOut_twice_callsUseCaseOnce() {
        val gate = CompletableDeferred<Unit>()
        repository.signOutAnswer = { gate.await() }
        val viewModel = viewModel()

        viewModel.onIntent(AccountIntent.SignOut)
        viewModel.onIntent(AccountIntent.SignOut)

        assertTrue(viewModel.state.value.isSigningOut)
        assertEquals(1, repository.signOutCalls)
        gate.complete(Unit)
    }
}
