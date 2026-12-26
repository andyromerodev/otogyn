struct FinanceOverviewState: Equatable {
    private static let chipCount = 3
    private static let latestCount = 4

    var summary: FinanceSummary? = nil
    var selectedMonthKey: String? = nil
    /// The month `movements` belongs to.
    var loadedMonthKey: String? = nil
    var movements: [Movement] = []
    var isLoading = false
    var error: String? = nil

    /// The current month and the two before it, newest first.
    var chips: [FinanceMonth] {
        Array((summary?.months ?? []).suffix(Self.chipCount).reversed())
    }

    var month: FinanceMonth? {
        summary?.months.first { $0.monthKey == selectedMonthKey }
    }

    var previousMonth: FinanceMonth? {
        guard let months = summary?.months,
              let index = months.firstIndex(where: { $0.monthKey == selectedMonthKey }),
              index > 0
        else { return nil }
        return months[index - 1]
    }

    var latestMovements: [Movement] {
        Array(movements.prefix(Self.latestCount))
    }

    var hasContent: Bool {
        month != nil && loadedMonthKey == selectedMonthKey
    }

    /// First load and month changes; a refresh keeps the content on screen.
    var showSkeleton: Bool {
        isLoading && !hasContent
    }
}

enum FinanceOverviewIntent: Equatable {
    case load
    case retry
    case refresh
    case monthSelected(String)
    case viewAllClicked
    case registerPaymentClicked
    case registerExpenseClicked
    case movementClicked(Movement)
    /// A payment or expense was registered, edited or deleted.
    case movementChanged
}

enum FinanceOverviewEffect: Equatable {
    case openMovements
    case openPaymentForm
    case openExpenseForm
    case openEditor(Movement)
}

enum FinanceErrorMessage {
    static func of(_ error: Error) -> String {
        switch error as? AppError {
        case let .validation(message):
            message
        case .network:
            "Sin conexión. Revisa tu internet e inténtalo de nuevo."
        case .forbidden:
            "No tienes permiso para ver las finanzas."
        case .unauthorized, .notFound, .server, nil:
            "Ocurrió un error en el servidor. Inténtalo de nuevo."
        }
    }
}
