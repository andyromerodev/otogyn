protocol TokenStorage: Sendable {
    func read() -> String?
    func save(_ token: String) throws
    func clear()
    /// Deletes the token only if it is still `token`, atomically against `save`.
    /// Returns whether it was deleted.
    func clear(ifEquals token: String) -> Bool
}

enum TokenStorageError: Error, Equatable {
    case saveFailed(Int32)
}
