import Foundation

enum AppointmentFormatting {
    private static let limaTimeZone = TimeZone(identifier: "America/Lima")!

    /// The date of an ISO instant in Lima time, the only zone the practice uses.
    static func dateLabel(_ startAt: String) -> String {
        guard let date = parseInstant(startAt) else { return startAt }
        let formatter = DateFormatter()
        formatter.calendar = Calendar(identifier: .gregorian)
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.timeZone = limaTimeZone
        formatter.dateFormat = "dd/MM/yyyy"
        return formatter.string(from: date)
    }

    static func priceLabel(_ agreedPrice: Double?) -> String {
        guard let agreedPrice else { return "No registrado" }
        return String(format: "$%.2f", locale: Locale(identifier: "en_US_POSIX"), agreedPrice)
    }

    /// The API's Spanish labels, also used when a change succeeded but its reload failed.
    static func statusLabel(_ status: AppointmentStatus) -> String {
        switch status {
        case .scheduled: "Programada"
        case .confirmed: "Confirmada"
        case .checkedIn: "En sala"
        case .inProgress: "En consulta"
        case .completed: "Completada"
        case .cancelled: "Cancelada"
        case .noShow: "No asistio"
        case .unknown: "Desconocido"
        }
    }

    private static func parseInstant(_ value: String) -> Date? {
        let formatter = ISO8601DateFormatter()
        formatter.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        if let date = formatter.date(from: value) {
            return date
        }
        formatter.formatOptions = [.withInternetDateTime]
        return formatter.date(from: value)
    }
}
