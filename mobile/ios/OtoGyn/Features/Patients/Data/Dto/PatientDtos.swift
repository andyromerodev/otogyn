/// A patient as the API sends it. Only the list items carry `hasUrgentAppointment`.
struct PatientDto: Decodable, Sendable {
    let id: String
    let fullName: String
    let phone: String
    let email: String?
    let birthDate: String?
    let documentId: String?
    let administrativeNotes: String?
    let isUrgent: Bool
    let hasUrgentAppointment: Bool?
}

/// Body of `GET /api/patients`.
struct PatientPageDto: Decodable, Sendable {
    let items: [PatientDto]
    let total: Int
    let allTotal: Int
    let page: Int
    let totalPages: Int
}

/// Body of the create and update requests. The update replaces the patient,
/// so every field travels, as `null` when it has no value.
struct PatientRequestDto: Encodable, Sendable {
    let fullName: String
    let phone: String
    let email: String?
    let birthDate: String?
    let documentId: String?
    let administrativeNotes: String?
    let isUrgent: Bool

    private enum CodingKeys: String, CodingKey {
        case fullName, phone, email, birthDate, documentId, administrativeNotes, isUrgent
    }

    // The synthesized one omits nil values.
    func encode(to encoder: Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(fullName, forKey: .fullName)
        try container.encode(phone, forKey: .phone)
        try container.encode(email, forKey: .email)
        try container.encode(birthDate, forKey: .birthDate)
        try container.encode(documentId, forKey: .documentId)
        try container.encode(administrativeNotes, forKey: .administrativeNotes)
        try container.encode(isUrgent, forKey: .isUrgent)
    }
}
