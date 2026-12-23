package com.tamayoclinic.otogyn.features.patients.domain.usecase

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientInput

// The same expression the API validates with (zod), so both accept the same addresses.
private val EMAIL = Regex(
    """(?!\.)(?!.*\.\.)([A-Za-z0-9_'+\-.]*)[A-Za-z0-9_+-]@([A-Za-z0-9][A-Za-z0-9\-]*\.)+[A-Za-z]{2,}""",
)

/** The limits of the API. Lengths are UTF-16 units, as the server counts them. */
object PatientInputValidator {
    /** Returns the input as it must be sent, or throws [AppError.Validation]. */
    fun validate(input: PatientInput): PatientInput {
        val result = input.copy(
            fullName = input.fullName.trim(),
            phone = input.phone.trim(),
            email = input.email.trimToNull(),
            documentId = input.documentId.trimToNull(),
            administrativeNotes = input.administrativeNotes.trimToNull(),
        )
        check(result.fullName.length in 3..180) { "El nombre debe tener entre 3 y 180 caracteres." }
        check(result.phone.length in 7..40) { "El teléfono debe tener entre 7 y 40 caracteres." }
        check(result.email?.let(EMAIL::matches) != false) { "El correo no es válido." }
        check((result.documentId?.length ?: 0) <= 40) { "El documento admite hasta 40 caracteres." }
        check((result.administrativeNotes?.length ?: 0) <= 1000) { "Las notas admiten hasta 1000 caracteres." }
        return result
    }

    private fun String?.trimToNull(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

    private inline fun check(valid: Boolean, message: () -> String) {
        if (!valid) throw AppError.Validation(message())
    }
}
