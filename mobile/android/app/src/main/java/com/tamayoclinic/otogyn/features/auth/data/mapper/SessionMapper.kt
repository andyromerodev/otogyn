package com.tamayoclinic.otogyn.features.auth.data.mapper

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.auth.data.dto.SessionContextDto
import com.tamayoclinic.otogyn.features.auth.domain.model.UserRole
import com.tamayoclinic.otogyn.features.auth.domain.model.UserSession

fun SessionContextDto.toDomain(): UserSession = UserSession(
    userId = userId,
    name = name,
    email = email,
    role = when (role) {
        "admin_doctor" -> UserRole.AdminDoctor
        "assistant" -> UserRole.Assistant
        else -> throw AppError.Server
    },
)
