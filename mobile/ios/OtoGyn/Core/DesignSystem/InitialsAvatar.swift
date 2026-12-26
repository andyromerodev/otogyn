import SwiftUI

enum InitialsAvatarTone: Equatable, Sendable {
    case peach
    case teal
}

/// First letter of the first and last word, uppercased; one word uses its first letter.
func initialsOf(_ name: String) -> String {
    let words = name.split(whereSeparator: { $0.isWhitespace })
    guard let first = words.first else { return "" }
    let firstInitial = String(first.prefix(1)).uppercased()
    guard words.count > 1, let last = words.last else { return firstInitial }
    return firstInitial + String(last.prefix(1)).uppercased()
}

/// Stable decorative tone for the same name.
func initialsToneFor(_ name: String) -> InitialsAvatarTone {
    let total = name.unicodeScalars.reduce(0) { $0 + Int($1.value) }
    return total % 2 == 0 ? .peach : .teal
}

struct InitialsAvatar: View {
    let name: String
    var size: CGFloat = 52
    var cornerRadius: CGFloat = 16
    var tone: InitialsAvatarTone? = nil
    var font: Font = OtoGynTypography.avatarInitials

    private var resolvedTone: InitialsAvatarTone {
        tone ?? initialsToneFor(name)
    }

    private var background: Color {
        resolvedTone == .peach ? OtoGynTheme.pendingTile : OtoGynTheme.primarySoft
    }

    private var foreground: Color {
        resolvedTone == .peach ? OtoGynTheme.onPendingTile : OtoGynTheme.onPrimaryContainer
    }

    var body: some View {
        Text(initialsOf(name))
            .font(font)
            .foregroundStyle(foreground)
            .lineLimit(1)
            .frame(width: size, height: size)
            .background(background)
            .clipShape(RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
            .accessibilityHidden(true)
    }
}
