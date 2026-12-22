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
