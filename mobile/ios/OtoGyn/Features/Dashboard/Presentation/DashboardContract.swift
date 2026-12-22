struct DashboardState: Equatable {
    var summary: DashboardSummary? = nil
    var appointments: [TodayAppointment] = []
    var isLoading = false
    var showSkeleton = false
    var error: String? = nil
}

enum DashboardIntent {
    case load
    case refresh
    case appointmentClicked(String)
}

enum DashboardEffect: Equatable {
    case openDetail(String)
}

/// What the dashboard tells the user when a request fails.
enum DashboardErrorMessage {
    static func of(_ error: Error) -> String {
        switch error as? AppError {
        case let .validation(message):
            message
        case .network:
            "Sin conexión. Revisa tu internet e inténtalo de nuevo."
        case .notFound, .unauthorized, .forbidden, .server, nil:
            "Ocurrió un error en el servidor. Inténtalo de nuevo."
        }
    }
}
