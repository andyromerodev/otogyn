import Foundation

enum CalendarFormatting {
    private static let limaTimeZone = TimeZone(identifier: "America/Lima")!
    private static let monthNames = [
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre",
    ]
    private static let monthNamesLower = [
        "enero", "febrero", "marzo", "abril", "mayo", "junio",
        "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre",
    ]

    private struct DateParts {
        let year: Int
        let month: Int
        let day: Int
    }

    static func todayInLima() -> String {
        limaFormatter("yyyy-MM-dd").string(from: Date())
    }

    /// The `HH:mm` of an ISO instant in Lima time.
    static func timeLabel(_ isoInstant: String) -> String {
        guard let date = parseInstant(isoInstant) else { return isoInstant }
        return limaFormatter("HH:mm").string(from: date)
    }

    static func timeRangeLabel(_ startAt: String, _ endAt: String) -> String {
        "\(timeLabel(startAt)) - \(timeLabel(endAt))"
    }

    /// A `yyyy-MM-dd` day shown as `dd/MM/yyyy`, without converting it to another zone.
    static func dateDisplay(_ date: String) -> String {
        guard let parts = dateParts(date) else { return date }
        return String(
            format: "%02d/%02d/%04d",
            locale: Locale(identifier: "en_US_POSIX"),
            parts.day, parts.month, parts.year
        )
    }

    static func monthTitle(_ date: String) -> String {
        guard let parts = dateParts(date) else { return date }
        return "\(monthNames[parts.month - 1]) \(parts.year)"
    }

    /// Moves to another month keeping the day number, clamped to the target month length.
    static func shiftMonth(_ date: String, by months: Int) -> String? {
        guard let parts = dateParts(date) else { return nil }
        let total = parts.year * 12 + (parts.month - 1) + months
        let newYear = total / 12
        let newMonth = total % 12 + 1
        let day = min(parts.day, daysInMonth(year: newYear, month: newMonth))
        return String(
            format: "%04d-%02d-%02d",
            locale: Locale(identifier: "en_US_POSIX"),
            newYear, newMonth, day
        )
    }

    /// What VoiceOver announces for a calendar day cell: date and appointment count.
    static func dayAccessibilityLabel(_ day: CalendarMonthDay) -> String {
        let datePart: String
        if let parts = dateParts(day.date) {
            datePart = "\(parts.day) de \(monthNamesLower[parts.month - 1]) de \(parts.year)"
        } else {
            datePart = day.date
        }
        let countPart: String
        switch day.appointmentsCount {
        case 0: countPart = "sin citas"
        case 1: countPart = "1 cita"
        default: countPart = "\(day.appointmentsCount) citas"
        }
        let todayPart = day.isToday ? "Hoy, " : ""
        return "\(todayPart)\(datePart), \(countPart)"
    }

    private static func dateParts(_ date: String) -> DateParts? {
        let parts = date.split(separator: "-", omittingEmptySubsequences: false)
        guard parts.count == 3, parts.map(\.count) == [4, 2, 2],
              let year = Int(parts[0]), let month = Int(parts[1]), let day = Int(parts[2]),
              (1...12).contains(month), (1...31).contains(day)
        else { return nil }
        return DateParts(year: year, month: month, day: day)
    }

    private static func daysInMonth(year: Int, month: Int) -> Int {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "UTC")!
        guard let first = calendar.date(from: DateComponents(year: year, month: month, day: 1)),
              let range = calendar.range(of: .day, in: .month, for: first)
        else { return 31 }
        return range.count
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
