import Foundation
import Testing

@testable import OtoGyn

@MainActor
struct PatientFormViewModelTest {
    private let repository = FakePatientRepository()

    private func makeViewModel(patientId: String? = nil) -> PatientFormViewModel {
        PatientFormViewModel(
            patientId: patientId,
            getPatientDetail: GetPatientDetailUseCase(repository: repository),
            createPatient: CreatePatientUseCase(repository: repository),
            updatePatient: UpdatePatientUseCase(repository: repository)
        )
    }

    private func load(_ viewModel: PatientFormViewModel) async {
        viewModel.onIntent(.load)
        await viewModel.loadTask?.value
    }

    private func save(_ viewModel: PatientFormViewModel) async {
        viewModel.onIntent(.save)
        await viewModel.saveTask?.value
    }

    private func type(into viewModel: PatientFormViewModel) {
        viewModel.onIntent(.fullNameChanged("Paciente Nuevo"))
        viewModel.onIntent(.phoneChanged("911111111"))
    }

    @Test
    func form_create_callsCreate_andEmitsSaved() async {
        repository.saveResult = .success(FakePatientRepository.patient(id: "p9"))
        let viewModel = makeViewModel()
        await load(viewModel)
        #expect(viewModel.state.isReady)
        type(into: viewModel)

        viewModel.onIntent(.save)
        #expect(viewModel.state.isSaving)
        await viewModel.saveTask?.value

        #expect(repository.created.map(\.fullName) == ["Paciente Nuevo"])
        #expect(repository.updated.isEmpty)
        #expect(repository.detailIds.isEmpty)
        #expect(viewModel.consumeEffects() == [.saved("p9")])
    }

    @Test
    func form_edit_callsUpdate_andEmitsSaved() async {
        repository.detailResult = .success(FakePatientRepository.patient())
        let viewModel = makeViewModel(patientId: "p1")
        #expect(!viewModel.state.isReady)
        await load(viewModel)
        #expect(viewModel.state.isReady)
        #expect(viewModel.state.fullName == "Paciente Ficticio")
        #expect(viewModel.state.birthDate == BirthDate(year: 1990, month: 3, day: 1))

        await save(viewModel)

        #expect(repository.updated.map(\.id) == ["p1"])
        #expect(repository.created.isEmpty)
        #expect(viewModel.consumeEffects() == [.saved("p1")])
    }

