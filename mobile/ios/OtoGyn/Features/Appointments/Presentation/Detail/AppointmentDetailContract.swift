struct AppointmentDetailState: Equatable {
    var appointment: AppointmentDetail? = nil
    var isLoading = false
    var isSaving = false
    var showCancelConfirmation = false
    var error: String? = nil

    var showSkeleton: Bool {
        isLoading && appointment == nil
    }

    /// Cancelled appointments hide the status picker and the cancel button.
    var canModify: Bool {
        guard let appointment else { return false }
        return appointment.status != .cancelled
    }

    /// Cancelled appointments hide the edit button.
    var canEdit: Bool {
        guard let appointment else { return false }
        return appointment.status != .cancelled
    }

    /// Leaving while a change is saving would lose its notice; back waits until it ends.
    var canNavigateBack: Bool { !isSaving }
}

enum AppointmentDetailIntent: Equatable {
    /// First load and retry.
    case load
    case statusSelected(AppointmentStatus)
    case cancelClicked
    case cancelDismissed
    case cancelConfirmed
    case editClicked
}

enum AppointmentDetailEffect: Equatable {
    case appointmentChanged
    case openEdit(String)
}
