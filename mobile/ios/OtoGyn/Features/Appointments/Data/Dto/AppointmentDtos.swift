/// A row of `GET /api/appointments`. The endpoint sends more fields.
struct AppointmentDto: Decodable, Sendable {
    let id: String
    let patientId: String
    let serviceId: String
    let professionalId: String?
    let patientName: String
    let serviceName: String
    let startAt: String
    let endAt: String
    let timeLabel: String
    let status: String
    let statusLabel: String
    let isUrgent: Bool
    let reason: String?
    let notes: String?
}

/// Response of `GET /api/appointments/:id`.
struct AppointmentDetailDto: Decodable, Sendable {
    let id: String
    let patientId: String
    let serviceId: String
    let professionalId: String?
    let patientName: String
    let serviceName: String
    let startAt: String
    let endAt: String
    let timeLabel: String
    let status: String
    let statusLabel: String
    let isUrgent: Bool
    let reason: String?
    let notes: String?
    let agreedPrice: Double?
}

/// Response of `GET /api/appointments`.
struct AppointmentPageDto: Decodable, Sendable {
    let items: [AppointmentDto]
    let total: Int
    let allTotal: Int
    let page: Int
    let pageSize: Int
    let totalPages: Int
}

/// Body of `POST /api/appointments/:id/status`.
struct ChangeStatusRequestDto: Encodable, Sendable {
    let status: String
}
