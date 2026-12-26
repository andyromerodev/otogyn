import Foundation

/// What the active consultation hero shows, derived only from data already in state.
struct ActiveConsultation: Equatable, Sendable {
    let appointmentId: String?
    let title: String
    let subtitle: String?
}

enum DashboardFormatting {
    /// The start time shown in an agenda row for a range such as "11:00 - 11:30".
    static func appointmentStartTime(_ timeLabel: String) -> String {
        let start = timeLabel
            .components(separatedBy: " - ")
            .first?
            .trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        return TimeFormatting.toTwentyFourHour(
            start.isEmpty ? timeLabel.trimmingCharacters(in: .whitespacesAndNewlines) : start
        )
    }

    /// The active consultation is the in-progress appointment of today's list. When the summary
    /// reports one but the list does not include it, its time label is kept without inventing data.
    static func activeConsultation(
        summary: DashboardSummary,
        appointments: [TodayAppointment]
    ) -> ActiveConsultation? {
        guard let label = summary.activeConsultationLabel.map(TimeFormatting.toTwentyFourHour) else {
            return nil
        }
        if let appointment = appointments.first(where: { $0.status == "in_progress" }) {
            return ActiveConsultation(
                appointmentId: appointment.id,
                title: appointment.patientName,
                subtitle: "\(appointment.serviceName) · \(label)"
            )
        }
        return ActiveConsultation(appointmentId: nil, title: label, subtitle: nil)
    }
}
