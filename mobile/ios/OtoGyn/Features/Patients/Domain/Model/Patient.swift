struct Patient: Equatable, Identifiable, Sendable {
    let id: String
    let fullName: String
    let phone: String
    let email: String?
    let birthDate: BirthDate?
    let documentId: String?
    let administrativeNotes: String?
    let isUrgent: Bool
    let hasUrgentAppointment: Bool
}
