struct PaymentDraft: Equatable, Sendable {
    let concept: String
    let amount: Double
    let method: PaymentMethod
    /// Lima local day, `yyyy-MM-dd`.
    let paidOn: String
    let patientId: String?
    let notes: String?
}
