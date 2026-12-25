import Foundation
import Testing

@testable import OtoGyn

struct DashboardFormattingTest {
    private func summary(activeConsultationLabel: String? = "10:30") -> DashboardSummary {
        DashboardSummary(
            totalToday: 4,
            completedToday: 1,
            pendingToday: 2,
            urgentToday: 1,
            activeConsultationLabel: activeConsultationLabel
        )
    }

    private func appointment(
        id: String = "a1",
        patientName: String = "Paciente Ficticio",
        serviceName: String = "Consulta ORL",
        timeLabel: String = "09:00 - 09:30",
        status: String = "scheduled"
    ) -> TodayAppointment {
        TodayAppointment(
            id: id,
            patientName: patientName,
            serviceName: serviceName,
            timeLabel: timeLabel,
            status: status,
            statusLabel: "Programada",
            isUrgent: false
        )
    }

    @Test
    func startTimeUsesTheBeginningOfARange() {
        #expect(DashboardFormatting.appointmentStartTime("11:00 - 11:30") == "11:00")
    }

    @Test
    func startTimeIsShownInTwentyFourHourFormat() {
        #expect(DashboardFormatting.appointmentStartTime("09:00 a.\u{00A0}m.") == "09:00")
        #expect(DashboardFormatting.appointmentStartTime("03:00 p. m. - 03:30 p. m.") == "15:00")
        #expect(DashboardFormatting.appointmentStartTime("12:00 p.\u{202F}m.") == "12:00")
        #expect(DashboardFormatting.appointmentStartTime("12:15 a. m.") == "00:15")
        #expect(DashboardFormatting.appointmentStartTime("9:05 a. m.") == "09:05")
    }

    @Test
    func timesInsideAnyLabelUseTwentyFourHourFormat() {
        #expect(DashboardFormatting.toTwentyFourHour("Desde 4:30 p. m.") == "Desde 16:30")
    }

    @Test
    func startTimeKeepsASingleTime() {
        #expect(DashboardFormatting.appointmentStartTime("10:30") == "10:30")
    }

    @Test
    func activeConsultationUsesTheInProgressAppointment() {
        let result = DashboardFormatting.activeConsultation(
            summary: summary(),
            appointments: [
                appointment(id: "a1", timeLabel: "09:00 - 09:30"),
                appointment(
                    id: "a2",
                    patientName: "Paciente en consulta",
                    serviceName: "Control de audición",
                    timeLabel: "10:30 - 11:00",
                    status: "in_progress"
                ),
            ]
        )

        #expect(
            result == ActiveConsultation(
                appointmentId: "a2",
                title: "Paciente en consulta",
                subtitle: "Control de audición · 10:30"
            )
        )
    }

    @Test
    func activeConsultationIsNilWithoutSummaryLabel() {
        let result = DashboardFormatting.activeConsultation(
            summary: summary(activeConsultationLabel: nil),
            appointments: [appointment(status: "in_progress")]
        )

        #expect(result == nil)
    }

    @Test
    func activeConsultationKeepsTheLabelWhenTheAppointmentIsMissing() {
        let result = DashboardFormatting.activeConsultation(
            summary: summary(),
            appointments: [appointment(status: "scheduled")]
        )

        #expect(
            result == ActiveConsultation(
                appointmentId: nil,
                title: "10:30",
                subtitle: nil
            )
        )
    }

    @Test
    func agendaCornersRoundTheOuterEdgesOfTheGroup() {
        #expect(DashboardFormatting.agendaRowCorners(index: 0, count: 1) == AgendaRowCorners(top: 24, bottom: 24))
        #expect(DashboardFormatting.agendaRowCorners(index: 0, count: 3) == AgendaRowCorners(top: 24, bottom: 6))
        #expect(DashboardFormatting.agendaRowCorners(index: 1, count: 3) == AgendaRowCorners(top: 6, bottom: 6))
        #expect(DashboardFormatting.agendaRowCorners(index: 2, count: 3) == AgendaRowCorners(top: 6, bottom: 24))
    }
}
