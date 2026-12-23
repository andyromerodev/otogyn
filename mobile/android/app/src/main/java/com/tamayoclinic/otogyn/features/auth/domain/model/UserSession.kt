package com.tamayoclinic.otogyn.features.auth.domain.model

data class UserSession(val userId: String, val name: String, val email: String, val role: UserRole)
