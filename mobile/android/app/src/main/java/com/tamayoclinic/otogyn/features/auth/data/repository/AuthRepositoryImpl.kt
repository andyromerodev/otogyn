package com.tamayoclinic.otogyn.features.auth.data.repository

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.session.TokenStorage
import com.tamayoclinic.otogyn.features.auth.data.mapper.toDomain
import com.tamayoclinic.otogyn.features.auth.data.remote.AuthRemoteDataSource
import com.tamayoclinic.otogyn.features.auth.domain.model.UserSession
import com.tamayoclinic.otogyn.features.auth.domain.repository.AuthRepository

class AuthRepositoryImpl(
    private val remoteDataSource: AuthRemoteDataSource,
    private val tokenStorage: TokenStorage,
) : AuthRepository {
    override suspend fun signIn(email: String, password: String): UserSession {
        save(remoteDataSource.signIn(email, password))
        var signedIn = false
        return try {
            remoteDataSource.sessionContext().toDomain().also { signedIn = true }
        } finally {
            // A token without a usable session must not survive, not even after a cancellation.
            if (!signedIn) tokenStorage.clear()
        }
    }

    override suspend fun signOut() {
        try {
            remoteDataSource.signOut()
        } catch (_: AppError) {
            // Signing out on this device does not depend on the server.
        } finally {
            tokenStorage.clear()
        }
    }

    override fun hasStoredSession(): Boolean = tokenStorage.read() != null

    override suspend fun currentSession(): UserSession? {
        if (tokenStorage.read() == null) return null
        return remoteDataSource.sessionContext().toDomain()
    }

    /** The Android Keystore can fail with a variety of exceptions. */
    private fun save(token: String) {
        try {
            tokenStorage.save(token)
        } catch (_: Exception) {
            throw AppError.Server
        }
    }
}
