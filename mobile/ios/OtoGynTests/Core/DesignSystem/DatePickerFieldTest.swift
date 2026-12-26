import Foundation
import Testing

@testable import OtoGyn

struct DatePickerFieldTest {
    private var calendar: Calendar {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "Pacific/Kiritimati")!
        return calendar
    }

    @Test
    func day_goesInAndComesOutUnchanged() throws {
        let date = try #require(DatePickerField.date(from: "2026-01-05", calendar: calendar))

        #expect(DatePickerField.day(from: date, calendar: calendar) == "2026-01-05")
    }

    @Test
    func withoutAChoiceThereIsNoDay() {
        #expect(DatePickerField.day(from: nil, calendar: calendar) == nil)
        #expect(DatePickerField.date(from: "", calendar: calendar) == nil)
        #expect(DatePickerField.date(from: "2026-01", calendar: calendar) == nil)
    }
}
