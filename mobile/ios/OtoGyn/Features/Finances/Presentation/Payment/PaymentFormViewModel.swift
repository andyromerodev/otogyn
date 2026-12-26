@MainActor
final class PaymentFormViewModel: MviViewModel<PaymentFormState, PaymentFormIntent, PaymentFormEffect> {
    typealias Sleep = @Sendable (Duration) async throws -> Void

    private static let searchDelay = Duration.milliseconds(300)

    private let registerPayment: RegisterPaymentUseCase
    private let listPatientOptions: ListPatientOptionsUseCase
    private let sleep: Sleep
    private let original: PaymentFormState

    private(set) var saveTask: Task<Void, Never>?
    private(set) var patientSearchTask: Task<Void, Never>?

    init(
        registerPayment: RegisterPaymentUseCase,
        listPatientOptions: ListPatientOptionsUseCase,
        initialDate: String = AppointmentFormatting.todayInLima(),
        sleep: @escaping Sleep = { try await Task.sleep(for: $0) }
    ) {
        self.registerPayment = registerPayment
        self.listPatientOptions = listPatientOptions
        self.sleep = sleep
        let initial = PaymentFormState(date: initialDate)
        original = initial
        super.init(initialState: initial)
    }

    var hasUnsavedChanges: Bool {
        state.concept != original.concept || state.amount != original.amount
            || state.method != original.method || state.date != original.date
            || state.patientId != original.patientId || state.notes != original.notes
    }

    override func onIntent(_ intent: PaymentFormIntent) {
        // What is being saved is what stays on screen.
        if state.isSaving { return }
        switch intent {
        case let .conceptChanged(value):
            setState { $0.concept = value }
        case let .amountChanged(value):
            setState { $0.amount = value }
        case let .methodChanged(value):
            setState { $0.method = value }
        case let .dateSelected(value):
            setState { $0.date = value }
        case let .notesChanged(value):
            setState { $0.notes = value }
        case .patientPickerOpened:
            setState {
                $0.isPatientPickerOpen = true
                $0.patientSearch = ""
                $0.patientOptions = []
            }
            loadPatients(search: "", delay: nil)
        case .patientPickerClosed:
            closePatientPicker()
        case let .patientSearchChanged(value):
            guard value != state.patientSearch else { return }
            setState { $0.patientSearch = value }
            loadPatients(search: value, delay: Self.searchDelay)
        case let .patientSelected(patient):
            setState {
                $0.patientId = patient.id
                $0.patientName = patient.fullName
            }
            closePatientPicker()
        case .patientCleared:
            setState {
                $0.patientId = nil
                $0.patientName = ""
            }
        case .save:
            save()
        }
    }

    private func closePatientPicker() {
        patientSearchTask?.cancel()
        setState {
            $0.isPatientPickerOpen = false
            $0.patientSearch = ""
            $0.patientOptions = []
            $0.isLoadingPatients = false
            $0.patientsError = nil
        }
    }

    private func loadPatients(search: String, delay: Duration?) {
        patientSearchTask?.cancel()
        setState {
            $0.isLoadingPatients = true
            $0.patientsError = nil
        }
        patientSearchTask = Task { [weak self, listPatientOptions, sleep] in
            do {
                if let delay {
                    try await sleep(delay)
                }
                let options = try await listPatientOptions(search: search)
                guard !Task.isCancelled else { return }
                self?.setState {
                    $0.patientOptions = options
                    $0.isLoadingPatients = false
                }
            } catch {
                guard !Task.isCancelled else { return }
                self?.setState {
                    $0.patientOptions = []
                    $0.isLoadingPatients = false
                    $0.patientsError = FinanceErrorMessage.of(error)
                }
            }
        }
    }

    private func save() {
        guard let amount = FinanceFormatting.parseAmount(state.amount) else {
            setState { $0.error = "Ingresa un monto válido." }
            return
        }
        let draft = PaymentDraft(
            concept: state.concept,
            amount: amount,
            method: state.method,
            paidOn: state.date,
            patientId: state.patientId,
            notes: state.notes
        )
        setState {
            $0.isSaving = true
            $0.error = nil
        }
        saveTask = Task { [weak self, registerPayment] in
            do {
                try await registerPayment(draft)
                guard !Task.isCancelled else { return }
                self?.setState { $0.isSaving = false }
                self?.sendEffect(.saved)
            } catch {
                guard !Task.isCancelled else { return }
                self?.setState {
                    $0.isSaving = false
                    $0.error = FinanceErrorMessage.of(error)
                }
            }
        }
    }
}
