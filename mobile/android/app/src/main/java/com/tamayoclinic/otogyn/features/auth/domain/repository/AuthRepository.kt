package com.tamayoclinic.otogyn.features.auth.domain.repository

import com.tamayoclinic.otogyn.features.auth.domain.model.UserSession

interface AuthRepository {
    suspend fun signIn(email: String, password: String): UserSession

    suspend fun signOut()

    /** Null when there is no stored token. */
    suspend fun currentSession(): UserSession?
}
