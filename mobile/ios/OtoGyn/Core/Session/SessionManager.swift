/// Carries "the session expired" from the network layer, on any thread, to the app root.
final class SessionManager: Sendable {
    /// Single consumer. The last event is kept until it is read.
    let expired: AsyncStream<Void>
    private let continuation: AsyncStream<Void>.Continuation

    init() {
        (expired, continuation) = AsyncStream.makeStream(of: Void.self, bufferingPolicy: .bufferingNewest(1))
    }

    func notifyExpired() {
        continuation.yield()
    }
}
