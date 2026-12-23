struct AppointmentQuery: Equatable, Sendable {
    let search: String
    let filter: AppointmentFilter
    let page: Int

    init(search: String = "", filter: AppointmentFilter = .all, page: Int = 1) {
        self.search = search
        self.filter = filter
        self.page = page
    }
}
