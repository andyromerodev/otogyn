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

    private func editing(patient: String? = "pa") -> PaymentFormViewModel {
        var payment = Movement(
            id: "p1", kind: .payment(patientName: patient == nil ? nil : "Ana", method: .card),
            // 23:30 on December 2nd in Lima.
            description: "Consulta", amount: 150.5, date: FinanceFixtures.date("2026-12-03T04:30:00Z")
        )
        payment.patientId = patient
        payment.notes = "Nota"
        return PaymentFormViewModel(
            registerPayment: RegisterPaymentUseCase(repository: repository),
            listPatientOptions: ListPatientOptionsUseCase(repository: patients),
            editing: PaymentFormViewModel.Editing(
                payment: payment,
                update: UpdatePaymentUseCase(repository: repository),
                delete: DeletePaymentUseCase(repository: repository)
            ),
            sleep: { _ in }
        )
    }

    @Test
    func edit_startsPrefilledAndClean() {
        let viewModel = editing()

        #expect(viewModel.isEditing)
        #expect(viewModel.state == PaymentFormState(
            concept: "Consulta", amount: "150.50", method: .card, date: "2026-12-02",
            patientId: "pa", patientName: "Ana", notes: "Nota"
        ))
        #expect(!viewModel.hasUnsavedChanges)
        viewModel.onIntent(.notesChanged(""))
        #expect(viewModel.hasUnsavedChanges)
    }

    @Test
    func edit_savesAnUpdateKeepingTheUntouchedDate() async {
        let viewModel = editing()
        viewModel.onIntent(.patientCleared)
        viewModel.onIntent(.notesChanged("  "))

        viewModel.onIntent(.save)
        await viewModel.saveTask?.value

        #expect(repository.registered.isEmpty)
        #expect(repository.updatedPayments == [FakeFinanceRepository.PaymentUpdate(
            id: "p1",
            draft: PaymentDraft(
                concept: "Consulta", amount: 150.5, method: .card, paidOn: "2026-12-02",
                patientId: nil, notes: nil
            ),
            keepsDate: true
        )])
        #expect(viewModel.consumeEffects() == [.saved])
    }

    @Test
    func edit_sendsAChangedDate() async {
        let viewModel = editing()
        viewModel.onIntent(.dateSelected("2026-12-05"))

        viewModel.onIntent(.save)
        await viewModel.saveTask?.value

        #expect(repository.updatedPayments.first?.keepsDate == false)
        #expect(repository.updatedPayments.first?.draft.paidOn == "2026-12-05")
    }

    @Test
    func delete_removesOnceAndBlocksOtherSubmits() async {
        let viewModel = editing()

        viewModel.onIntent(.delete)
        #expect(viewModel.state.isBusy)
        viewModel.onIntent(.delete)
        viewModel.onIntent(.save)
        await viewModel.saveTask?.value

        #expect(repository.deletedPayments == ["p1"])
        #expect(repository.updatedPayments.isEmpty)
        #expect(viewModel.consumeEffects() == [.deleted])
    }

    @Test
    func delete_failure_keepsTheFormWithTheServerMessage() async {
        repository.changeError = AppError.validation("Pago no encontrado")
        let viewModel = editing()

        viewModel.onIntent(.delete)
        await viewModel.saveTask?.value

        #expect(viewModel.state.error == "Pago no encontrado")
        #expect(!viewModel.state.isBusy)
        #expect(viewModel.consumeEffects().isEmpty)
    }

    @Test
    func delete_doesNothingOnANewPayment() {
        let viewModel = filled()

        viewModel.onIntent(.delete)

        #expect(!viewModel.state.isBusy)
        #expect(repository.deletedPayments.isEmpty)
    }
}
