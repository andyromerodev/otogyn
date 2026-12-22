struct DashboardSummary: Equatable, Sendable {
    let totalToday: Int
    let completedToday: Int
    let pendingToday: Int
    let urgentToday: Int
    let activeConsultationLabel: String?
}
