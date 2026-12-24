package com.tamayoclinic.otogyn.features.appointments.presentation.form

import androidx.lifecycle.viewModelScope
import com.tamayoclinic.otogyn.core.error.AppError
import com.tamayoclinic.otogyn.core.mvi.MviViewModel
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDetail
import com.tamayoclinic.otogyn.features.appointments.domain.model.AppointmentDraft
import com.tamayoclinic.otogyn.features.appointments.domain.model.PatientOption
import com.tamayoclinic.otogyn.features.appointments.domain.model.Service
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.GetAppointmentUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.GetAvailableSlotsUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ListPatientOptionsUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.ListServicesUseCase
import com.tamayoclinic.otogyn.features.appointments.domain.usecase.SaveAppointmentUseCase
import com.tamayoclinic.otogyn.features.appointments.presentation.appointmentPriceInput
import com.tamayoclinic.otogyn.features.appointments.presentation.limaDateTime
import com.tamayoclinic.otogyn.features.appointments.presentation.limaToday
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

private const val SEARCH_DEBOUNCE_MILLIS = 300L
private const val NOT_FOUND_ERROR = "No encontramos esta cita."
private const val OFFLINE_ERROR = "Sin conexión. Revisa tu internet e inténtalo de nuevo."
private const val SERVER_ERROR = "Ocurrió un error en el servidor. Inténtalo de nuevo."
private const val INVALID_PRICE_ERROR = "Ingresa un precio válido."

/**
 * Creates an appointment when [appointmentId] is null and edits that appointment otherwise.
 * The professional is not shown in the form and travels as it was loaded.
 */
