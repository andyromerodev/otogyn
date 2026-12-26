package com.tamayoclinic.otogyn.features.account.presentation

import androidx.lifecycle.viewModelScope
import com.tamayoclinic.otogyn.core.mvi.MviViewModel
import com.tamayoclinic.otogyn.features.auth.domain.model.UserRole
import com.tamayoclinic.otogyn.features.auth.domain.model.UserSession
import com.tamayoclinic.otogyn.features.auth.domain.usecase.SignOutUseCase
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

class AccountViewModel(session: UserSession, private val signOut: SignOutUseCase) :
    MviViewModel<AccountState, AccountIntent, AccountEffect>(
        AccountState(
            session.name,
            session.email,
            labelFor(session.role),
            showsFinances = session.role == UserRole.AdminDoctor,
        ),
    ) {
    override fun onIntent(intent: AccountIntent) {
        when (intent) {
            AccountIntent.SignOut -> performSignOut()
            AccountIntent.OpenFinances ->
                if (state.value.showsFinances) sendEffect(AccountEffect.OpenFinances)
            AccountIntent.OpenForms -> sendEffect(AccountEffect.OpenForms)
        }
    }

    private fun performSignOut() {
        if (state.value.isSigningOut) return
        setState { copy(isSigningOut = true) }

        viewModelScope.launch {
            try {
                signOut()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // Leaving the account does not depend on the server.
            }
            sendEffect(AccountEffect.SignedOut)
        }
    }
}

private fun labelFor(role: UserRole): String = when (role) {
    UserRole.AdminDoctor -> "Doctora administradora"
    UserRole.Assistant -> "Asistente"
}
