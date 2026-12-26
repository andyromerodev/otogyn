import Foundation

struct AppointmentDateBox: Equatable, Sendable {
    let day: String
    let month: String
}

enum AppointmentFormatting {
    private static let limaTimeZone = TimeZone(identifier: "America/Lima")!
    private static let shortMonthNames = [
        "ene", "feb", "mar", "abr", "may", "jun",
        "jul", "ago", "sep", "oct", "nov", "dic",
    ]

    /// The date of an ISO instant in Lima time, the only zone the practice uses.
    static func dateLabel(_ startAt: String) -> String {
        guard let date = parseInstant(startAt) else { return startAt }
        return limaFormatter("dd/MM/yyyy").string(from: date)
    }

    /// The day and short month shown in a list row's date box, in Lima time.
    static func dateBox(_ startAt: String) -> AppointmentDateBox {
        guard let date = parseInstant(startAt) else {
            return AppointmentDateBox(day: startAt, month: "")
        }
        let parts = limaComponents(date)
        return AppointmentDateBox(
            day: String(parts.day),
            month: shortMonthNames[parts.month - 1]
        )
    }

    /// The second line of a list row: service and start time in 24h format.
    static func listSubtitle(serviceName: String, timeLabel: String) -> String {
        "\(serviceName) · \(rowTime(timeLabel))"
    }

    /// The start time shown on a list card; a cancelled appointment shows none.
    static func listTime(status: AppointmentStatus, timeLabel: String) -> String? {
        status == .cancelled ? nil : rowTime(timeLabel)
    }

    /// The appointment time range in 24h format.
    static func timeRangeLabel(_ timeLabel: String) -> String {
        TimeFormatting.toTwentyFourHour(timeLabel)
    }

    /// The start time of a range such as "11:00 - 11:30" or "03:00 p. m.", in 24h format.
    static func rowTime(_ timeLabel: String) -> String {
        let start = timeLabel
            .components(separatedBy: " - ")
            .first?
            .trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        return TimeFormatting.toTwentyFourHour(
            start.isEmpty ? timeLabel.trimmingCharacters(in: .whitespacesAndNewlines) : start
        )
    }

    static func priceLabel(_ agreedPrice: Double?) -> String {
        guard let agreedPrice else { return "No registrado" }
        return String(format: "S/ %.2f", locale: Locale(identifier: "en_US_POSIX"), agreedPrice)
    }

    static func priceInput(_ agreedPrice: Double?) -> String {
        guard let agreedPrice else { return "" }
        let text = String(format: "%.2f", locale: Locale(identifier: "en_US_POSIX"), agreedPrice)
        return String(text.reversed().drop { $0 == "0" }.drop { $0 == "." }.reversed())
    }

    /// The `yyyy-MM-dd'T'HH:mm` Lima local value sent as `startAt`.
    static func limaDateTime(_ isoInstant: String) -> String? {
        guard let date = parseInstant(isoInstant) else { return nil }
        return limaFormatter("yyyy-MM-dd'T'HH:mm").string(from: date)
    }

    /// The `HH:mm` of an ISO instant in Lima time.
    static func slotTimeLabel(_ isoInstant: String) -> String {
        guard let date = parseInstant(isoInstant) else { return isoInstant }
        return limaFormatter("HH:mm").string(from: date)
    }

    static func todayInLima() -> String {
        limaFormatter("yyyy-MM-dd").string(from: Date())
    }

    /// A `yyyy-MM-dd` day shown as `dd/MM/yyyy`, without converting it to another zone.
    static func dateDisplay(_ date: String) -> String {
        let parts = date.split(separator: "-", omittingEmptySubsequences: false)
        guard parts.count == 3, parts.map(\.count) == [4, 2, 2] else { return date }
        return "\(parts[2])/\(parts[1])/\(parts[0])"
    }

    /// The appointment time currently saved while editing, in Lima time. The date is
    /// included when it differs from the selected date.
    static func currentTimeLabel(_ isoStartAt: String, selectedDate: String) -> String? {
        guard let local = limaDateTime(isoStartAt) else { return nil }
        let localDate = String(local.prefix(10))
        let time = String(local.dropFirst(11))
        if localDate == selectedDate {
            return "Horario actual: \(time)"
        }
        return "Horario actual: \(dateDisplay(localDate)) \(time)"
    }

    /// The app's label for a known status, also used when a change succeeded but its reload failed.
    static func statusLabel(_ status: AppointmentStatus) -> String {
        guard let wire = status.wire, let label = AppointmentStatusFormatting.label(for: wire) else {
            return "Desconocido"
        }
        return label
    }

    /// The app's label for the status code; server text is kept only for unknown statuses.
    static func statusText(_ status: AppointmentStatus, apiStatusLabel: String) -> String {
        guard let wire = status.wire, let label = AppointmentStatusFormatting.label(for: wire) else {
            return apiStatusLabel
        }
        return label
    }

    private static func limaComponents(_ date: Date) -> (day: Int, month: Int) {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = limaTimeZone
        let components = calendar.dateComponents([.day, .month], from: date)
        return (components.day ?? 1, components.month ?? 1)
    }

    private static func limaFormatter(_ format: String) -> DateFormatter {
        let formatter = DateFormatter()
        formatter.calendar = Calendar(identifier: .gregorian)
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.timeZone = limaTimeZone
        formatter.dateFormat = format
        return formatter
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
