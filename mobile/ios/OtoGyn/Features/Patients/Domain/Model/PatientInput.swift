struct PatientInput: Equatable, Sendable {
    let fullName: String
    let phone: String
    let email: String?
    let birthDate: BirthDate?
    let documentId: String?
    let administrativeNotes: String?
    let isUrgent: Bool
}
