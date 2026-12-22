package com.tamayoclinic.otogyn.features.auth.domain.usecase

import com.tamayoclinic.otogyn.features.auth.domain.repository.AuthRepository

class HasStoredSessionUseCase(private val repository: AuthRepository) {
    operator fun invoke(): Boolean = repository.hasStoredSession()
}
