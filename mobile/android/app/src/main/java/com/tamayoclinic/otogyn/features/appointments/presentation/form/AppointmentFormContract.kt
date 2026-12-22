package com.tamayoclinic.otogyn.features.appointments.presentation.form

import com.tamayoclinic.otogyn.features.appointments.domain.model.PatientOption
import com.tamayoclinic.otogyn.features.appointments.domain.model.Service
import com.tamayoclinic.otogyn.features.appointments.domain.model.Slot
import com.tamayoclinic.otogyn.features.appointments.presentation.appointmentCurrentTimeLabel

data class AppointmentFormState(
    val appointmentId: String? = null,
    val patientId: String = "",
    val patientName: String = "",
    val serviceId: String = "",
    val serviceName: String = "",
    val agreedPrice: String = "",
    /** Lima local `yyyy-MM-dd` date whose slots are shown. */
    val date: String = "",
    /** ISO instant of the chosen slot, or of the appointment being edited. */
    val selectedSlotStartsAt: String? = null,
    /** ISO instant saved on the appointment being edited, even if it is not offered anymore. */
    val currentStartsAt: String? = null,
    val isUrgent: Boolean = false,
    val reason: String = "",
    val notes: String = "",
    val slots: List<Slot> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingSlots: Boolean = false,
    val slotsError: String? = null,
    val isPatientPickerOpen: Boolean = false,
    val patientSearch: String = "",
    val patientOptions: List<PatientOption> = emptyList(),
    val isLoadingPatients: Boolean = false,
    val patientsError: String? = null,
    val isServicePickerOpen: Boolean = false,
    val serviceSearch: String = "",
    val serviceOptions: List<Service> = emptyList(),
    val isLoadingServices: Boolean = false,
    val servicesError: String? = null,
    val isSaving: Boolean = false,
    val isReady: Boolean = false,
    val error: String? = null,
    /** True when a field differs from what was loaded, so leaving must be confirmed. */
    val hasChanges: Boolean = false,
) {
    /** Only while an existing appointment is being fetched for editing. */
    val showSkeleton: Boolean get() = isLoading && !isReady

    val isEditing: Boolean get() = appointmentId != null

    /** The appointment keeps its saved time, even when the slot grid does not list it. */
    val keepsCurrentTime: Boolean
        get() = currentStartsAt != null && selectedSlotStartsAt == currentStartsAt

    val currentTimeLabel: String?
        get() = currentStartsAt?.let { appointmentCurrentTimeLabel(it, date) }

    /** Hidden while the saved time is kept, so the grid does not claim there is no time. */
    val emptySlotsMessage: String?
        get() = if (keepsCurrentTime) null else "No hay horarios disponibles para la fecha seleccionada."

    /** Leaving while saving would lose the result; back waits until it ends. */
    val canNavigateBack: Boolean get() = !isSaving
}

sealed interface AppointmentFormIntent {
    /** First load and retry for an edit; a new appointment is ready from the start. */
    data object Load : AppointmentFormIntent

    data object PatientPickerOpened : AppointmentFormIntent

    data object PatientPickerClosed : AppointmentFormIntent

    data class PatientSearchChanged(val value: String) : AppointmentFormIntent

    data class PatientSelected(val patient: PatientOption) : AppointmentFormIntent

    data object ServicePickerOpened : AppointmentFormIntent

    data object ServicePickerClosed : AppointmentFormIntent

    data class ServiceSearchChanged(val value: String) : AppointmentFormIntent

    data class ServiceSelected(val service: Service) : AppointmentFormIntent

    data class PriceChanged(val value: String) : AppointmentFormIntent

    data class DateSelected(val value: String) : AppointmentFormIntent

    data class SlotSelected(val startsAt: String) : AppointmentFormIntent

    /** Restores the appointment's saved start time as the selection. */
    data object CurrentTimeSelected : AppointmentFormIntent

    data class UrgentChanged(val value: Boolean) : AppointmentFormIntent

    data class ReasonChanged(val value: String) : AppointmentFormIntent

    data class NotesChanged(val value: String) : AppointmentFormIntent

    data object RetrySlots : AppointmentFormIntent

    data object Save : AppointmentFormIntent
}

sealed interface AppointmentFormEffect {
    data object Saved : AppointmentFormEffect
}