    @Test
    func form_edit_changingPhone_keepsOtherFields() async {
        repository.detailResult = .success(FakePatientRepository.patient(isUrgent: true))
        let viewModel = makeViewModel(patientId: "p1")
        await load(viewModel)

        viewModel.onIntent(.phoneChanged("922222222"))
        await save(viewModel)

        #expect(repository.updated.first?.input == PatientInput(
            fullName: "Paciente Ficticio", phone: "922222222", email: "ficticio@example.com",
            birthDate: BirthDate(year: 1990, month: 3, day: 1), documentId: "00000000",
            administrativeNotes: "Nota inventada", isUrgent: true
        ))
    }

    @Test
    func form_edit_loadFailure_blocksSave() async {
        repository.detailResult = .failure(AppError.network)
        let viewModel = makeViewModel(patientId: "p1")
        await load(viewModel)

        await save(viewModel)

        #expect(!viewModel.state.isReady)
        #expect(!viewModel.state.isSaving)
        #expect(viewModel.state.error == "Sin conexión. Revisa tu internet e inténtalo de nuevo.")
        #expect(repository.updated.isEmpty)
        #expect(repository.created.isEmpty)
    }

    @Test
    func form_edit_loadRetry_unblocksSave_andKeepsLaterTyping() async {
        repository.detailResult = .failure(AppError.notFound)
        let viewModel = makeViewModel(patientId: "p1")
        await load(viewModel)
        #expect(viewModel.state.error == "No encontramos este paciente.")

        repository.detailResult = .success(FakePatientRepository.patient())
        await load(viewModel)
        viewModel.onIntent(.phoneChanged("922222222"))
        await load(viewModel)

        #expect(viewModel.state.isReady)
        #expect(viewModel.state.phone == "922222222")
        #expect(repository.detailIds.count == 2)
    }

    @Test
    func form_save_twice_savesOnce() async {
        let viewModel = makeViewModel()
        type(into: viewModel)

        viewModel.onIntent(.save)
        viewModel.onIntent(.save)
        await viewModel.saveTask?.value
        // Also after the success, while the screen is closing.
        await save(viewModel)

        #expect(repository.created.count == 1)
        #expect(viewModel.consumeEffects().count == 1)
    }

    @Test
    func form_fieldChanges_whileSaving_areIgnored() async {
        let viewModel = makeViewModel()
        type(into: viewModel)
        viewModel.onIntent(.save)
        let saving = viewModel.state
        #expect(saving.isSaving)

        viewModel.onIntent(.fullNameChanged("Otro"))
        viewModel.onIntent(.phoneChanged("933333333"))
        viewModel.onIntent(.emailChanged("otro@example.com"))
        viewModel.onIntent(.birthDateChanged(BirthDate(year: 2000, month: 1, day: 1)))
        viewModel.onIntent(.documentIdChanged("11111111"))
        viewModel.onIntent(.notesChanged("Otra nota"))
        viewModel.onIntent(.urgentChanged(true))

        #expect(viewModel.state == saving)
        await viewModel.saveTask?.value
    }

    @Test
    func form_datePicker_acceptedWithoutChoosing_changesNothing() {
        let calendar = BirthDate.calendar(timeZone: .gmt)

        #expect(PatientFormIntent.accepting(nil, calendar: calendar) == nil)

        let chosen = BirthDate(year: 1990, month: 3, day: 1)
        #expect(
            PatientFormIntent.accepting(chosen.date(in: calendar), calendar: calendar)
                == .birthDateChanged(chosen)
        )
    }

    @Test
    func form_save_failure_keepsTypedValues() async {
        repository.saveResult = .failure(AppError.server)
        let viewModel = makeViewModel()
        type(into: viewModel)

        await save(viewModel)

        #expect(viewModel.state.fullName == "Paciente Nuevo")
        #expect(viewModel.state.phone == "911111111")
        #expect(viewModel.state.error == "Ocurrió un error en el servidor. Inténtalo de nuevo.")
        #expect(!viewModel.state.isSaving)
        #expect(viewModel.consumeEffects().isEmpty)

        repository.saveResult = .success(FakePatientRepository.patient())
        await save(viewModel)

        #expect(repository.created.count == 2)
        #expect(viewModel.state.error == nil)
    }

    @Test
    func form_save_invalidInput_showsTheRule_withoutCallingTheServer() async {
        let viewModel = makeViewModel()

        await save(viewModel)

        #expect(viewModel.state.error == "El nombre debe tener entre 3 y 180 caracteres.")
        #expect(repository.created.isEmpty)
    }

    @Test
    func form_hasUnsavedChanges_comparesWithWhatWasLoaded() async {
        repository.detailResult = .success(FakePatientRepository.patient())
        let viewModel = makeViewModel(patientId: "p1")
        #expect(!viewModel.hasUnsavedChanges)
        await load(viewModel)
        #expect(!viewModel.hasUnsavedChanges)

        viewModel.onIntent(.birthDateChanged(nil))
        #expect(viewModel.hasUnsavedChanges)

        viewModel.onIntent(.birthDateChanged(BirthDate(year: 1990, month: 3, day: 1)))
        #expect(!viewModel.hasUnsavedChanges)
    }

    @Test
    func form_hasUnsavedChanges_onANewPatient() {
        let viewModel = makeViewModel()
        #expect(!viewModel.hasUnsavedChanges)

        viewModel.onIntent(.urgentChanged(true))

        #expect(viewModel.hasUnsavedChanges)
    }

    @Test
    func form_showsSkeletonWhileLoadingPatientToEdit() async {
        repository.detailResult = .success(FakePatientRepository.patient())
        repository.holdsDetail = true
        let viewModel = makeViewModel(patientId: "p1")

        viewModel.onIntent(.load)
        #expect(viewModel.state.showSkeleton)
        while !repository.isHolding { await Task.yield() }
        repository.release()
        await viewModel.loadTask?.value

        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.isReady)
    }

    @Test
    func form_hidesSkeletonForNewPatient() async {
        let viewModel = makeViewModel()

        await load(viewModel)

        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.isReady)
    }

    @Test
    func form_hidesSkeletonOnLoadFailure() async {
        repository.detailResult = .failure(AppError.network)
        let viewModel = makeViewModel(patientId: "p1")

        await load(viewModel)

        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.error == "Sin conexión. Revisa tu internet e inténtalo de nuevo.")
    }

    @Test
    func form_birthDate_inLima_doesNotShift() async throws {
        let zone = try #require(TimeZone(identifier: "America/Lima"))
        let calendar = BirthDate.calendar(timeZone: zone)
        #expect(calendar.identifier == .gregorian)
        let viewModel = makeViewModel()
        type(into: viewModel)

        // The first and last hours of the day, where a UTC conversion would move it.
        for hour in [0, 23] {
            let picked = try #require(
                calendar.date(from: DateComponents(year: 1990, month: 3, day: 1, hour: hour))
            )
            #expect(BirthDate(date: picked, calendar: calendar) == BirthDate(year: 1990, month: 3, day: 1))
        }
        let date = BirthDate(year: 1990, month: 3, day: 1).date(in: calendar)
        viewModel.onIntent(.birthDateChanged(BirthDate(date: date, calendar: calendar)))
        await save(viewModel)

        let input = try #require(repository.created.first)
        #expect(PatientMapper.toRequest(input).birthDate == "1990-03-01")
    }

    /// Signing out removes the screen, which owns the view model and with it the draft.
    @Test
    func signOut_releasesTheDraft_evenWithARequestInFlight() async {
        repository.holdsDetail = true
        repository.detailResult = .success(FakePatientRepository.patient())
        var viewModel: PatientFormViewModel? = makeViewModel(patientId: "p1")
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
