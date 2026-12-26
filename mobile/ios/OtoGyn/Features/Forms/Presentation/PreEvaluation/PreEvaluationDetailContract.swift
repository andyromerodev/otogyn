enum PreEvaluationConfirmation: Equatable {
    case createPatient
    case delete
}

struct PreEvaluationDetailState: Equatable {
    var form: PreEvaluationForm? = nil
    var isLoading = false
    var error: String? = nil
    var patientName: String? = nil
    /// One change at a time.
    var isBusy = false
    var actionError: String? = nil
    var confirmation: PreEvaluationConfirmation? = nil
    var isPickerOpen = false
    var patientSearch = ""
    var patientOptions: [PatientOption] = []
    var isLoadingPatients = false
    var patientsError: String? = nil
    var openingAttachmentKey: String? = nil
    var attachment: FormAttachment? = nil
}

enum PreEvaluationDetailIntent {
    case load
    case linkClicked
    case pickerClosed
    case patientSearchChanged(String)
    case patientSearchRetried
    case patientSelected(PatientOption)
    case createPatientClicked
    case deleteClicked
    case confirmationDismissed
    case confirmed(PreEvaluationConfirmation)
    case attachmentClicked(String)
    case attachmentClosed
    case patientClicked
}

enum PreEvaluationDetailEffect: Equatable {
    case changed
    case patientCreated
    case deleted
    case openPatient(String)
}
