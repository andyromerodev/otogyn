import Foundation
import Testing

@testable import OtoGyn

struct TimeFormattingTest {
    @Test
    func timesInsideAnyLabelUseTwentyFourHourFormat() {
        #expect(TimeFormatting.toTwentyFourHour("Desde 4:30 p. m.") == "Desde 16:30")
    }

    @Test
    func convertsTwelveHourTimesWithPeriodsAndSpaces() {
        #expect(TimeFormatting.toTwentyFourHour("03:00 p. m.") == "15:00")
        #expect(TimeFormatting.toTwentyFourHour("09:00 a.\u{00A0}m.") == "09:00")
        #expect(TimeFormatting.toTwentyFourHour("12:00 p.\u{202F}m.") == "12:00")
        #expect(TimeFormatting.toTwentyFourHour("12:15 a. m.") == "00:15")
        #expect(TimeFormatting.toTwentyFourHour("9:05 a. m.") == "09:05")
    }

    @Test
    func leavesTwentyFourHourTimesUnchanged() {
        #expect(TimeFormatting.toTwentyFourHour("10:30 - 11:00") == "10:30 - 11:00")
    }
}
