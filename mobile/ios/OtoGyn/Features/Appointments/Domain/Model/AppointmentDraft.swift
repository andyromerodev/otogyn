/// Every field the API requires on create and update. `startAt` is a Lima local
/// `yyyy-MM-dd'T'HH:mm` value, and the hidden fields (`agreedPrice`, `professionalId`)
/// travel even when the form did not change them.
struct AppointmentDraft: Equatable, Sendable {
    let patientId: String
    let serviceId: String
    let agreedPrice: Double?
    let professionalId: String?
    let startAt: String
    let isUrgent: Bool
    let reason: String?
    let notes: String?
}
