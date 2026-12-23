package com.tamayoclinic.otogyn.app

import com.tamayoclinic.otogyn.features.auth.domain.model.UserRole
import com.tamayoclinic.otogyn.features.auth.domain.model.UserSession
import com.tamayoclinic.otogyn.features.auth.domain.repository.AuthRepository

val testSession = UserSession("u1", "Demo", "demo@example.test", UserRole.Assistant)

class FakeAuthRepository : AuthRepository {
    var hasToken = false
    var currentSessionAnswer: suspend () -> UserSession? = { if (hasToken) testSession else null }
    var signOutAnswer: suspend () -> Unit = {}
    var currentSessionCalls = 0
    var signOutCalls = 0

    override suspend fun signIn(email: String, password: String): UserSession = testSession

    override suspend fun signOut() {
        signOutCalls++
        try {
            signOutAnswer()
        } finally {
            hasToken = false
        }
    }

    override fun hasStoredSession(): Boolean = hasToken

    override suspend fun currentSession(): UserSession? {
        currentSessionCalls++
        return currentSessionAnswer()
    }
}
