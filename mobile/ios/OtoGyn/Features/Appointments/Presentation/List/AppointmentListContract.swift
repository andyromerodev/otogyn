struct AppointmentListState: Equatable {
    var appointments: [Appointment] = []
    var search = ""
    var filter: AppointmentFilter = .all
    var allTotal = 0
    var isLoading = false
    /// Only a user pull shows the pull-to-refresh indicator.
    var isRefreshing = false
    var showSkeleton = false
    var isLoadingMore = false
    var canLoadMore = false
    var error: String? = nil
}

enum AppointmentListIntent {
    case load
    /// User pull: keeps content and shows the pull-to-refresh indicator.
    case refresh
    /// An appointment changed elsewhere: silent refresh when the list was already loaded.
    case appointmentChanged
    case searchChanged(String)
    case filterSelected(AppointmentFilter)
    case loadMore
    case appointmentClicked(String)
    case createClicked
}

enum AppointmentListEffect: Equatable {
    case openDetail(String)
    case openCreate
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
