struct DashboardData: Equatable, Sendable {
    let summary: DashboardSummary
    let appointments: [TodayAppointment]
}
