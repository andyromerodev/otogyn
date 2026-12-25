struct DashboardState: Equatable {
    var summary: DashboardSummary? = nil
    var appointments: [TodayAppointment] = []
    var isLoading = false
    /// Only a user pull shows the pull-to-refresh indicator.
    var isRefreshing = false
    var showSkeleton = false
    var error: String? = nil
}

enum DashboardIntent {
    case load
    /// User pull: keeps content and shows the pull-to-refresh indicator.
    case refresh
    /// Returning to the Inicio tab: refreshes silently when there is content.
    case tabShown
    /// The app came back to the foreground: refreshes silently when there is content.
    case foregrounded
    /// An appointment changed elsewhere: refreshes silently when there is content.
    case appointmentChanged
    case appointmentClicked(String)
    case allAppointmentsClicked
    case newAppointmentClicked
}

enum DashboardEffect: Equatable {
    case openDetail(String)
    case openAppointments
    case openCreate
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
