enum AppointmentStatusFormatting {
    /// Spanish label for a known appointment status wire code, or nil for one this version does not know.
    static func label(for status: String) -> String? {
        switch status {
        case "scheduled": "Programada"
        case "confirmed": "Confirmada"
        case "checked_in": "En sala"
        case "in_progress": "En consulta"
        case "completed": "Completada"
        case "cancelled": "Cancelada"
        case "no_show": "No asistió"
        default: nil
        }
    }

    /// The app's label for the status code; server text is kept only for unknown statuses.
    static func text(for status: String, apiStatusLabel: String) -> String {
        label(for: status) ?? apiStatusLabel
    }
}
