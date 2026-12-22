enum AppError: Error, Equatable {
    case unauthorized
    case forbidden
    case notFound
    case validation(String)
    case server
    case network
}
