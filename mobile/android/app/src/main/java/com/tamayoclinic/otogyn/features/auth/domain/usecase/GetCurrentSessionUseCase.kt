package com.tamayoclinic.otogyn.features.auth.domain.usecase

import com.tamayoclinic.otogyn.features.auth.domain.model.UserSession
import com.tamayoclinic.otogyn.features.auth.domain.repository.AuthRepository

class GetCurrentSessionUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(): UserSession? = repository.currentSession()
}
