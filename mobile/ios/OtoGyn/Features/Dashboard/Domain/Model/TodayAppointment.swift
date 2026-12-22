/// `status` travels as the API sends it; the UI shows `statusLabel`.
struct TodayAppointment: Equatable, Identifiable, Sendable {
    let id: String
    let patientName: String
    let serviceName: String
    let timeLabel: String
    let status: String
    let statusLabel: String
    let isUrgent: Bool
}
