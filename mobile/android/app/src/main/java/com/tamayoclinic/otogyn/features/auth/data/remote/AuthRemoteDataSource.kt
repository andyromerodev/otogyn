package com.tamayoclinic.otogyn.features.auth.data.remote

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.network.ApiClient
import com.tamayoclinic.otogyn.core.network.ApiRequest
import com.tamayoclinic.otogyn.core.network.HttpMethod
import com.tamayoclinic.otogyn.features.auth.data.dto.SessionContextDto
import com.tamayoclinic.otogyn.features.auth.data.dto.SignInRequestDto
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

private const val TOKEN_HEADER = "set-auth-token"

interface AuthRemoteDataSource {
    /** Returns the session token. */
    suspend fun signIn(email: String, password: String): String

    suspend fun sessionContext(): SessionContextDto

    suspend fun signOut()
}

class AuthRemoteDataSourceImpl(private val apiClient: ApiClient) : AuthRemoteDataSource {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun signIn(email: String, password: String): String {
        val body = SignInRequestDto(email, password, rememberMe = true)
        val response = apiClient.send(
            ApiRequest(
                method = HttpMethod.POST,
                path = "/api/auth/sign-in/email",
                body = json.encodeToString(body),
                // A wrong password must not be treated as an expired session.
                requiresAuth = false,
            ),
        )
        return response.headers[TOKEN_HEADER]?.takeIf { it.isNotBlank() } ?: throw AppError.Server
    }

    override suspend fun sessionContext(): SessionContextDto {
        val response = apiClient.send(ApiRequest(HttpMethod.GET, "/api/auth/session-context"))
        return try {
            json.decodeFromString<SessionContextDto>(response.body)
        } catch (_: SerializationException) {
            throw AppError.Server
        } catch (_: IllegalArgumentException) {
            throw AppError.Server
        }
    }

    override suspend fun signOut() {
        apiClient.send(ApiRequest(HttpMethod.POST, "/api/auth/sign-out", body = "{}"))
    }
}
