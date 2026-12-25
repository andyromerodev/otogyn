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
    /// The start time shown in an agenda row for a range such as "11:00 - 11:30".
    static func appointmentStartTime(_ timeLabel: String) -> String {
        let start = timeLabel
            .components(separatedBy: " - ")
            .first?
            .trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        return start.isEmpty ? timeLabel.trimmingCharacters(in: .whitespacesAndNewlines) : start
    }

    /// The active consultation is the in-progress appointment of today's list. When the summary
    /// reports one but the list does not include it, its time label is kept without inventing data.
    static func activeConsultation(
        summary: DashboardSummary,
        appointments: [TodayAppointment]
    ) -> ActiveConsultation? {
        guard let label = summary.activeConsultationLabel else { return nil }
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
