import SwiftUI

struct UrgentBadge: View {
    var fillsWidth = false

    var body: some View {
        Text("Urgente")
            .font(OtoGynTypography.badge)
            .foregroundStyle(.white)
            .padding(.horizontal, 10)
            .padding(.vertical, 4)
            .frame(maxWidth: fillsWidth ? .infinity : nil)
            .background(OtoGynTheme.urgentBadge)
            .clipShape(Capsule())
    }
}
