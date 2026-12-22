@MainActor
final class PatientDetailViewModel: MviViewModel<PatientDetailState, PatientDetailIntent, PatientDetailEffect> {
    private let patientId: String
    /// Only the list knows it: the detail response does not include it.
    private let hasUrgentAppointment: Bool
    private let getPatientDetail: GetPatientDetailUseCase
    private(set) var loadTask: Task<Void, Never>?

    init(patientId: String, hasUrgentAppointment: Bool = false, getPatientDetail: GetPatientDetailUseCase) {
        self.patientId = patientId
        self.hasUrgentAppointment = hasUrgentAppointment
        self.getPatientDetail = getPatientDetail
        super.init(initialState: PatientDetailState())
    }

    override func onIntent(_ intent: PatientDetailIntent) {
        switch intent {
        case .load:
            load()
        case .editClicked:
            if state.patient != nil {
                sendEffect(.openEdit(patientId))
            }
        }
    }

    /// The patient on screen stays while it reloads, and if the reload fails.
    private func load() {
        loadTask?.cancel()
        setState {
            $0.isLoading = true
            $0.error = nil
        }
        // Not retained while waiting, so signing out releases the patient data.
        loadTask = Task { [weak self, getPatientDetail, patientId] in
            do {
                let patient = try await getPatientDetail(id: patientId)
                guard !Task.isCancelled else { return }
                self?.show(patient)
            } catch {
                guard !Task.isCancelled else { return }
                self?.fail(error)
            }
        }
    }

    private func show(_ patient: Patient) {
        let merged = Patient(
            id: patient.id,
            fullName: patient.fullName,
            phone: patient.phone,
            email: patient.email,
            birthDate: patient.birthDate,
            documentId: patient.documentId,
            administrativeNotes: patient.administrativeNotes,
            isUrgent: patient.isUrgent,
            hasUrgentAppointment: patient.hasUrgentAppointment || hasUrgentAppointment
        )
        setState {
            $0.patient = merged
            $0.isLoading = false
        }
    }

    private func fail(_ error: Error) {
        setState {
            if (error as? AppError) == .notFound {
                $0.patient = nil
            }
            $0.isLoading = false
            $0.error = PatientErrorMessage.of(error)
        }
    }
}
