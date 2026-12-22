package com.tamayoclinic.otogyn.core.error

sealed class AppError : Exception() {
    data object Unauthorized : AppError()
    data object Forbidden : AppError()
    data object NotFound : AppError()
    data class Validation(override val message: String) : AppError()
    data object Server : AppError()
    data object Network : AppError()
}