class AppointmentFormViewModel(
    private val appointmentId: String?,
    private val getAppointment: GetAppointmentUseCase,
    private val saveAppointment: SaveAppointmentUseCase,
    private val listPatientOptions: ListPatientOptionsUseCase,
    private val listServices: ListServicesUseCase,
    private val getAvailableSlots: GetAvailableSlotsUseCase,
    initialDate: String = limaToday(),
) : MviViewModel<AppointmentFormState, AppointmentFormIntent, AppointmentFormEffect>(
    AppointmentFormState(
        appointmentId = appointmentId,
        date = if (appointmentId == null) initialDate else "",
        isReady = appointmentId == null,
    ),
) {
    private var professionalId: String? = null
    private val servicePrices = mutableMapOf<String, Double?>()

    /** The fields as loaded, or the initial blank form for a new appointment. */
    private var original = valuesOf(state.value)

    private var loadJob: Job? = null
    private var slotsJob: Job? = null
    private var saveJob: Job? = null
    private var patientsJob: Job? = null
    private var servicesJob: Job? = null

    override fun onIntent(intent: AppointmentFormIntent) {
        // What is being saved is what stays on screen.
        if (state.value.isSaving) return
        when (intent) {
            AppointmentFormIntent.Load -> load()
            AppointmentFormIntent.PatientPickerOpened -> openPatientPicker()
            AppointmentFormIntent.PatientPickerClosed -> closePatientPicker()
            is AppointmentFormIntent.PatientSearchChanged -> searchPatients(intent.value)
            is AppointmentFormIntent.PatientSelected -> selectPatient(intent.patient)
            AppointmentFormIntent.ServicePickerOpened -> openServicePicker()
            AppointmentFormIntent.ServicePickerClosed -> closeServicePicker()
            is AppointmentFormIntent.ServiceSearchChanged -> searchServices(intent.value)
            is AppointmentFormIntent.ServiceSelected -> selectService(intent.service)
            is AppointmentFormIntent.PriceChanged -> edit { copy(agreedPrice = intent.value) }
            is AppointmentFormIntent.DateSelected -> selectDate(intent.value)
            is AppointmentFormIntent.SlotSelected -> selectSlot(intent.startsAt)
            AppointmentFormIntent.CurrentTimeSelected -> selectCurrentTime()
            is AppointmentFormIntent.UrgentChanged -> edit { copy(isUrgent = intent.value) }
            is AppointmentFormIntent.ReasonChanged -> edit { copy(reason = intent.value) }
            is AppointmentFormIntent.NotesChanged -> edit { copy(notes = intent.value) }
            AppointmentFormIntent.RetrySlots -> loadSlots()
            AppointmentFormIntent.Save -> save()
        }
    }

    private fun load() {
        val id = appointmentId ?: return
        val current = state.value
        if (current.isReady || current.isLoading) return
        setState { copy(isLoading = true, error = null) }
        loadJob = viewModelScope.launch {
            try {
                val appointment = getAppointment(id)
                currentCoroutineContext().ensureActive()
                fill(appointment)
                loadSlots()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                currentCoroutineContext().ensureActive()
                setState { copy(isLoading = false, error = appointmentFormErrorMessage(error)) }
            }
        }
    }

    private fun fill(appointment: AppointmentDetail) {
        val localStartAt = limaDateTime(appointment.startAt)
        val date = localStartAt?.take(10).orEmpty()
        professionalId = appointment.professionalId
        setState {
            copy(
                patientId = appointment.patientId,
                patientName = appointment.patientName,
                serviceId = appointment.serviceId,
                serviceName = appointment.serviceName,
                agreedPrice = appointmentPriceInput(appointment.agreedPrice),
                date = date,
                selectedSlotStartsAt = if (localStartAt != null) appointment.startAt else null,
                currentStartsAt = if (localStartAt != null) appointment.startAt else null,
                isUrgent = appointment.isUrgent,
                reason = appointment.reason.orEmpty(),
                notes = appointment.notes.orEmpty(),
                isLoading = false,
                isReady = true,
                error = null,
                hasChanges = false,
            )
        }
        original = valuesOf(state.value)
    }

    private fun edit(change: AppointmentFormState.() -> AppointmentFormState) {
        setState {
            val changed = change()
            changed.copy(hasChanges = valuesOf(changed) != original)
        }
    }

    private fun selectPatient(patient: PatientOption) {
        patientsJob?.cancel()
        setState {
            val changed = copy(
                patientId = patient.id,
                patientName = patient.fullName,
                isPatientPickerOpen = false,
                patientSearch = "",
                patientOptions = emptyList(),
                isLoadingPatients = false,
                patientsError = null,
            )
            changed.copy(hasChanges = valuesOf(changed) != original)
        }
    }

    private fun openPatientPicker() {
        patientsJob?.cancel()
        setState {
            copy(
                isPatientPickerOpen = true,
                patientSearch = "",
                patientOptions = emptyList(),
                isLoadingPatients = true,
                patientsError = null,
            )
        }
        patientsJob = viewModelScope.launch { fetchPatients("") }
    }

    private fun closePatientPicker() {
        patientsJob?.cancel()
        setState {
            copy(
                isPatientPickerOpen = false,
                patientSearch = "",
                patientOptions = emptyList(),
                isLoadingPatients = false,
                patientsError = null,
            )
        }
    }

    private fun searchPatients(value: String) {
        if (value == state.value.patientSearch) return
        patientsJob?.cancel()
        setState { copy(patientSearch = value, isLoadingPatients = true, patientsError = null) }
        patientsJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MILLIS)
            fetchPatients(value)
        }
    }

    private suspend fun fetchPatients(query: String) {
        try {
            val result = listPatientOptions(query)
            currentCoroutineContext().ensureActive()
            if (!state.value.isPatientPickerOpen || state.value.patientSearch != query) return
            setState { copy(patientOptions = result, isLoadingPatients = false, patientsError = null) }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            currentCoroutineContext().ensureActive()
            if (!state.value.isPatientPickerOpen || state.value.patientSearch != query) return
            setState {
                copy(
                    patientOptions = emptyList(),
                    isLoadingPatients = false,
                    patientsError = appointmentFormErrorMessage(error),
                )
            }
        }
    }

    private fun selectService(service: Service) {
        servicePrices[service.id] = service.price
        val current = state.value
        if (service.id == current.serviceId) {
            closeServicePicker()
            return
        }
        val previousPrice = servicePrices[current.serviceId]
        val currentPrice = parsePrice(current.agreedPrice)
        val nextPrice = if (
            current.agreedPrice.isBlank() ||
            (previousPrice != null && currentPrice == previousPrice)
        ) {
            appointmentPriceInput(service.price)
        } else {
            current.agreedPrice
        }
        setState {
            val changed = copy(
                serviceId = service.id,
                serviceName = service.name,
                agreedPrice = nextPrice,
                selectedSlotStartsAt = null,
                isServicePickerOpen = false,
                serviceSearch = "",
                serviceOptions = emptyList(),
                isLoadingServices = false,
                servicesError = null,
            )
            changed.copy(hasChanges = valuesOf(changed) != original)
        }
        loadSlots()
    }

    private fun openServicePicker() {
        servicesJob?.cancel()
        setState {
            copy(
                isServicePickerOpen = true,
                serviceSearch = "",
                serviceOptions = emptyList(),
                isLoadingServices = true,
                servicesError = null,
            )
        }
        servicesJob = viewModelScope.launch { fetchServices("") }
    }

    private fun closeServicePicker() {
        servicesJob?.cancel()
        setState {
            copy(
                isServicePickerOpen = false,
                serviceSearch = "",
                serviceOptions = emptyList(),
                isLoadingServices = false,
                servicesError = null,
            )
        }
    }

    private fun searchServices(value: String) {
        if (value == state.value.serviceSearch) return
        servicesJob?.cancel()
        setState { copy(serviceSearch = value, isLoadingServices = true, servicesError = null) }
        servicesJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MILLIS)
            fetchServices(value)
        }
    }

    /**
     * A search can cancel the first, unfiltered load, and its results may not include the
     * current service. Without that price it cannot be told apart from a custom one.
     */
    private suspend fun cacheCurrentServicePrice(query: String) {
        val serviceId = state.value.serviceId
        if (query.isEmpty() || serviceId.isEmpty() || serviceId in servicePrices) return
        listServices("", includeInactive = true).forEach { servicePrices[it.id] = it.price }
    }

    private suspend fun fetchServices(query: String) {
        try {
            cacheCurrentServicePrice(query)
            // Include inactive services so an edited appointment keeps its current service's
            // default price cached for comparison; only active services are shown as options.
            val result = listServices(query, includeInactive = true)
            currentCoroutineContext().ensureActive()
            if (!state.value.isServicePickerOpen || state.value.serviceSearch != query) return
            result.forEach { servicePrices[it.id] = it.price }
            setState {
                copy(
                    serviceOptions = result.filter { it.isActive },
                    isLoadingServices = false,
                    servicesError = null,
                )
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            currentCoroutineContext().ensureActive()
            if (!state.value.isServicePickerOpen || state.value.serviceSearch != query) return
            setState {
                copy(
                    serviceOptions = emptyList(),
                    isLoadingServices = false,
                    servicesError = appointmentFormErrorMessage(error),
                )
            }
        }
    }

    private fun selectDate(value: String) {
        if (value == state.value.date) return
        edit { copy(date = value, selectedSlotStartsAt = null) }
        loadSlots()
    }

    private fun selectSlot(startsAt: String) {
        if (startsAt.isBlank()) return
        edit { copy(selectedSlotStartsAt = startsAt) }
    }

    private fun selectCurrentTime() {
        val current = state.value
        val startsAt = current.currentStartsAt ?: return
        val date = limaDateTime(startsAt)?.take(10) ?: return
        edit { copy(date = date, selectedSlotStartsAt = startsAt) }
        if (date != current.date) loadSlots()
    }

    private fun loadSlots(clearSelectionIfMissing: Boolean = false) {
        val current = state.value
        val serviceId = current.serviceId
        val date = current.date
        if (serviceId.isBlank() || date.isBlank()) {
            slotsJob?.cancel()
            setState { copy(slots = emptyList(), isLoadingSlots = false, slotsError = null) }
            return
        }
        slotsJob?.cancel()
        setState { copy(isLoadingSlots = true, slots = emptyList(), slotsError = null) }
        slotsJob = viewModelScope.launch {
            try {
                val result = getAvailableSlots(serviceId, date, appointmentId)
                currentCoroutineContext().ensureActive()
                val now = state.value
                if (now.serviceId != serviceId || now.date != date) return@launch
                setState {
                    val selected = selectedSlotStartsAt
                    // The saved start time stays selected even when the grid no longer offers it.
                    val clear = clearSelectionIfMissing &&
                        selected != null &&
                        selected != currentStartsAt &&
                        result.none { it.startsAt == selected }
                    val changed = copy(
                        slots = result,
                        selectedSlotStartsAt = if (clear) null else selectedSlotStartsAt,
                        isLoadingSlots = false,
                        slotsError = null,
                    )
                    changed.copy(hasChanges = valuesOf(changed) != original)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                currentCoroutineContext().ensureActive()
                val now = state.value
                if (now.serviceId != serviceId || now.date != date) return@launch
                setState {
                    copy(
                        slots = emptyList(),
                        isLoadingSlots = false,
                        slotsError = appointmentFormErrorMessage(error),
                    )
                }
            }
        }
    }

    private fun save() {
        val current = state.value
        if (!current.isReady || current.isSaving) return
        val priceText = current.agreedPrice.trim()
        val price = if (priceText.isEmpty()) null else parsePrice(priceText)
        if (priceText.isNotEmpty() && (price == null || !price.isFinite())) {
            setState { copy(error = INVALID_PRICE_ERROR) }
            return
        }
        val draft = AppointmentDraft(
            patientId = current.patientId,
            serviceId = current.serviceId,
            agreedPrice = price,
            professionalId = professionalId,
            startAt = current.selectedSlotStartsAt?.let(::limaDateTime).orEmpty(),
            isUrgent = current.isUrgent,
            reason = current.reason,
            notes = current.notes,
        )
        val valid = try {
            saveAppointment.validated(draft)
        } catch (error: Exception) {
            setState { copy(error = appointmentFormErrorMessage(error)) }
            return
        }
        setState { copy(isSaving = true, error = null) }
        saveJob = viewModelScope.launch {
            try {
                saveAppointment(appointmentId, valid)
                currentCoroutineContext().ensureActive()
                // Stays saving until the screen is left, so it cannot be saved twice.
                setState { copy(hasChanges = false) }
                sendEffect(AppointmentFormEffect.Saved)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                currentCoroutineContext().ensureActive()
                setState { copy(isSaving = false, error = appointmentFormErrorMessage(error)) }
                // A rejected slot may have just been taken: show the slots as they are now.
                if (error is AppError.Validation) loadSlots(clearSelectionIfMissing = true)
            }
        }
    }

    private fun parsePrice(text: String): Double? =
        text.trim().replace(',', '.').toDoubleOrNull()
}

private data class FormValues(
    val patientId: String,
    val serviceId: String,
    val agreedPrice: String,
    val date: String,
    val selectedSlotStartsAt: String?,
    val isUrgent: Boolean,
    val reason: String,
    val notes: String,
)

private fun valuesOf(state: AppointmentFormState) = FormValues(
    patientId = state.patientId,
    serviceId = state.serviceId,
    agreedPrice = state.agreedPrice,
    date = state.date,
    selectedSlotStartsAt = state.selectedSlotStartsAt,
    isUrgent = state.isUrgent,
    reason = state.reason,
    notes = state.notes,
)

/** Server rejections (400) keep their message; the rest use the fixed project copy. */
internal fun appointmentFormErrorMessage(error: Exception): String = when (error) {
    is AppError.Validation -> error.message
    AppError.NotFound -> NOT_FOUND_ERROR
    AppError.Network -> OFFLINE_ERROR
    else -> SERVER_ERROR
}
