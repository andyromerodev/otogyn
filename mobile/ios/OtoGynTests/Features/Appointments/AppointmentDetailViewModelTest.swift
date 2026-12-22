import Testing

@testable import OtoGyn

@MainActor
struct AppointmentDetailViewModelTest {
    private let repository = FakeAppointmentRepository()

    private func makeViewModel() -> AppointmentDetailViewModel {
        AppointmentDetailViewModel(
            appointmentId: "a1",
            getAppointment: GetAppointmentUseCase(repository: repository),
            changeStatus: ChangeAppointmentStatusUseCase(repository: repository),
            cancelAppointment: CancelAppointmentUseCase(repository: repository)
        )
    }

    private func load(_ viewModel: AppointmentDetailViewModel) async {
        viewModel.onIntent(.load)
        await viewModel.loadTask?.value
    }

    @Test
    func detailLoadShowsAppointment() async {
        let viewModel = makeViewModel()

        viewModel.onIntent(.load)
        #expect(viewModel.state.showSkeleton)
        await viewModel.loadTask?.value

        #expect(repository.detailIds == ["a1"])
        #expect(viewModel.state.appointment == FakeAppointmentRepository.detail())
        #expect(!viewModel.state.isLoading)
        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.error == nil)
    }

    @Test
    func statusChangeReloadsDetail() async {
        var current = FakeAppointmentRepository.detail()
        repository.onDetail = { _ in current }
        repository.onChangeStatus = { _, status in
            current = FakeAppointmentRepository.detail(status: status, statusLabel: "Confirmada")
        }
        let viewModel = makeViewModel()
        await load(viewModel)

        viewModel.onIntent(.statusSelected(.confirmed))
        await viewModel.mutationTask?.value

        #expect(repository.statusChanges == [AppointmentStatusChange(id: "a1", status: .confirmed)])
        #expect(repository.detailIds == ["a1", "a1"])
        #expect(viewModel.state.appointment?.status == .confirmed)
        #expect(viewModel.state.appointment?.statusLabel == "Confirmada")
        #expect(!viewModel.state.isSaving)
        #expect(viewModel.state.error == nil)
        #expect(viewModel.consumeEffects() == [.appointmentChanged])
    }

    @Test
    func editClickedEmitsOpenEditOnlyForNonCancelled() async {
        let viewModel = makeViewModel()
        await load(viewModel)

        viewModel.onIntent(.editClicked)
        #expect(viewModel.consumeEffects() == [.openEdit("a1")])

        repository.onDetail = { _ in
            FakeAppointmentRepository.detail(status: .cancelled, statusLabel: "Cancelada")
        }
        let cancelled = makeViewModel()
        await load(cancelled)
        cancelled.onIntent(.editClicked)
        #expect(cancelled.consumeEffects().isEmpty)
    }

    @Test
    func reloadShowsLatestAppointment() async {
        let oldReload = HeldDetailResponse()
        var detailCall = 0
        repository.onDetail = { _ in
            detailCall += 1
            switch detailCall {
            case 2:
                return try await oldReload.hold()
            case 3:
                return FakeAppointmentRepository.detail(notes: "Nota nueva")
            default:
                return FakeAppointmentRepository.detail()
            }
        }
        let viewModel = makeViewModel()
        await load(viewModel)

        viewModel.onIntent(.load)
        await eventually { oldReload.continuation != nil }
        let staleTask = viewModel.loadTask
        viewModel.onIntent(.load)
        await viewModel.loadTask?.value
        oldReload.answer(FakeAppointmentRepository.detail(notes: "Nota vieja"))
        await staleTask?.value

        #expect(viewModel.state.appointment?.notes == "Nota nueva")
        #expect(!viewModel.state.isLoading)
    }

    @Test
    func cancelAsksForConfirmationFirst() async {
        var current = FakeAppointmentRepository.detail()
        repository.onDetail = { _ in current }
        repository.onCancel = { _ in
            current = FakeAppointmentRepository.detail(status: .cancelled, statusLabel: "Cancelada")
        }
        let viewModel = makeViewModel()
        await load(viewModel)

        viewModel.onIntent(.cancelClicked)
        #expect(viewModel.state.showCancelConfirmation)
        #expect(repository.cancelIds.isEmpty)
        #expect(repository.detailIds == ["a1"])

        viewModel.onIntent(.cancelDismissed)
        #expect(!viewModel.state.showCancelConfirmation)
        #expect(repository.cancelIds.isEmpty)

        viewModel.onIntent(.cancelClicked)
        viewModel.onIntent(.cancelConfirmed)
        await viewModel.mutationTask?.value

        #expect(repository.cancelIds == ["a1"])
        #expect(!viewModel.state.showCancelConfirmation)
        #expect(viewModel.state.appointment?.status == .cancelled)
        #expect(repository.detailIds == ["a1", "a1"])
        #expect(!viewModel.state.canModify)
        #expect(viewModel.consumeEffects() == [.appointmentChanged])
    }

    @Test
    func secondTapWhileSavingSendsNothing() async {
        let viewModel = makeViewModel()
        await load(viewModel)

        viewModel.onIntent(.statusSelected(.confirmed))
        viewModel.onIntent(.statusSelected(.inProgress))
        #expect(viewModel.state.isSaving)
        await viewModel.mutationTask?.value
        #expect(repository.statusChanges == [AppointmentStatusChange(id: "a1", status: .confirmed)])
        #expect(!viewModel.state.isSaving)

        viewModel.onIntent(.cancelClicked)
        viewModel.onIntent(.cancelConfirmed)
        viewModel.onIntent(.cancelConfirmed)
        #expect(viewModel.state.isSaving)
        await viewModel.mutationTask?.value
        #expect(repository.cancelIds == ["a1"])
        #expect(!viewModel.state.isSaving)
    }

    @Test
    func serverRejectionShowsItsMessage() async {
        let statusMessage = "Solo admin_doctor puede cambiar el estado de una cita completada."
        repository.onChangeStatus = { _, _ in throw AppError.validation(statusMessage) }
        let viewModel = makeViewModel()
        await load(viewModel)

        viewModel.onIntent(.statusSelected(.completed))
        await viewModel.mutationTask?.value

        #expect(viewModel.state.error == statusMessage)
        #expect(viewModel.state.appointment == FakeAppointmentRepository.detail())
        #expect(!viewModel.state.isSaving)

        let cancelMessage = "Solo admin_doctor puede cancelar una cita completada."
        repository.onChangeStatus = { _, _ in }
        repository.onCancel = { _ in throw AppError.validation(cancelMessage) }
        viewModel.onIntent(.cancelClicked)
        viewModel.onIntent(.cancelConfirmed)
        await viewModel.mutationTask?.value

        #expect(viewModel.state.error == cancelMessage)
        #expect(repository.cancelIds == ["a1"])
        #expect(!viewModel.state.isSaving)
    }

    @Test
    func cancelledAppointmentCannotBeModified() async {
        repository.onDetail = { _ in
            FakeAppointmentRepository.detail(status: .cancelled, statusLabel: "Cancelada")
        }
        let viewModel = makeViewModel()
        await load(viewModel)
        #expect(!viewModel.state.canModify)

        viewModel.onIntent(.statusSelected(.confirmed))
        viewModel.onIntent(.cancelClicked)

        #expect(repository.statusChanges.isEmpty)
        #expect(repository.cancelIds.isEmpty)
        #expect(!viewModel.state.showCancelConfirmation)
    }

    @Test
    func backIsBlockedWhileSaving() async {
        let viewModel = makeViewModel()
        await load(viewModel)
        #expect(viewModel.state.canNavigateBack)

        let statusHold = HeldAction()
        repository.onChangeStatus = { _, _ in await statusHold.hold() }
        viewModel.onIntent(.statusSelected(.confirmed))
        #expect(viewModel.state.isSaving)
        #expect(!viewModel.state.canNavigateBack)
        await eventually { statusHold.continuation != nil }
        statusHold.release()
        await viewModel.mutationTask?.value
        #expect(viewModel.state.canNavigateBack)

        repository.onChangeStatus = { _, _ in throw AppError.validation("No se puede.") }
        viewModel.onIntent(.statusSelected(.inProgress))
        await viewModel.mutationTask?.value
        #expect(viewModel.state.canNavigateBack)

        let cancelHold = HeldAction()
        repository.onCancel = { _ in await cancelHold.hold() }
        viewModel.onIntent(.cancelClicked)
        viewModel.onIntent(.cancelConfirmed)
        #expect(viewModel.state.isSaving)
        #expect(!viewModel.state.canNavigateBack)
        await eventually { cancelHold.continuation != nil }
        cancelHold.release()
        await viewModel.mutationTask?.value
        #expect(viewModel.state.canNavigateBack)
    }

    @Test
    func statusChangeCancelsReloadInFlight() async {
        let oldReload = HeldDetailResponse()
        var detailCall = 0
        repository.onDetail = { _ in
            detailCall += 1
            switch detailCall {
            case 1:
                return FakeAppointmentRepository.detail()
            case 2:
                return try await oldReload.hold()
            default:
                return FakeAppointmentRepository.detail(status: .confirmed, statusLabel: "Confirmada")
            }
        }
        repository.onChangeStatus = { _, _ in }
        let viewModel = makeViewModel()
        await load(viewModel)

        viewModel.onIntent(.load)
        await eventually { oldReload.continuation != nil }
        let reloadTask = viewModel.loadTask
        #expect(viewModel.state.isLoading)

        viewModel.onIntent(.statusSelected(.confirmed))
        #expect(!viewModel.state.isLoading)
        #expect(viewModel.state.isSaving)
        await viewModel.mutationTask?.value

        oldReload.answer(FakeAppointmentRepository.detail())
        await reloadTask?.value

        #expect(viewModel.state.appointment?.status == .confirmed)
        #expect(viewModel.state.appointment?.statusLabel == "Confirmada")
        #expect(!viewModel.state.isLoading)
        #expect(!viewModel.state.isSaving)
        #expect(repository.detailIds == ["a1", "a1", "a1"])
    }

    @Test
    func cancelCancelsReloadInFlight() async {
        let oldReload = HeldDetailResponse()
        var detailCall = 0
        repository.onDetail = { _ in
            detailCall += 1
            switch detailCall {
            case 1:
                return FakeAppointmentRepository.detail()
            case 2:
                return try await oldReload.hold()
            default:
                return FakeAppointmentRepository.detail(status: .cancelled, statusLabel: "Cancelada")
            }
        }
        repository.onCancel = { _ in }
        let viewModel = makeViewModel()
        await load(viewModel)

        viewModel.onIntent(.load)
        await eventually { oldReload.continuation != nil }
        let reloadTask = viewModel.loadTask
        #expect(viewModel.state.isLoading)

        viewModel.onIntent(.cancelClicked)
        viewModel.onIntent(.cancelConfirmed)
        #expect(!viewModel.state.isLoading)
        #expect(viewModel.state.isSaving)
        await viewModel.mutationTask?.value

        oldReload.answer(FakeAppointmentRepository.detail())
        await reloadTask?.value

        #expect(viewModel.state.appointment?.status == .cancelled)
        #expect(viewModel.state.appointment?.statusLabel == "Cancelada")
        #expect(!viewModel.state.isLoading)
        #expect(!viewModel.state.isSaving)
        #expect(repository.detailIds == ["a1", "a1", "a1"])
    }

    @Test
    func savingIgnoresLoad() async {
        let viewModel = makeViewModel()
        await load(viewModel)

        let statusHold = HeldAction()
        repository.onChangeStatus = { _, _ in await statusHold.hold() }
        viewModel.onIntent(.statusSelected(.confirmed))
        #expect(viewModel.state.isSaving)
        #expect(!viewModel.state.isLoading)
        viewModel.onIntent(.load)
        #expect(!viewModel.state.isLoading)
        #expect(repository.detailIds == ["a1"])
        await eventually { statusHold.continuation != nil }
        statusHold.release()
        await viewModel.mutationTask?.value
        #expect(repository.detailIds == ["a1", "a1"])

        let cancelHold = HeldAction()
        repository.onCancel = { _ in await cancelHold.hold() }
        viewModel.onIntent(.cancelClicked)
        viewModel.onIntent(.cancelConfirmed)
        #expect(viewModel.state.isSaving)
        #expect(!viewModel.state.isLoading)
        viewModel.onIntent(.load)
        #expect(!viewModel.state.isLoading)
        #expect(repository.detailIds == ["a1", "a1"])
        await eventually { cancelHold.continuation != nil }
        cancelHold.release()
        await viewModel.mutationTask?.value
        #expect(repository.detailIds == ["a1", "a1", "a1"])
    }

    @Test
    func successfulChangeWithFailedReloadShowsAppliedStatus() async {
        var detailCall = 0
        repository.onDetail = { _ in
            detailCall += 1
            switch detailCall {
            case 1:
                return FakeAppointmentRepository.detail()
            case 2:
                throw AppError.network
            default:
                return FakeAppointmentRepository.detail(
                    status: .confirmed,
                    statusLabel: "Confirmada",
                    notes: "Nota del servidor"
                )
            }
        }
        let viewModel = makeViewModel()
        await load(viewModel)

        viewModel.onIntent(.statusSelected(.confirmed))
        await viewModel.mutationTask?.value

        #expect(viewModel.state.appointment?.status == .confirmed)
        #expect(viewModel.state.appointment?.statusLabel == "Confirmada")
        #expect(viewModel.state.error == "Estado actualizado, pero no se pudo recargar la cita.")
        #expect(!viewModel.state.isSaving)
        #expect(!viewModel.state.isLoading)

        await load(viewModel)
        #expect(viewModel.state.appointment?.notes == "Nota del servidor")
        #expect(viewModel.state.error == nil)
        #expect(!viewModel.state.isLoading)
    }

    @Test
    func successfulCancelWithFailedReloadShowsAppliedStatus() async {
        var detailCall = 0
        repository.onDetail = { _ in
            detailCall += 1
            switch detailCall {
            case 1:
                return FakeAppointmentRepository.detail()
            case 2:
                throw AppError.network
            default:
                return FakeAppointmentRepository.detail(
                    status: .cancelled,
                    statusLabel: "Cancelada",
                    notes: "Nota del servidor"
                )
            }
        }
        let viewModel = makeViewModel()
        await load(viewModel)

        viewModel.onIntent(.cancelClicked)
        viewModel.onIntent(.cancelConfirmed)
        await viewModel.mutationTask?.value

        #expect(viewModel.state.appointment?.status == .cancelled)
        #expect(viewModel.state.appointment?.statusLabel == "Cancelada")
        #expect(viewModel.state.error == "Cita cancelada, pero no se pudo recargar la cita.")
        #expect(!viewModel.state.isSaving)
        #expect(!viewModel.state.isLoading)

        await load(viewModel)
        #expect(viewModel.state.appointment?.notes == "Nota del servidor")
        #expect(viewModel.state.error == nil)
        #expect(!viewModel.state.isLoading)
    }

    @Test
    func detailNotFoundShowsMessage() async {
        repository.onDetail = { _ in throw AppError.notFound }
        let viewModel = makeViewModel()

        await load(viewModel)

        #expect(viewModel.state.appointment == nil)
        #expect(viewModel.state.error == "No encontramos esta cita.")
        #expect(!viewModel.state.showSkeleton)
    }

    @Test
    func detailOfflineShowsMessage() async {
        repository.onDetail = { _ in throw AppError.network }
        let viewModel = makeViewModel()

        await load(viewModel)

        #expect(viewModel.state.error == "Sin conexión. Revisa tu internet e inténtalo de nuevo.")
    }
}

@MainActor
private final class HeldDetailResponse {
    var continuation: CheckedContinuation<AppointmentDetail, Error>?

    func hold() async throws -> AppointmentDetail {
        try await withCheckedThrowingContinuation { continuation in
            self.continuation = continuation
        }
    }

    func answer(_ detail: AppointmentDetail) {
        let continuation = self.continuation
        self.continuation = nil
        continuation?.resume(returning: detail)
    }
}

@MainActor
private final class HeldAction {
    var continuation: CheckedContinuation<Void, Never>?

    func hold() async {
        await withCheckedContinuation { continuation in
            self.continuation = continuation
        }
    }

    func release() {
        let continuation = self.continuation
        self.continuation = nil
        continuation?.resume()
    }
}

/// Polls with a deadline, so a request that never happens fails the test instead of hanging it.
@MainActor
private func eventually(_ condition: () -> Bool) async {
    for _ in 0..<2000 where !condition() {
        try? await Task.sleep(for: .milliseconds(1))
    }
    #expect(condition())
}
