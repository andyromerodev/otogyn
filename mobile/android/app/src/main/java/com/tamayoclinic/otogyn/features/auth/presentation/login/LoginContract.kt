package com.tamayoclinic.otogyn.features.auth.presentation.login

import com.tamayoclinic.otogyn.features.auth.domain.model.UserSession

data class LoginState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
)

sealed interface LoginIntent {
    data class EmailChanged(val value: String) : LoginIntent
    data class PasswordChanged(val value: String) : LoginIntent
    data object Submit : LoginIntent
}

sealed interface LoginEffect {
    data class SignedIn(val session: UserSession) : LoginEffect
}
