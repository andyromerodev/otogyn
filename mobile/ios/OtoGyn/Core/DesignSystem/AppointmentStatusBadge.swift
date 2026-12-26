import SwiftUI

enum AppointmentStatusBadgeTone: Equatable, Sendable {
    case neutral
    case error
}

struct AppointmentStatusBadge: View {
    let label: String
    let status: String?
    var fillsWidth = false

    /// Selects the badge tone from the wire status code, never from the display label.
    static func tone(for status: String?) -> AppointmentStatusBadgeTone {
        status == "cancelled" ? .error : .neutral
    }

    private var tone: AppointmentStatusBadgeTone {
        Self.tone(for: status)
    }

    private var foregroundColor: Color {
        switch tone {
        case .error: OtoGynTheme.onUrgentTile
        case .neutral: OtoGynTheme.onPrimaryContainer
        }
    }

    private var backgroundColor: Color {
        switch tone {
        case .error: OtoGynTheme.errorSoft
        case .neutral: OtoGynTheme.primarySoft
        }
    }

    var body: some View {
        Text(label)
            .font(OtoGynTypography.badge)
            .lineLimit(1)
            .minimumScaleFactor(0.7)
            .padding(.horizontal, 10)
            .padding(.vertical, 4)
            .frame(maxWidth: fillsWidth ? .infinity : nil)
            .foregroundStyle(foregroundColor)
            .background(backgroundColor)
            .clipShape(Capsule())
    }
}
