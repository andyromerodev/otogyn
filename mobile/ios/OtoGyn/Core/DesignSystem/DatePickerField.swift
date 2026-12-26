import SwiftUI

/// A form field that picks a `yyyy-MM-dd` day; `value` is the text shown for `date`.
struct DatePickerField: View {
    let label: String
    let date: String
    let value: String
    let onSelect: (String) -> Void

    @State private var isPicking = false
    @State private var pickedDate: Date?

    var body: some View {
        FormPickerField(
            label: label,
            value: value,
            isPlaceholder: date.isEmpty,
            systemImage: "calendar"
        ) {
            pickedDate = Self.date(from: date, calendar: localCalendar)
            isPicking = true
        }
        .sheet(isPresented: $isPicking) {
            sheet
        }
    }

    /// Noon of that local day, so the zone cannot move it.
    static func date(from day: String, calendar: Calendar) -> Date? {
        let parts = day.split(separator: "-", omittingEmptySubsequences: false)
        guard parts.count == 3,
              let year = Int(parts[0]), let month = Int(parts[1]), let day = Int(parts[2])
        else { return nil }
        return calendar.date(from: DateComponents(year: year, month: month, day: day, hour: 12))
    }

    /// The chosen local day as `yyyy-MM-dd`, or nil without a choice.
    static func day(from picked: Date?, calendar: Calendar) -> String? {
        guard let picked else { return nil }
        let parts = calendar.dateComponents([.year, .month, .day], from: picked)
        guard let year = parts.year, let month = parts.month, let day = parts.day else { return nil }
        return String(
            format: "%04d-%02d-%02d",
            locale: Locale(identifier: "en_US_POSIX"),
            year, month, day
        )
    }

    private var localCalendar: Calendar {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = .current
        return calendar
    }

    /// The date changes only with "Aceptar".
    private var sheet: some View {
        NavigationStack {
            DatePicker(label, selection: selection, displayedComponents: .date)
                .datePickerStyle(.wheel)
                .labelsHidden()
                .environment(\.calendar, localCalendar)
                .environment(\.timeZone, localCalendar.timeZone)
                .environment(\.locale, Locale(identifier: "es_PE"))
                .navigationTitle(label)
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button("Cancelar") { isPicking = false }
                    }
                    ToolbarItem(placement: .confirmationAction) {
                        Button("Aceptar") {
                            if let day = Self.day(from: pickedDate, calendar: localCalendar) {
                                onSelect(day)
                            }
                            isPicking = false
                        }
                    }
                }
        }
        .presentationDetents([.medium])
    }

    /// The wheel shows today without a date, but only a choice counts.
    private var selection: Binding<Date> {
        Binding(get: { pickedDate ?? Date() }, set: { pickedDate = $0 })
    }
}
