struct AppointmentListState: Equatable {
    var appointments: [Appointment] = []
    var search = ""
    var filter: AppointmentFilter = .all
    var allTotal = 0
    var isLoading = false
    var showSkeleton = false
    var isLoadingMore = false
    var canLoadMore = false
    var error: String? = nil
}

enum AppointmentListIntent {
    case load
    case refresh
    case searchChanged(String)
    case filterSelected(AppointmentFilter)
    case loadMore
    case appointmentClicked(String)
}

enum AppointmentListEffect: Equatable {
    case openDetail(String)
}

/// What the appointment screens say about a failure. Server rejections keep their message.
enum AppointmentErrorMessage {
    static func of(_ error: Error) -> String {
        switch error as? AppError {
        case let .validation(message):
            message
        case .notFound:
            "No encontramos esta cita."
        case .network:
            "Sin conexión. Revisa tu internet e inténtalo de nuevo."
        case .unauthorized, .forbidden, .server, nil:
            "Ocurrió un error en el servidor. Inténtalo de nuevo."
        }
    }
}
