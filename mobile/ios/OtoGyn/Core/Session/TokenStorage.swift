protocol TokenStorage: Sendable {
    func read() -> String?
    func save(_ token: String)
    func clear()
}
