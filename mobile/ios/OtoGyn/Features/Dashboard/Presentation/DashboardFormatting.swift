import Foundation

/// What the active consultation hero shows, derived only from data already in state.
struct ActiveConsultation: Equatable, Sendable {
    let appointmentId: String?
    let title: String
    let subtitle: String?
}

struct AgendaRowCorners: Equatable, Sendable {
    let top: Int
    let bottom: Int
}

enum DashboardFormatting {
    /// Rewrites every "03:00 p. m." inside a label as "15:00", which leaves more room for text.
    static func toTwentyFourHour(_ label: String) -> String {
        let pattern = #"(?i)(\d{1,2}):(\d{2})[\s\x{00A0}\x{202F}]*([ap])\.?[\s\x{00A0}\x{202F}]*m\.?"#
        guard let regex = try? NSRegularExpression(pattern: pattern) else { return label }
        var result = label
        // Replaced from the end so earlier ranges stay valid.
        for match in regex.matches(in: label, range: NSRange(label.startIndex..., in: label)).reversed() {
            guard
                let whole = Range(match.range, in: result),
                let hourRange = Range(match.range(at: 1), in: label),
                let minuteRange = Range(match.range(at: 2), in: label),
                let periodRange = Range(match.range(at: 3), in: label),
                let hour = Int(label[hourRange])
            else { continue }
            let offset = label[periodRange].lowercased() == "p" ? 12 : 0
            let time = String(format: "%02d:%@", hour % 12 + offset, String(label[minuteRange]))
            result.replaceSubrange(whole, with: time)
        }
        return result
    }

    /// The start time shown in an agenda row for a range such as "11:00 - 11:30".
    static func appointmentStartTime(_ timeLabel: String) -> String {
        let start = timeLabel
            .components(separatedBy: " - ")
            .first?
            .trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        return toTwentyFourHour(start.isEmpty ? timeLabel.trimmingCharacters(in: .whitespacesAndNewlines) : start)
    }

    /// The active consultation is the in-progress appointment of today's list. When the summary
    /// reports one but the list does not include it, its time label is kept without inventing data.
    static func activeConsultation(
        summary: DashboardSummary,
        appointments: [TodayAppointment]
    ) -> ActiveConsultation? {
        guard let label = summary.activeConsultationLabel.map(toTwentyFourHour) else { return nil }
        if let appointment = appointments.first(where: { $0.status == "in_progress" }) {
            return ActiveConsultation(
                appointmentId: appointment.id,
                title: appointment.patientName,
                subtitle: "\(appointment.serviceName) · \(label)"
            )
        }
        return ActiveConsultation(appointmentId: nil, title: label, subtitle: nil)
    }

    /// Group corners: 24 on the outer edges of the group and 6 between rows.
    static func agendaRowCorners(index: Int, count: Int) -> AgendaRowCorners {
        AgendaRowCorners(
            top: index == 0 ? 24 : 6,
            bottom: index == count - 1 ? 24 : 6
        )
    }
}
