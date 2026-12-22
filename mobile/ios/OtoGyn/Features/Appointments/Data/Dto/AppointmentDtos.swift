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

/// A row of `GET /api/appointments/patients`. Only the fields the picker needs.
struct PatientOptionDto: Decodable, Sendable {
    let id: String
    let fullName: String
}

/// A row of `GET /api/services`. Unknown fields are ignored.
struct ServiceDto: Decodable, Sendable {
    let id: String
    let name: String
    let defaultDurationMinutes: Int
    let price: Double?
    let isActive: Bool
}

/// An item of `GET /api/appointments/available-slots`.
struct SlotDto: Decodable, Sendable {
    let startsAt: String
    let endsAt: String
    let durationMinutes: Int
}

/// Body of create and update. The update replaces the whole appointment,
/// so every field travels, as `null` when it has no value.
struct AppointmentRequestDto: Encodable, Sendable, Equatable {
    let patientId: String
    let serviceId: String
    let agreedPrice: Double?
    let professionalId: String?
    let startAt: String
    let isUrgent: Bool
    let reason: String?
    let notes: String?

    private enum CodingKeys: String, CodingKey {
        case patientId, serviceId, agreedPrice, professionalId, startAt, isUrgent, reason, notes
    }

    // The synthesized one omits nil values.
    func encode(to encoder: Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(patientId, forKey: .patientId)
        try container.encode(serviceId, forKey: .serviceId)
        try container.encode(agreedPrice, forKey: .agreedPrice)
        try container.encode(professionalId, forKey: .professionalId)
        try container.encode(startAt, forKey: .startAt)
        try container.encode(isUrgent, forKey: .isUrgent)
        try container.encode(reason, forKey: .reason)
        try container.encode(notes, forKey: .notes)
    }
}
