package com.tamayoclinic.otogyn.features.auth.domain.usecase

import com.tamayoclinic.otogyn.features.auth.domain.repository.AuthRepository

class SignOutUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke() = repository.signOut()
}
