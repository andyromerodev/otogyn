import Foundation

struct AppointmentFormState: Equatable {
    var appointmentId: String? = nil
    var patientId = ""
    var patientName = ""
    var serviceId = ""
    var serviceName = ""
    var agreedPrice = ""
    /// Lima local `yyyy-MM-dd` date whose slots are shown.
    var date = ""
    /// ISO instant of the chosen slot, or of the appointment being edited.
    var selectedSlotStartsAt: String? = nil
    /// ISO instant saved on the appointment being edited, even if it is not offered anymore.
    var currentStartsAt: String? = nil
    var isUrgent = false
    var reason = ""
    var notes = ""
    var slots: [Slot] = []
    var isLoading = false
    var isLoadingSlots = false
    var slotsError: String? = nil
    var isPatientPickerOpen = false
    var patientSearch = ""
    var patientOptions: [PatientOption] = []
    var isLoadingPatients = false
    var patientsError: String? = nil
    var isServicePickerOpen = false
    var serviceSearch = ""
    var serviceOptions: [Service] = []
    var isLoadingServices = false
    var servicesError: String? = nil
    var isSaving = false
    var isReady = false
    var error: String? = nil

    /// Only while an existing appointment is being fetched for editing.
    var showSkeleton: Bool {
        isLoading && !isReady
    }

    var isEditing: Bool {
        appointmentId != nil
    }

    /// The appointment keeps its saved time, even when the slot grid does not list it.
    var keepsCurrentTime: Bool {
        currentStartsAt != nil && selectedSlotStartsAt == currentStartsAt
    }

    var currentTimeLabel: String? {
        currentStartsAt.flatMap {
            AppointmentFormatting.currentTimeLabel($0, selectedDate: date)
        }
    }

    /// Hidden while the saved time is kept, so the grid does not claim there is no time.
    var emptySlotsMessage: String? {
        keepsCurrentTime ? nil : "No hay horarios disponibles para la fecha seleccionada."
    }

    /// Leaving while saving would lose the result; back waits until it ends.
    var canNavigateBack: Bool {
        !isSaving
    }
}

enum AppointmentFormIntent: Equatable {
    /// First load and retry for an edit; a new appointment is ready from the start.
    case load
    case patientPickerOpened
    case patientPickerClosed
    case patientSearchChanged(String)
    case patientSelected(PatientOption)
    case servicePickerOpened
    case servicePickerClosed
    case serviceSearchChanged(String)
    case serviceSelected(Service)
    case priceChanged(String)
    case dateSelected(String)
    case slotSelected(String)
    /// Restores the appointment's saved start time as the selection.
    case currentTimeSelected
    case urgentChanged(Bool)
    case reasonChanged(String)
    case notesChanged(String)
    case retrySlots
    case save

    /// What "Aceptar" on the date picker sends: the chosen local day as `yyyy-MM-dd`.
    static func accepting(_ picked: Date?, calendar: Calendar) -> AppointmentFormIntent? {
        guard let picked else { return nil }
        let parts = calendar.dateComponents([.year, .month, .day], from: picked)
        guard let year = parts.year, let month = parts.month, let day = parts.day else { return nil }
        let text = String(
            format: "%04d-%02d-%02d",
            locale: Locale(identifier: "en_US_POSIX"),
            year, month, day
        )
        return .dateSelected(text)
    }
}

enum AppointmentFormEffect: Equatable {
    case saved
}
