struct AppointmentPage: Equatable, Sendable {
    let items: [Appointment]
    let total: Int
    let allTotal: Int
    let page: Int
    let totalPages: Int
}
