package com.tamayoclinic.otogyn.features.auth.domain.usecase

import com.tamayoclinic.otogyn.features.auth.domain.model.UserSession
import com.tamayoclinic.otogyn.features.auth.domain.repository.AuthRepository

class SignInUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String, password: String): UserSession =
        repository.signIn(email.trim(), password)
}
