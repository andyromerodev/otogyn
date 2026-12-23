/// An appointment with every field the detail screen shows and the edit form will send.
struct AppointmentDetail: Equatable, Identifiable, Sendable {
    let id: String
    let patientId: String
    let serviceId: String
    let professionalId: String?
    let patientName: String
    let serviceName: String
    let startAt: String
    let endAt: String
    let timeLabel: String
    let status: AppointmentStatus
    let statusLabel: String
    let isUrgent: Bool
    let reason: String?
    let notes: String?
    let agreedPrice: Double?
}
