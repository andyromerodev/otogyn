package com.tamayoclinic.otogyn.features.auth.data.dto

import kotlinx.serialization.Serializable

/** Body of `POST /api/auth/sign-in/email`. */
@Serializable
data class SignInRequestDto(val email: String, val password: String, val rememberMe: Boolean)

/** Response of `GET /api/auth/session-context`. */
@Serializable
data class SessionContextDto(val userId: String, val role: String, val name: String, val email: String)
