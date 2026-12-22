/// Registers a new patient (`patientId == nil`) or edits an existing one.
@MainActor
final class PatientFormViewModel: MviViewModel<PatientFormState, PatientFormIntent, PatientFormEffect> {
    private let getPatientDetail: GetPatientDetailUseCase
    private let createPatient: CreatePatientUseCase
    private let updatePatient: UpdatePatientUseCase
    /// The values the form started with.
    private var original: PatientInput
    private(set) var loadTask: Task<Void, Never>?
    private(set) var saveTask: Task<Void, Never>?

    init(
        patientId: String? = nil,
        getPatientDetail: GetPatientDetailUseCase,
        createPatient: CreatePatientUseCase,
        updatePatient: UpdatePatientUseCase
    ) {
        self.getPatientDetail = getPatientDetail
        self.createPatient = createPatient
        self.updatePatient = updatePatient
        let initial = PatientFormState(patientId: patientId, isReady: patientId == nil)
        original = Self.input(of: initial)
        super.init(initialState: initial)
    }

    var hasUnsavedChanges: Bool {
        Self.input(of: state) != original
    }

    override func onIntent(_ intent: PatientFormIntent) {
        // What is being saved is what stays on screen.
        if state.isSaving { return }

        switch intent {
        case .load:
            load()
        case let .fullNameChanged(value):
            setState { $0.fullName = value }
        case let .phoneChanged(value):
            setState { $0.phone = value }
        case let .emailChanged(value):
            setState { $0.email = value }
        case let .birthDateChanged(value):
            setState { $0.birthDate = value }
        case let .documentIdChanged(value):
            setState { $0.documentId = value }
        case let .notesChanged(value):
            setState { $0.administrativeNotes = value }
        case let .urgentChanged(value):
            setState { $0.isUrgent = value }
        case .save:
            save()
        }
    }

    /// Only for an edit that has not loaded yet: a later load never overwrites what was typed.
    private func load() {
        guard let patientId = state.patientId, !state.isReady, !state.isLoading else { return }
        setState {
            $0.isLoading = true
            $0.error = nil
        }
        // Not retained while waiting, so signing out releases the draft.
        loadTask = Task { [weak self, getPatientDetail] in
            do {
                let patient = try await getPatientDetail(id: patientId)
                self?.fill(with: patient)
            } catch {
                self?.setState {
                    $0.isLoading = false
                    $0.error = PatientErrorMessage.of(error)
                }
            }
        }
    }

    private func fill(with patient: Patient) {
        setState {
            $0.fullName = patient.fullName
            $0.phone = patient.phone
            $0.email = patient.email ?? ""
            $0.birthDate = patient.birthDate
            $0.documentId = patient.documentId ?? ""
            $0.administrativeNotes = patient.administrativeNotes ?? ""
            $0.isUrgent = patient.isUrgent
            $0.isLoading = false
            $0.isReady = true
        }
        original = Self.input(of: state)
    }

    /// `isSaving` stays on after a success, so nothing is sent twice while the screen closes.
    private func save() {
        guard state.isReady, !state.isSaving else { return }
        setState {
            $0.isSaving = true
            $0.error = nil
        }
        let patientId = state.patientId
        let input = Self.input(of: state)

        saveTask = Task { [weak self, createPatient, updatePatient] in
            do {
                let patient = if let patientId {
                    try await updatePatient(id: patientId, input)
                } else {
                    try await createPatient(input)
                }
                self?.sendEffect(.saved(patient.id))
            } catch {
                self?.setState {
                    $0.isSaving = false
                    $0.error = PatientErrorMessage.of(error)
                }
            }
        }
    }

    /// As typed: the use cases trim and validate.
    private static func input(of state: PatientFormState) -> PatientInput {
        PatientInput(
            fullName: state.fullName,
            phone: state.phone,
            email: state.email,
            birthDate: state.birthDate,
            documentId: state.documentId,
            administrativeNotes: state.administrativeNotes,
            isUrgent: state.isUrgent
        )
    }
}
