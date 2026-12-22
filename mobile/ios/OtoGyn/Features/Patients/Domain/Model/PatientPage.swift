struct PatientPage: Equatable, Sendable {
    let items: [Patient]
    let total: Int
    let allTotal: Int
    let page: Int
    let totalPages: Int
}
