package com.tamayoclinic.otogyn.features.appointments

import com.tamayoclinic.otogyn.features.appointments.domain.model.Appointment
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDetail
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDraft
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentFilter
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentPage
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentQuery
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentStatus
import com.tamayoclinic.otogyn.features.appointments.domain.model.PatientOption
import com.tamayoclinic.otogyn.features.appointments.domain.model.Service
import com.tamayoclinic.otogyn.features.appointments.domain.model.Slot
import com.tamayoclinic.otogyn.features.appointments.domain.repository.AppointmentRepository

data class AppointmentListCall(val search: String, val filter: AppointmentFilter, val page: Int)

data class SlotCall(val serviceId: String, val date: String, val excludeId: String?)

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

fun testPatientOption(
    id: String = "p1",
    fullName: String = "Paciente Ficticio",
) = PatientOption(id = id, fullName = fullName)

fun testService(
    id: String = "s1",
    name: String = "Consulta ORL",
    defaultDurationMinutes: Int = 30,
    price: Double? = 120.0,
    isActive: Boolean = true,
) = Service(
    id = id,
    name = name,
    defaultDurationMinutes = defaultDurationMinutes,
    price = price,
    isActive = isActive,
)

fun testSlot(
    startsAt: String = "2026-06-19T14:00:00.000Z",
    endsAt: String = "2026-06-19T14:30:00.000Z",
    durationMinutes: Int = 30,
) = Slot(startsAt = startsAt, endsAt = endsAt, durationMinutes = durationMinutes)

class FakeAppointmentRepository : AppointmentRepository {
    val listCalls = mutableListOf<AppointmentListCall>()
    val detailCalls = mutableListOf<String>()
    val statusCalls = mutableListOf<Pair<String, AppointmentStatus>>()
    val cancelCalls = mutableListOf<String>()
    val patientSearches = mutableListOf<String>()
    val serviceSearches = mutableListOf<String>()
    val slotCalls = mutableListOf<SlotCall>()
    val created = mutableListOf<AppointmentDraft>()
    val updated = mutableListOf<Pair<String, AppointmentDraft>>()

    var onList: suspend (AppointmentListCall) -> AppointmentPage = { testAppointmentPage() }
    var onDetail: suspend (String) -> AppointmentDetail = { testAppointmentDetail(id = it) }
    var onChangeStatus: suspend (String, AppointmentStatus) -> Unit = { _, _ -> }
    var onCancel: suspend (String) -> Unit = { }
    var onListPatients: suspend (String) -> List<PatientOption> = { listOf(testPatientOption()) }
    var onListServices: suspend (String) -> List<Service> = { listOf(testService()) }
    var onAvailableSlots: suspend (SlotCall) -> List<Slot> = { listOf(testSlot()) }
    var onCreate: suspend (AppointmentDraft) -> Unit = { }
    var onUpdate: suspend (String, AppointmentDraft) -> Unit = { _, _ -> }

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

    override suspend fun listPatients(search: String): List<PatientOption> {
        patientSearches += search
        return onListPatients(search)
    }

    override suspend fun listServices(search: String): List<Service> {
        serviceSearches += search
        return onListServices(search)
    }

    override suspend fun availableSlots(serviceId: String, date: String, excludeId: String?): List<Slot> {
        val call = SlotCall(serviceId, date, excludeId)
        slotCalls += call
        return onAvailableSlots(call)
    }

    override suspend fun create(draft: AppointmentDraft) {
        created += draft
        onCreate(draft)
    }

    override suspend fun update(id: String, draft: AppointmentDraft) {
        updated += id to draft
        onUpdate(id, draft)
    }
}
