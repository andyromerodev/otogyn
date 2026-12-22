@MainActor
final class AppointmentDetailViewModel: MviViewModel<AppointmentDetailState, AppointmentDetailIntent, AppointmentDetailEffect> {
    private let appointmentId: String
    private let getAppointment: GetAppointmentUseCase
    private let changeStatus: ChangeAppointmentStatusUseCase
    private let cancelAppointment: CancelAppointmentUseCase
    private(set) var loadTask: Task<Void, Never>?
    private(set) var mutationTask: Task<Void, Never>?

    init(
        appointmentId: String,
        getAppointment: GetAppointmentUseCase,
        changeStatus: ChangeAppointmentStatusUseCase,
        cancelAppointment: CancelAppointmentUseCase
    ) {
        self.appointmentId = appointmentId
        self.getAppointment = getAppointment
        self.changeStatus = changeStatus
        self.cancelAppointment = cancelAppointment
        super.init(initialState: AppointmentDetailState())
    }

    override func onIntent(_ intent: AppointmentDetailIntent) {
        switch intent {
        case .load:
            load()
        case let .statusSelected(status):
            selectStatus(status)
        case .cancelClicked:
            askCancel()
        case .cancelDismissed:
            setState { $0.showCancelConfirmation = false }
        case .cancelConfirmed:
            confirmCancel()
        }
    }

    /// The appointment on screen stays while it reloads, and if the reload fails.
    private func load() {
        loadTask?.cancel()
        setState {
            $0.isLoading = true
            $0.error = nil
        }
        // Not retained while waiting, so signing out releases the appointment data.
        loadTask = Task { [weak self, getAppointment, appointmentId] in
            do {
                let appointment = try await getAppointment(id: appointmentId)
                guard !Task.isCancelled else { return }
                self?.showLoaded(appointment)
            } catch {
                guard !Task.isCancelled else { return }
                self?.failLoad(error)
            }
        }
    }

    private func selectStatus(_ status: AppointmentStatus) {
        guard let appointment = state.appointment, !state.isSaving, appointment.status != .cancelled else { return }
        guard status != appointment.status, status != .cancelled, status != .unknown else { return }
        setState {
            $0.isSaving = true
            $0.error = nil
            $0.showCancelConfirmation = false
        }
        mutationTask = Task { [weak self, changeStatus, getAppointment, appointmentId] in
            do {
                try await changeStatus(id: appointmentId, status: status)
                guard !Task.isCancelled else { return }
                self?.sendEffect(.appointmentChanged)
                // The detail endpoint owns the labels and the new state.
                let updated = try await getAppointment(id: appointmentId)
                guard !Task.isCancelled else { return }
                self?.finishMutation(updated)
            } catch {
                guard !Task.isCancelled else { return }
                self?.failMutation(error)
            }
        }
    }

    private func askCancel() {
        guard let appointment = state.appointment, !state.isSaving, appointment.status != .cancelled else { return }
        setState { $0.showCancelConfirmation = true }
    }

    private func confirmCancel() {
        guard let appointment = state.appointment, !state.isSaving, appointment.status != .cancelled else { return }
        setState {
            $0.isSaving = true
            $0.showCancelConfirmation = false
            $0.error = nil
        }
        mutationTask = Task { [weak self, cancelAppointment, getAppointment, appointmentId] in
            do {
                try await cancelAppointment(id: appointmentId)
                guard !Task.isCancelled else { return }
                self?.sendEffect(.appointmentChanged)
                let updated = try await getAppointment(id: appointmentId)
                guard !Task.isCancelled else { return }
                self?.finishMutation(updated)
            } catch {
                guard !Task.isCancelled else { return }
                self?.failMutation(error)
            }
        }
    }

    private func showLoaded(_ appointment: AppointmentDetail) {
        setState {
            $0.appointment = appointment
            $0.isLoading = false
        }
    }

    private func failLoad(_ error: Error) {
        setState {
            if (error as? AppError) == .notFound {
                $0.appointment = nil
            }
            $0.isLoading = false
            $0.error = AppointmentErrorMessage.of(error)
        }
    }

    private func finishMutation(_ updated: AppointmentDetail) {
        setState {
            $0.appointment = updated
            $0.isSaving = false
            $0.showCancelConfirmation = false
        }
    }

    private func failMutation(_ error: Error) {
        setState {
            $0.isSaving = false
            $0.error = AppointmentErrorMessage.of(error)
        }
    }
}
