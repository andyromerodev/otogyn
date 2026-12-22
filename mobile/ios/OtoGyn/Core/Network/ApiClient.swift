import Foundation

enum HttpMethod: String, Sendable {
    case get = "GET"
    case post = "POST"
    case put = "PUT"
    case patch = "PATCH"
    case delete = "DELETE"
}

struct ApiRequest: Sendable {
    var method: HttpMethod
    var path: String
    var query: [String: String] = [:]
    var body: Data? = nil
    var requiresAuth: Bool = true
}

struct ApiResponse: Sendable {
    let body: Data
    /// Keys are lowercased.
    let headers: [String: String]
}

/// Throws `AppError`, or `CancellationError` when the calling task is cancelled.
final class ApiClient: Sendable {
    private let baseUrl: String
    private let tokenStorage: TokenStorage
    private let onSessionExpired: @Sendable () -> Void
    private let session: URLSession
    private let expirationLock = NSLock()

    init(
        baseUrl: String,
        tokenStorage: TokenStorage,
        onSessionExpired: @escaping @Sendable () -> Void,
        configuration: URLSessionConfiguration = ApiClient.defaultConfiguration()
    ) {
        self.baseUrl = baseUrl
        self.tokenStorage = tokenStorage
        self.onSessionExpired = onSessionExpired
        session = URLSession(configuration: configuration)
    }

    /// No cookies and no cache: the server rejects cookies without Origin, and no patient data goes to disk.
    static func defaultConfiguration() -> URLSessionConfiguration {
        let configuration = URLSessionConfiguration.ephemeral
        configuration.httpShouldSetCookies = false
        configuration.httpCookieAcceptPolicy = .never
        configuration.httpCookieStorage = nil
        configuration.urlCache = nil
        configuration.timeoutIntervalForRequest = 20
        return configuration
    }

    func send(_ request: ApiRequest) async throws -> ApiResponse {
        let token = request.requiresAuth ? tokenStorage.read() : nil
        let urlRequest = try makeURLRequest(request, token: token)

        let data: Data
        let response: URLResponse
        do {
            (data, response) = try await session.data(for: urlRequest)
        } catch {
            try Task.checkCancellation()
            throw AppError.network
        }

        guard let http = response as? HTTPURLResponse else { throw AppError.server }

        switch http.statusCode {
        case 200..<300:
            return ApiResponse(body: data, headers: lowercasedHeaders(of: http))
        case 401:
            // `token` is nil when the request needs no auth or none was stored.
            if let token {
                expireSession(sentToken: token)
            }
            throw AppError.unauthorized
        case 403:
            throw AppError.forbidden
        case 404:
            throw AppError.notFound
        case 400..<500:
            throw validationError(from: data)
        default:
            throw AppError.server
        }
    }

    private func makeURLRequest(_ request: ApiRequest, token: String?) throws -> URLRequest {
        guard var components = URLComponents(string: baseUrl + request.path) else { throw AppError.server }
        if !request.query.isEmpty {
            components.queryItems = request.query.sorted { $0.key < $1.key }
                .map { URLQueryItem(name: $0.key, value: $0.value) }
            // URLComponents leaves "+" as is and the server reads it as a space.
            components.percentEncodedQuery = components.percentEncodedQuery?
                .replacingOccurrences(of: "+", with: "%2B")
        }
        guard let url = components.url else { throw AppError.server }

        var urlRequest = URLRequest(url: url)
        urlRequest.httpMethod = request.method.rawValue
        urlRequest.httpShouldHandleCookies = false
        if let body = request.body {
            urlRequest.httpBody = body
            urlRequest.setValue("application/json", forHTTPHeaderField: "Content-Type")
        }
        if let token {
            urlRequest.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        }
        return urlRequest
    }

    /// A late 401 from a previous token must not close a newer session.
    private func expireSession(sentToken: String) {
        let expired = expirationLock.withLock {
            guard tokenStorage.read() == sentToken else { return false }
            tokenStorage.clear()
            return true
        }
        if expired {
            onSessionExpired()
        }
    }

    private func lowercasedHeaders(of response: HTTPURLResponse) -> [String: String] {
        var headers: [String: String] = [:]
        for (key, value) in response.allHeaderFields {
            headers["\(key)".lowercased()] = "\(value)"
        }
        return headers
    }

    /// `statusMessage`, then `message`. Without a readable one it is a server failure.
    private func validationError(from data: Data) -> AppError {
        let body = try? JSONSerialization.jsonObject(with: data) as? [String: Any]
        let message = [body?["statusMessage"], body?["message"]]
            .compactMap { $0 as? String }
            .first { !$0.isEmpty }
        return message.map(AppError.validation) ?? .server
    }
}
