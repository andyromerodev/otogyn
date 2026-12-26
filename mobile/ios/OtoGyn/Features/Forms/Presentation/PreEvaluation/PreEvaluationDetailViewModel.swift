@MainActor
final class PreEvaluationDetailViewModel:
    MviViewModel<PreEvaluationDetailState, PreEvaluationDetailIntent, PreEvaluationDetailEffect> {
    typealias Sleep = @Sendable (Duration) async throws -> Void

    struct UseCases {
        let get: GetPreEvaluationFormUseCase
        let delete: DeletePreEvaluationFormUseCase
        let link: LinkPreEvaluationFormUseCase
        let createPatient: CreatePatientFromPreEvaluationUseCase
        let attachment: GetFormAttachmentUseCase
        /// Patient data belongs to other features, handed in by the container.
        let patientOptions: @Sendable (String) async throws -> [PatientOption]
        let patientName: @Sendable (String) async throws -> String
    }

    private let formId: String
    private let useCases: UseCases
    private let sleep: Sleep
    private(set) var loadTask: Task<Void, Never>?
    private(set) var actionTask: Task<Void, Never>?
    private(set) var patientsTask: Task<Void, Never>?
    private(set) var attachmentTask: Task<Void, Never>?

    init(
        formId: String,
        useCases: UseCases,
        sleep: @escaping Sleep = { try await Task.sleep(for: $0) }
    ) {
        self.formId = formId
        self.useCases = useCases
        self.sleep = sleep
        super.init(initialState: PreEvaluationDetailState())
    }

    override func onIntent(_ intent: PreEvaluationDetailIntent) {
        switch intent {
        case .load:
            load()
        case .linkClicked:
            guard !state.isBusy else { return }
            setState {
                $0.isPickerOpen = true
                $0.actionError = nil
                $0.patientSearch = ""
                $0.patientOptions = []
            }
            searchPatients()
        case .pickerClosed:
            patientsTask?.cancel()
            setState { $0.isPickerOpen = false }
        case let .patientSearchChanged(search):
            guard search != state.patientSearch else { return }
            setState { $0.patientSearch = search }
            searchPatients(after: .milliseconds(300))
        case .patientSearchRetried:
            searchPatients()
        case let .patientSelected(patient):
            link(patient)
        case .createPatientClicked:
            confirm(.createPatient)
        case .deleteClicked:
            confirm(.delete)
        case .confirmationDismissed:
            setState { $0.confirmation = nil }
        case let .confirmed(confirmation):
            setState { $0.confirmation = nil }
            switch confirmation {
            case .createPatient: createPatient()
            case .delete: delete()
            }
        case let .attachmentClicked(key):
            open(key)
        case .attachmentClosed:
            attachmentTask?.cancel()
            setState {
                $0.attachment = nil
                $0.openingAttachmentKey = nil
            }
        case .patientClicked:
            guard !state.isBusy, let id = state.form?.patientId else { return }
            sendEffect(.openPatient(id))
        }
    }

    private func confirm(_ confirmation: PreEvaluationConfirmation) {
        guard !state.isBusy else { return }
        setState {
            $0.confirmation = confirmation
            $0.actionError = nil
        }
    }

    private func load() {
        guard !state.isLoading, state.form == nil else { return }
        setState {
            $0.isLoading = true
            $0.error = nil
        }
        loadTask = Task { [weak self] in
            do {
                try await self?.reread()
                self?.setState { $0.isLoading = false }
            } catch {
                self?.setState {
                    $0.isLoading = false
                    $0.error = FormsFormatting.message(for: error, fallback: "No se pudo cargar el formulario.")
                }
            }
        }
    }

    private func searchPatients(after delay: Duration? = nil) {
        patientsTask?.cancel()
        let search = state.patientSearch
        setState {
            $0.isLoadingPatients = true
            $0.patientsError = nil
        }
        patientsTask = Task { [weak self, useCases, sleep] in
            do {
                if let delay {
                    try await sleep(delay)
                }
                let options = try await useCases.patientOptions(search)
                guard !Task.isCancelled else { return }
                self?.setState {
                    $0.patientOptions = options
                    $0.isLoadingPatients = false
                }
            } catch {
                guard !Task.isCancelled else { return }
                let message = FormsFormatting.message(for: error, fallback: "No se pudieron cargar los pacientes.")
                self?.setState {
                    $0.patientOptions = []
                    $0.patientsError = message
                    $0.isLoadingPatients = false
                }
            }
        }
    }

    /// Runs one change. A failed one may still have been saved (a timeout), so the form is read
    /// again before anything can be retried, and the lists are told.
    private func run(
        fallback: String,
        onFailure effects: [PreEvaluationDetailEffect] = [.changed],
        _ action: @escaping @MainActor () async throws -> Void
    ) {
        guard !state.isBusy, state.form != nil else { return }
        setState {
            $0.isBusy = true
            $0.actionError = nil
        }
        actionTask = Task { [weak self] in
            do {
                try await action()
                self?.setState { $0.isBusy = false }
            } catch {
                await self?.recover(from: FormsFormatting.message(for: error, fallback: fallback))
                effects.forEach { self?.sendEffect($0) }
            }
        }
    }

    private func recover(from message: String) async {
        do {
            try await reread()
            setState {
                $0.isBusy = false
                $0.actionError = message
            }
        } catch {
            // Without a fresh copy the old one goes away; retrying reads it again.
            setState {
                $0.form = nil
                $0.patientName = nil
                $0.isBusy = false
                $0.error = message
            }
        }
    }

    @discardableResult
    private func reread() async throws -> PreEvaluationForm {
        let form = try await useCases.get(id: formId)
        var name: String?
        if let patientId = form.patientId {
            // The form still shows as linked when only the name cannot be read.
            name = try? await useCases.patientName(patientId)
        }
        setState {
            $0.form = form
            $0.patientName = name
        }
        return form
    }

    private func link(_ patient: PatientOption) {
        guard !state.isBusy, state.form?.patientId == nil else { return }
        setState { $0.isPickerOpen = false }
        run(fallback: "No se pudo vincular el paciente.") { [weak self, useCases, formId] in
            let form = try await useCases.link(id: formId, patientId: patient.id)
            self?.setState {
                $0.form = form
                $0.patientName = patient.fullName
            }
            self?.sendEffect(.changed)
        }
    }

    private func createPatient() {
        guard state.form?.patientId == nil else { return }
        run(fallback: "No se pudo crear el paciente.", onFailure: [.patientCreated, .changed]) {
            [weak self, useCases, formId] in
            // An earlier attempt may have created it already.
            guard let current = try await self?.reread() else { return }
            if current.patientId == nil {
                let result = try await useCases.createPatient(id: formId)
                self?.setState {
                    $0.form = result.form
                    $0.patientName = result.patientName
                }
            }
            self?.sendEffect(.patientCreated)
            self?.sendEffect(.changed)
        }
    }

    private func delete() {
        run(fallback: "No se pudo eliminar el formulario de pre-evaluación.") { [weak self, useCases, formId] in
            try await useCases.delete(id: formId)
            self?.sendEffect(.deleted)
        }
    }

    private func open(_ key: String) {
        guard state.openingAttachmentKey == nil, state.attachment == nil else { return }
        setState {
            $0.openingAttachmentKey = key
            $0.actionError = nil
        }
        attachmentTask = Task { [weak self, useCases, formId] in
            let fallback = "No se pudo abrir el archivo."
            do {
                let attachment = try await useCases.attachment(formId: formId, key: key)
                guard !Task.isCancelled else { return }
                self?.setState {
                    $0.openingAttachmentKey = nil
                    if attachment.kind == .unsupported {
                        $0.actionError = fallback
                    } else {
                        $0.attachment = attachment
                    }
                }
            } catch {
                guard !Task.isCancelled else { return }
                self?.setState {
                    $0.openingAttachmentKey = nil
                    $0.actionError = (error as? AppError) == .notFound
                        ? "Archivo adjunto no encontrado."
                        : FormsFormatting.message(for: error, fallback: fallback)
                }
            }
        }
    }
}
