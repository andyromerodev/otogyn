package com.tamayoclinic.otogyn.features.appointments

import com.tamayoclinic.otogyn.features.appointments.domain.model.Appointment
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDetail
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentFilter
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentPage
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentQuery
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentStatus
import com.tamayoclinic.otogyn.features.appointments.domain.repository.AppointmentRepository

data class AppointmentListCall(val search: String, val filter: AppointmentFilter, val page: Int)

/** Invented data. */
fun testAppointment(
    id: String = "a1",
    patientName: String = "Paciente Ficticio",
    serviceName: String = "Consulta ORL",
    timeLabel: String = "09:00 - 09:30",
    status: AppointmentStatus = AppointmentStatus.Scheduled,
    statusLabel: String = "Programada",
    isUrgent: Boolean = false,
) = Appointment(
    id = id,
    patientId = "p1",
    serviceId = "s1",
    professionalId = null,
    patientName = patientName,
    serviceName = serviceName,
    startAt = "2026-06-19T14:00:00.000Z",
    endAt = "2026-06-19T14:30:00.000Z",
    timeLabel = timeLabel,
    status = status,
    statusLabel = statusLabel,
    isUrgent = isUrgent,
    reason = null,
    notes = null,
)

fun testAppointmentDetail(
    id: String = "a1",
    patientName: String = "Paciente Ficticio",
    serviceName: String = "Consulta ORL",
    timeLabel: String = "09:00 - 09:30",
    status: AppointmentStatus = AppointmentStatus.Scheduled,
    statusLabel: String = "Programada",
    isUrgent: Boolean = false,
    agreedPrice: Double? = 120.0,
    reason: String? = "Motivo inventado",
    notes: String? = "Nota inventada",
) = AppointmentDetail(
    id = id,
    patientId = "p1",
    serviceId = "s1",
    professionalId = null,
    patientName = patientName,
    serviceName = serviceName,
    startAt = "2026-06-19T14:00:00.000Z",
    endAt = "2026-06-19T14:30:00.000Z",
    timeLabel = timeLabel,
    status = status,
    statusLabel = statusLabel,
    isUrgent = isUrgent,
    reason = reason,
    notes = notes,
    agreedPrice = agreedPrice,
)

fun testAppointmentPage(
    vararg ids: String,
    page: Int = 1,
    totalPages: Int = 1,
    allTotal: Int = ids.size,
) = AppointmentPage(
    items = ids.map { testAppointment(it) },
    total = ids.size,
    allTotal = allTotal,
    page = page,
    totalPages = totalPages,
)

class FakeAppointmentRepository : AppointmentRepository {
    val listCalls = mutableListOf<AppointmentListCall>()
    val detailCalls = mutableListOf<String>()
    val statusCalls = mutableListOf<Pair<String, AppointmentStatus>>()
    val cancelCalls = mutableListOf<String>()

    var onList: suspend (AppointmentListCall) -> AppointmentPage = { testAppointmentPage() }
    var onDetail: suspend (String) -> AppointmentDetail = { testAppointmentDetail(id = it) }
    var onChangeStatus: suspend (String, AppointmentStatus) -> Unit = { _, _ -> }
    var onCancel: suspend (String) -> Unit = { }

    override suspend fun list(query: AppointmentQuery): AppointmentPage {
        val call = AppointmentListCall(query.search, query.filter, query.page)
        listCalls += call
        return onList(call)
    }

    override suspend fun get(id: String): AppointmentDetail {
        detailCalls += id
        return onDetail(id)
    }

    override suspend fun changeStatus(id: String, status: AppointmentStatus) {
        statusCalls += id to status
        onChangeStatus(id, status)
    }

    override suspend fun cancel(id: String) {
        cancelCalls += id
        onCancel(id)
    }
}
