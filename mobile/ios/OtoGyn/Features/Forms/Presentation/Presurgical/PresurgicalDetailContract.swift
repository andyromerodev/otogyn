struct PresurgicalDetailState: Equatable {
    var form: PresurgicalForm? = nil
    var isLoading = false
    var error: String? = nil
    var isMarking = false
    var actionError: String? = nil
}

enum PresurgicalDetailIntent {
    case load
    case reviewClicked
    case patientClicked
}

enum PresurgicalDetailEffect: Equatable {
    case changed
    case openPatient(String)
}
