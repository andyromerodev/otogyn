/// Response of `GET /api/dashboard/summary`.
struct DashboardSummaryDto: Decodable, Sendable {
    let totalToday: Int
    let completedToday: Int
    let pendingToday: Int
    let urgentToday: Int
    let activeConsultationLabel: String?
}

/// Items of `GET /api/appointments/today`. The endpoint sends more fields.
struct TodayAppointmentDto: Decodable, Sendable {
    let id: String
    let patientName: String
    let serviceName: String
    let timeLabel: String
    let status: String
    let statusLabel: String
    let isUrgent: Bool
}
