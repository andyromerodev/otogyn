/// Values the server sends. Anything else maps to `.unknown` so it never crashes the app.
enum AppointmentStatus: Equatable, Hashable, Sendable {
    case scheduled
    case confirmed
    case checkedIn
    case inProgress
    case completed
    case cancelled
    case noShow
    case unknown

    /// The wire code the server sends. `.unknown` has none.
    var wire: String? {
        switch self {
        case .scheduled: "scheduled"
        case .confirmed: "confirmed"
        case .checkedIn: "checked_in"
        case .inProgress: "in_progress"
        case .completed: "completed"
        case .cancelled: "cancelled"
        case .noShow: "no_show"
        case .unknown: nil
        }
    }

    init(wire: String) {
        switch wire {
        case "scheduled": self = .scheduled
        case "confirmed": self = .confirmed
        case "checked_in": self = .checkedIn
        case "in_progress": self = .inProgress
        case "completed": self = .completed
        case "cancelled": self = .cancelled
        case "no_show": self = .noShow
        default: self = .unknown
        }
    }
}
