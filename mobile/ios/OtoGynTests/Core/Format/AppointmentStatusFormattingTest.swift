import Testing

@testable import OtoGyn

struct AppointmentStatusFormattingTest {
    @Test
    func knownStatusesUseTheAppLabels() {
        let labels: [(String, String)] = [
            ("scheduled", "Programada"),
            ("confirmed", "Confirmada"),
            ("checked_in", "En sala"),
            ("in_progress", "En consulta"),
            ("completed", "Completada"),
            ("cancelled", "Cancelada"),
            ("no_show", "No asistió"),
        ]

        for (status, expected) in labels {
            #expect(
                AppointmentStatusFormatting.text(for: status, apiStatusLabel: "Texto del servidor") == expected,
                "\(status)"
            )
        }
    }

    @Test
    func unknownStatusKeepsTheServerLabel() {
        #expect(
            AppointmentStatusFormatting.text(for: "teleported", apiStatusLabel: "Estado raro") == "Estado raro"
        )
    }
}
