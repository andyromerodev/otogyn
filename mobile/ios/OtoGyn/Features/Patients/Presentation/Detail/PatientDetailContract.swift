struct PatientDetailState: Equatable {
    var patient: Patient? = nil
    var isLoading = false
    var error: String? = nil

    var showSkeleton: Bool {
        isLoading && patient == nil
    }
}

enum PatientDetailIntent {
    case load
    case editClicked
}

enum PatientDetailEffect: Equatable {
    case openEdit(String)
}

/// What the detail and the form tell the user when a request fails.
enum PatientErrorMessage {
    static func of(_ error: Error) -> String {
        switch error as? AppError {
        case let .validation(message):
            message
        case .notFound:
            "No encontramos este paciente."
        case .network:
            "Sin conexión. Revisa tu internet e inténtalo de nuevo."
        case .unauthorized, .forbidden, .server, nil:
            "Ocurrió un error en el servidor. Inténtalo de nuevo."
        }
    }
}
