package com.tamayoclinic.otogyn.features.auth.presentation.login

import androidx.lifecycle.viewModelScope
import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.mvi.MviViewModel
import com.tamayoclinic.otogyn.features.auth.domain.usecase.SignInUseCase
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

private const val SERVER_ERROR = "Ocurrió un error en el servidor. Inténtalo de nuevo."

class LoginViewModel(private val signIn: SignInUseCase) :
    MviViewModel<LoginState, LoginIntent, LoginEffect>(LoginState()) {
    override fun onIntent(intent: LoginIntent) {
        when (intent) {
            is LoginIntent.EmailChanged -> setState { copy(email = intent.value) }
            is LoginIntent.PasswordChanged -> setState { copy(password = intent.value) }
            LoginIntent.Submit -> submit()
        }
    }

    private fun submit() {
        val current = state.value
        if (current.isLoading) return
        setState { copy(isLoading = true, error = null) }

        viewModelScope.launch {
            try {
                val session = signIn(current.email, current.password)
                setState { copy(isLoading = false) }
                sendEffect(LoginEffect.SignedIn(session))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                setState { copy(isLoading = false, error = messageFor(error)) }
            }
        }
    }

    private fun messageFor(error: Exception): String = when (error) {
        AppError.Unauthorized -> "Correo o contraseña incorrectos."
        AppError.Forbidden -> "Tu usuario fue desactivado. Contacta a la doctora administradora."
        AppError.Network -> "Sin conexión. Revisa tu internet e inténtalo de nuevo."
        is AppError.Validation -> error.message
        else -> SERVER_ERROR
    }
}
