@MainActor
final class AppointmentDetailViewModel: MviViewModel<AppointmentDetailState, AppointmentDetailIntent, AppointmentDetailEffect> {
    private static let statusSavedReloadFailed = "Estado actualizado, pero no se pudo recargar la cita."
    private static let cancelSavedReloadFailed = "Cita cancelada, pero no se pudo recargar la cita."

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
        case .editClicked:
            openEdit()
        }
    }

    private func openEdit() {
        guard let appointment = state.appointment, !state.isSaving, appointment.status != .cancelled else {
            return
        }
        sendEffect(.openEdit(appointment.id))
    }

    /// The appointment on screen stays while it reloads, and if the reload fails.
    private func load() {
        guard !state.isSaving else { return }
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
        let applied = appliedStatus(appointment, status: status)
        beginMutation()
        mutationTask = Task { [weak self, changeStatus, getAppointment, appointmentId] in
            do {
                try await changeStatus(id: appointmentId, status: status)
            } catch {
                guard !Task.isCancelled else { return }
                self?.failMutation(error)
                return
            }
            guard !Task.isCancelled else { return }
            self?.sendEffect(.appointmentChanged)
            // The detail endpoint owns the labels; if it fails, the applied status stays visible.
            do {
                let updated = try await getAppointment(id: appointmentId)
                guard !Task.isCancelled else { return }
                self?.finishMutation(updated)
            } catch {
                guard !Task.isCancelled else { return }
                self?.finishMutationWithReloadFailure(applied, Self.statusSavedReloadFailed)
            }
        }
    }

    private func askCancel() {
        guard let appointment = state.appointment, !state.isSaving, appointment.status != .cancelled else { return }
        setState { $0.showCancelConfirmation = true }
    }

    private func confirmCancel() {
        guard let appointment = state.appointment, !state.isSaving, appointment.status != .cancelled else { return }
        let applied = appliedStatus(appointment, status: .cancelled)
        beginMutation()
        mutationTask = Task { [weak self, cancelAppointment, getAppointment, appointmentId] in
            do {
                try await cancelAppointment(id: appointmentId)
            } catch {
                guard !Task.isCancelled else { return }
                self?.failMutation(error)
                return
            }
            guard !Task.isCancelled else { return }
            self?.sendEffect(.appointmentChanged)
            do {
                let updated = try await getAppointment(id: appointmentId)
                guard !Task.isCancelled else { return }
                self?.finishMutation(updated)
            } catch {
                guard !Task.isCancelled else { return }
                self?.finishMutationWithReloadFailure(applied, Self.cancelSavedReloadFailed)
            }
        }
    }

    /// A reload in flight when saving starts must not overwrite the change later.
    private func beginMutation() {
        loadTask?.cancel()
        setState {
            $0.isLoading = false
            $0.isSaving = true
            $0.showCancelConfirmation = false
            $0.error = nil
        }
    }

    private func appliedStatus(_ appointment: AppointmentDetail, status: AppointmentStatus) -> AppointmentDetail {
        AppointmentDetail(
            id: appointment.id,
            patientId: appointment.patientId,
            serviceId: appointment.serviceId,
            professionalId: appointment.professionalId,
            patientName: appointment.patientName,
            serviceName: appointment.serviceName,
            startAt: appointment.startAt,
            endAt: appointment.endAt,
            timeLabel: appointment.timeLabel,
            status: status,
            statusLabel: AppointmentFormatting.statusLabel(status),
            isUrgent: appointment.isUrgent,
            reason: appointment.reason,
            notes: appointment.notes,
            agreedPrice: appointment.agreedPrice
        )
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
            $0.isLoading = false
            $0.showCancelConfirmation = false
            $0.error = nil
        }
    }

    private func finishMutationWithReloadFailure(_ applied: AppointmentDetail, _ message: String) {
        setState {
            $0.appointment = applied
            $0.isSaving = false
            $0.isLoading = false
            $0.showCancelConfirmation = false
            $0.error = message
        }
    }

    private func failMutation(_ error: Error) {
        setState {
            $0.isSaving = false
            $0.isLoading = false
            $0.error = AppointmentErrorMessage.of(error)
        }
    }
}
