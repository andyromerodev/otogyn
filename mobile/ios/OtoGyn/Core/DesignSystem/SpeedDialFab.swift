import SwiftUI

struct SpeedDialAction: Identifiable {
    let title: String
    let action: () -> Void

    var id: String { title }
}

/// One "add" button that unfolds its actions above it. It fills the screen it is placed on,
/// so a tap outside closes it.
struct SpeedDialFab: View {
    let actions: [SpeedDialAction]
    let openLabel: String

    @State private var isExpanded = false

    var body: some View {
        ZStack(alignment: .bottomTrailing) {
            if isExpanded {
                OtoGynTheme.textPrimary.opacity(0.32)
                    .contentShape(Rectangle())
                    .onTapGesture { isExpanded = false }
                    // VoiceOver closes it with the button or the escape gesture.
                    .accessibilityHidden(true)
            }
            VStack(alignment: .trailing, spacing: 12) {
                if isExpanded {
                    ForEach(actions) { item in
                        actionButton(item)
                    }
                }
                toggleButton
            }
            .padding(16)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomTrailing)
        .accessibilityAction(.escape) { isExpanded = false }
    }

    private var toggleButton: some View {
        Button {
            isExpanded.toggle()
        } label: {
            Image(systemName: isExpanded ? "xmark" : "plus")
                .font(.system(size: 22, weight: .semibold))
                .foregroundStyle(.white)
                .frame(width: 56, height: 56)
                .background(OtoGynTheme.primary)
                .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
                .shadow(color: Color.black.opacity(0.18), radius: 10, x: 0, y: 4)
        }
        .buttonStyle(.plain)
        .accessibilityLabel(isExpanded ? "Cerrar" : openLabel)
    }

    private func actionButton(_ item: SpeedDialAction) -> some View {
        Button {
            isExpanded = false
            item.action()
        } label: {
            HStack(spacing: 10) {
                Image(systemName: "plus")
                    .font(.system(size: 20, weight: .semibold))
                    .accessibilityHidden(true)
                Text(item.title)
                    .font(OtoGynTypography.fabLabel)
            }
            .foregroundStyle(OtoGynTheme.onPrimaryContainer)
            .padding(.horizontal, 22)
            .padding(.vertical, 16)
            .frame(minHeight: 56)
            .background(OtoGynTheme.primarySoft)
            .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
            .shadow(color: Color.black.opacity(0.18), radius: 10, x: 0, y: 4)
        }
        .buttonStyle(.plain)
    }
}
