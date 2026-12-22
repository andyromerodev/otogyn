struct CalendarState: Equatable {
    /// Lima local `yyyy-MM-dd` date shown in the grid and whose agenda is loaded.
    var selectedDate = ""
    var month: CalendarMonth? = nil
    var day: CalendarDay? = nil
    var isLoadingMonth = false
    var isLoadingDay = false
    /// Only a user pull shows the pull-to-refresh indicator.
    var isRefreshing = false
    var error: String? = nil

    var showMonthSkeleton: Bool {
        isLoadingMonth && month == nil
    }

    var showDaySkeleton: Bool {
        isLoadingDay && day == nil
    }

    /// Empty or non-workday notice for the selected day, or nil when there is nothing to say.
    var emptyDayMessage: String? {
        guard let current = day else { return nil }
        if !current.isWorkday { return "No es día laborable." }
        if current.appointments.isEmpty && current.blockedSlots.isEmpty {
            return "No hay citas registradas para este día."
        }
        return nil
    }
}

enum CalendarIntent {
    /// First load and retry.
    case load
    /// User pull: keeps content and shows the pull-to-refresh indicator.
    case refresh
    /// Returning to the Calendario tab: refreshes silently when there is content.
    case tabShown
    /// The app came back to the foreground: refreshes silently when there is content.
    case foregrounded
    case daySelected(String)
    case previousMonth
    case nextMonth
    case appointmentClicked(String)
    /// An appointment changed elsewhere: refreshes silently, also cancelling a pending load.
    case appointmentChanged
}

enum CalendarEffect: Equatable {
    case openDetail(String)
}

/// What the calendar says about a failure. Server rejections keep their message.
enum CalendarErrorMessage {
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
