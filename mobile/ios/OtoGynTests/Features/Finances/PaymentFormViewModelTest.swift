import Testing

@testable import OtoGyn

@MainActor
struct PaymentFormViewModelTest {
    private let repository = FakeFinanceRepository()
    private let patients = FakeAppointmentRepository()

    private func makeViewModel() -> PaymentFormViewModel {
        PaymentFormViewModel(
            registerPayment: RegisterPaymentUseCase(repository: repository),
            listPatientOptions: ListPatientOptionsUseCase(repository: patients),
            initialDate: "2026-12-26",
            sleep: { _ in }
        )
    }

    private func filled() -> PaymentFormViewModel {
        let viewModel = makeViewModel()
        viewModel.onIntent(.conceptChanged("Consulta"))
        viewModel.onIntent(.amountChanged("150,50"))
        return viewModel
    }

    @Test
    func startsWithCashAndToday() {
        let state = makeViewModel().state

        #expect(state.method == .cash)
        #expect(state.date == "2026-12-26")
        #expect(!makeViewModel().hasUnsavedChanges)
    }

    @Test
    func save_sendsTheDraftAndEmitsSaved() async {
        let viewModel = filled()
        viewModel.onIntent(.methodChanged(.card))
        viewModel.onIntent(.dateSelected("2026-12-03"))
        viewModel.onIntent(.patientSelected(PatientOption(id: "p1", fullName: "Ana")))
        viewModel.onIntent(.notesChanged("Pagó completo"))
        #expect(viewModel.hasUnsavedChanges)

        viewModel.onIntent(.save)
        #expect(viewModel.state.isSaving)
        viewModel.onIntent(.save)
        await viewModel.saveTask?.value

        #expect(repository.registered == [PaymentDraft(
            concept: "Consulta", amount: 150.5, method: .card, paidOn: "2026-12-03",
            patientId: "p1", notes: "Pagó completo"
        )])
        #expect(viewModel.consumeEffects() == [.saved])
    }

    @Test
    func save_withAnUnreadableAmount_doesNotCall() {
        let viewModel = filled()
        viewModel.onIntent(.amountChanged("1,234.50"))

        viewModel.onIntent(.save)

        #expect(viewModel.state.error == "Ingresa un monto válido.")
        #expect(repository.registered.isEmpty)
    }

    @Test
    func save_showsTheServerMessage() async {
        repository.registerError = AppError.validation("Paciente no encontrado")
        let viewModel = filled()

        viewModel.onIntent(.save)
        await viewModel.saveTask?.value

        #expect(viewModel.state.error == "Paciente no encontrado")
        #expect(!viewModel.state.isSaving)
        #expect(viewModel.consumeEffects().isEmpty)
    }

    @Test
    func patientPicker_searchesSelectsAndClears() async {
        let viewModel = makeViewModel()

        viewModel.onIntent(.patientPickerOpened)
        await viewModel.patientSearchTask?.value
        #expect(viewModel.state.isPatientPickerOpen)
        viewModel.onIntent(.patientSearchChanged("ana"))
        await viewModel.patientSearchTask?.value
        #expect(!viewModel.state.isLoadingPatients)

        viewModel.onIntent(.patientSelected(PatientOption(id: "p1", fullName: "Ana")))
        #expect(!viewModel.state.isPatientPickerOpen)
        #expect(viewModel.state.patientName == "Ana")

        viewModel.onIntent(.patientCleared)
        #expect(viewModel.state.patientId == nil)
        #expect(viewModel.state.patientName.isEmpty)
    }
}
