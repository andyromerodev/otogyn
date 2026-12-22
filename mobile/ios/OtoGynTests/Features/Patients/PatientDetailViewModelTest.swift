import Testing

@testable import OtoGyn

@MainActor
struct PatientDetailViewModelTest {
    private let repository = FakePatientRepository()

    private func makeViewModel(hasUrgentAppointment: Bool = false) -> PatientDetailViewModel {
        PatientDetailViewModel(
            patientId: "p1",
            hasUrgentAppointment: hasUrgentAppointment,
            getPatientDetail: GetPatientDetailUseCase(repository: repository)
        )
    }

    private func load(_ viewModel: PatientDetailViewModel) async {
        viewModel.onIntent(.load)
        await viewModel.loadTask?.value
    }

    @Test
    func detail_load_showsPatient() async {
        repository.detailResult = .success(FakePatientRepository.patient())
        let viewModel = makeViewModel()

        viewModel.onIntent(.load)
        #expect(viewModel.state.isLoading)
        await viewModel.loadTask?.value

        #expect(repository.detailIds == ["p1"])
        #expect(viewModel.state.patient == FakePatientRepository.patient())
        #expect(!viewModel.state.isLoading)
        #expect(viewModel.state.error == nil)
    }

    @Test
    func detail_failure_showsError() async {
        repository.detailResult = .failure(AppError.network)
        let viewModel = makeViewModel()

        await load(viewModel)

        #expect(viewModel.state.patient == nil)
        #expect(viewModel.state.error == "Sin conexión. Revisa tu internet e inténtalo de nuevo.")
        #expect(!viewModel.state.isLoading)
    }

    @Test
    func detail_notFound_showsItsMessage() async {
        repository.detailResult = .failure(AppError.notFound)
        let viewModel = makeViewModel()

        await load(viewModel)

        #expect(viewModel.state.error == "No encontramos este paciente.")
    }

    @Test
    func detail_load_keepsTheUrgentAppointmentOfTheList() async {
        repository.detailResult = .success(FakePatientRepository.patient(hasUrgentAppointment: false))
        let viewModel = makeViewModel(hasUrgentAppointment: true)

        await load(viewModel)

        #expect(viewModel.state.patient?.hasUrgentAppointment == true)
    }

    @Test
    func detail_reloadFailure_keepsThePatient() async {
        repository.detailResult = .success(FakePatientRepository.patient())
        let viewModel = makeViewModel()
        await load(viewModel)

        repository.detailResult = .failure(AppError.server)
        await load(viewModel)

        #expect(viewModel.state.patient != nil)
        #expect(viewModel.state.error == "Ocurrió un error en el servidor. Inténtalo de nuevo.")
    }

    @Test
    func detail_showsSkeletonOnFirstLoad() async {
        repository.detailResult = .success(FakePatientRepository.patient())
        let viewModel = makeViewModel()

        viewModel.onIntent(.load)
        #expect(viewModel.state.showSkeleton)
        await viewModel.loadTask?.value

        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.patient != nil)
    }

    @Test
    func detail_hidesSkeletonWhileKeepingPatientOnReload() async {
        repository.detailResult = .success(FakePatientRepository.patient())
        let viewModel = makeViewModel()
        await load(viewModel)
        repository.holdsDetail = true

        viewModel.onIntent(.load)
        while !repository.isHolding { await Task.yield() }
        #expect(viewModel.state.isLoading)
        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.patient != nil)
        repository.release()
        await viewModel.loadTask?.value

        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.patient != nil)
    }

    @Test
    func detail_hidesSkeletonOnFailure() async {
        repository.detailResult = .failure(AppError.server)
        let viewModel = makeViewModel()

        await load(viewModel)

        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.patient == nil)
        #expect(viewModel.state.error != nil)
    }

    @Test
    func detail_editClicked_emitsOpenEdit_onlyWithAPatient() async {
        repository.detailResult = .success(FakePatientRepository.patient())
        let viewModel = makeViewModel()

        viewModel.onIntent(.editClicked)
        #expect(viewModel.consumeEffects().isEmpty)

        await load(viewModel)
        viewModel.onIntent(.editClicked)

        #expect(viewModel.consumeEffects() == [.openEdit("p1")])
    }

    /// Signing out removes the screen, which owns the view model and with it the patient data.
    @Test
    func signOut_releasesTheDetail_evenWithARequestInFlight() async {
        repository.holdsDetail = true
        var viewModel: PatientDetailViewModel? = makeViewModel()
        viewModel?.onIntent(.load)
        let task = viewModel?.loadTask
        while !repository.isHolding { await Task.yield() }
        weak let released = viewModel

        viewModel = nil

        #expect(released == nil)
        repository.release()
        await task?.value
    }
}
