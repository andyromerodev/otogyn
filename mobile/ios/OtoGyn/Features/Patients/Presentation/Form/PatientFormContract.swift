import Foundation

struct PatientFormState: Equatable {
    var patientId: String? = nil
    var fullName = ""
    var phone = ""
    var email = ""
    var birthDate: BirthDate? = nil
    var documentId = ""
    var administrativeNotes = ""
    var isUrgent = false
    var isLoading = false
    var isSaving = false
    var isReady = false
    var error: String? = nil

    /// Only while an existing patient is being fetched for editing.
    var showSkeleton: Bool {
        isLoading && !isReady
    }
}

enum PatientFormIntent: Equatable {
    case load
    case fullNameChanged(String)
    case phoneChanged(String)
    case emailChanged(String)
    case birthDateChanged(BirthDate?)
    case documentIdChanged(String)
    case notesChanged(String)
    case urgentChanged(Bool)
    case save

    /// What "Aceptar" on the date picker sends: nothing when there is no date and none was chosen.
    static func accepting(_ picked: Date?, calendar: Calendar) -> PatientFormIntent? {
        picked.map { .birthDateChanged(BirthDate(date: $0, calendar: calendar)) }
    }
}

enum PatientFormEffect: Equatable {
    case saved(String)
}

/// Between a calendar day and the `Date` of the picker, both read with the same calendar and time zone.
extension BirthDate {
    static func calendar(timeZone: TimeZone) -> Calendar {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = timeZone
        return calendar
    }

    init(date: Date, calendar: Calendar) {
        let parts = calendar.dateComponents([.year, .month, .day], from: date)
        self.init(year: parts.year ?? 0, month: parts.month ?? 0, day: parts.day ?? 0)
    }

    /// At noon, so a daylight saving change never lands on another day.
    func date(in calendar: Calendar) -> Date {
        calendar.date(from: DateComponents(year: year, month: month, day: day, hour: 12)) ?? Date()
    }

    /// `dd/MM/yyyy`.
    var displayText: String {
        let dayText = day < 10 ? "0\(day)" : String(day)
        let monthText = month < 10 ? "0\(month)" : String(month)
        return "\(dayText)/\(monthText)/\(year)"
    }
}
