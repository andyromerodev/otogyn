package com.tamayoclinic.otogyn.app

import androidx.lifecycle.viewModelScope
import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.mvi.MviViewModel
import com.tamayoclinic.otogyn.features.auth.domain.usecase.GetCurrentSessionUseCase
import com.tamayoclinic.otogyn.features.auth.domain.usecase.HasStoredSessionUseCase
import com.tamayoclinic.otogyn.features.auth.domain.usecase.SignOutUseCase
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

private const val EXPIRED_MESSAGE = "Tu sesión venció. Vuelve a entrar."
private const val DEACTIVATED_MESSAGE =
    "Tu usuario fue desactivado. Contacta a la doctora administradora."
private const val OFFLINE_ERROR = "Sin conexión. Revisa tu internet e inténtalo de nuevo."
private const val SERVER_ERROR = "Ocurrió un error en el servidor. Inténtalo de nuevo."

class AppRootViewModel(
    private val getCurrentSession: GetCurrentSessionUseCase,
    private val hasStoredSession: HasStoredSessionUseCase,
    private val signOut: SignOutUseCase,
    private val sessionExpired: Flow<Unit>,
) : MviViewModel<AppRootState, AppRootIntent, Nothing>(AppRootState.Loading) {
    private var started = false

    override fun onIntent(intent: AppRootIntent) {
        when (intent) {
            AppRootIntent.Start -> start()
            AppRootIntent.Retry -> retry()
            is AppRootIntent.SignedIn -> setState { AppRootState.SignedIn(intent.session) }
            // An expiry that got here first keeps its message.
            AppRootIntent.SignedOut -> setState {
                if (this is AppRootState.SignedOut) this else AppRootState.SignedOut()
            }
        }
    }

    private fun start() {
        if (started) return
        started = true
        viewModelScope.launch { sessionExpired.collect { onSessionExpired() } }
        load()
    }

    private fun retry() {
        if (state.value !is AppRootState.Failed) return
        setState { AppRootState.Loading }
        load()
    }

    private fun load() {
        viewModelScope.launch {
            val next = try {
                getCurrentSession()?.let(AppRootState::SignedIn) ?: AppRootState.SignedOut()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                stateFor(error)
            }
            setState { next }
        }
    }

    private suspend fun stateFor(error: Exception): AppRootState = when (error) {
        AppError.Unauthorized -> AppRootState.SignedOut(EXPIRED_MESSAGE)
        AppError.Forbidden -> {
            // Retrying cannot help a deactivated user, so the token goes too.
            signOut()
            AppRootState.SignedOut(DEACTIVATED_MESSAGE)
        }
        AppError.Network -> AppRootState.Failed(OFFLINE_ERROR)
        else -> AppRootState.Failed(SERVER_ERROR)
    }

    /**
     * Only a signed in user can lose the session: a 401 during a login must not show the message.
     * A login newer than the rejected request has a token again and stays.
     */
    private fun onSessionExpired() {
        if (state.value !is AppRootState.SignedIn || hasStoredSession()) return
        setState { AppRootState.SignedOut(EXPIRED_MESSAGE) }
    }
}
