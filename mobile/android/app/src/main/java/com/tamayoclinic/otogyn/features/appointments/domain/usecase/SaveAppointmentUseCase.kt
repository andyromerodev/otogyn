package com.tamayoclinic.otogyn.features.appointments.domain.usecase

import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDraft
import com.tamayoclinic.otogyn.features.appointments.domain.repository.AppointmentRepository
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

private val LOCAL_START_AT = Regex("""^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}$""")
private val LOCAL_START_AT_FORMAT =
    DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm").withResolverStyle(ResolverStyle.STRICT)
private const val MAX_PRICE = 99999999.99
private const val MAX_REASON = 255
private const val MAX_NOTES = 2000

class SaveAppointmentUseCase(private val repository: AppointmentRepository) {
    /** Creates when [id] is null, edits that appointment otherwise, with the API limits checked. */
    suspend operator fun invoke(id: String?, draft: AppointmentDraft) {
        val valid = validated(draft)
        if (id == null) repository.create(valid) else repository.update(id, valid)
    }

    /** Returns the draft as it must be sent, or throws [AppError.Validation]. */
    fun validated(draft: AppointmentDraft): AppointmentDraft {
        val patientId = draft.patientId.trim()
        val serviceId = draft.serviceId.trim()
        val startAt = draft.startAt.trim()
        val reason = draft.reason.trimToNull()
        val notes = draft.notes.trimToNull()
        check(patientId.isNotEmpty()) { "Debes elegir un paciente." }
        check(serviceId.isNotEmpty()) { "Debes elegir un servicio." }
        check(isLimaLocalDateTime(startAt)) { "Debes elegir una fecha y un horario disponible." }
        draft.agreedPrice?.let { price ->
            check(price.isFinite() && price > 0) { "El precio debe ser mayor a cero." }
            check(price <= MAX_PRICE) { "El precio no puede superar 99999999.99." }
        }
        check((reason?.length ?: 0) <= MAX_REASON) { "El motivo breve admite hasta 255 caracteres." }
        check((notes?.length ?: 0) <= MAX_NOTES) {
            "Las notas administrativas admiten hasta 2000 caracteres."
        }
        return draft.copy(
            patientId = patientId,
            serviceId = serviceId,
            startAt = startAt,
            reason = reason,
            notes = notes,
        )
    }

    private fun isLimaLocalDateTime(value: String): Boolean {
        if (!LOCAL_START_AT.matches(value)) return false
        return try {
            LocalDateTime.parse(value, LOCAL_START_AT_FORMAT)
            true
        } catch (_: DateTimeParseException) {
            false
        }
    }

    private fun String?.trimToNull(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

    private inline fun check(valid: Boolean, message: () -> String) {
        if (!valid) throw AppError.Validation(message())
    }
}
