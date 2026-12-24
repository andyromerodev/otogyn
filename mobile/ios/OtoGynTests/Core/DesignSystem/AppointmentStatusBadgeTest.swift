import Testing

@testable import OtoGyn

struct AppointmentStatusBadgeTest {
    @Test
    func cancelledCodeUsesErrorTone() {
        #expect(AppointmentStatusBadge.tone(for: "cancelled") == .error)
    }

    @Test
    func otherKnownCodesUseNeutralTone() {
        let statuses = [
            "scheduled",
            "confirmed",
            "checked_in",
            "in_progress",
            "completed",
            "no_show",
        ]

        for status in statuses {
            #expect(AppointmentStatusBadge.tone(for: status) == .neutral, "\(status)")
        }
    }

    @Test
    func unknownNilAndLabelStringsUseNeutralTone() {
        let values: [String?] = [
            nil,
            "",
            "teleported",
            "Cancelada",
            "CANCELLED",
            "cancelled ",
        ]

        for value in values {
            #expect(AppointmentStatusBadge.tone(for: value) == .neutral, "\(String(describing: value))")
        }
    }
}
