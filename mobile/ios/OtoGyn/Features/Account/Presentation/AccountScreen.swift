import SwiftUI

struct AccountScreen: View {
    @State private var viewModel: AccountViewModel
    private let onOpenFinances: () -> Void
    private let onOpenForms: () -> Void
    private let onSignedOut: () -> Void

    @ScaledMetric(relativeTo: .largeTitle) private var nameSize: CGFloat = 30
    @ScaledMetric(relativeTo: .largeTitle) private var initialsSize: CGFloat = 32

    init(
        viewModel: AccountViewModel,
        onOpenFinances: @escaping () -> Void,
        onOpenForms: @escaping () -> Void,
        onSignedOut: @escaping () -> Void
    ) {
        _viewModel = State(initialValue: viewModel)
        self.onOpenFinances = onOpenFinances
        self.onOpenForms = onOpenForms
        self.onSignedOut = onSignedOut
    }

    /// App navigation owns the stack, so account never imports the screens it opens.
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                hero
                if viewModel.state.showsFinances {
                    financesButton
                }
                if viewModel.state.showsForms {
                    formsButton
                }
                signOutButton
            }
            .padding(.horizontal, 16)
            .padding(.top, 8)
            .padding(.bottom, 24)
        }
        .background(OtoGynTheme.background)
        .navigationTitle("Cuenta")
        .hidesTabRootTitle()
        .onChange(of: viewModel.pendingEffects.count, initial: true) {
            for effect in viewModel.consumeEffects() {
                switch effect {
                case .openFinances:
                    onOpenFinances()
                case .openForms:
                    onOpenForms()
                case .signedOut:
                    onSignedOut()
                }
            }
        }
    }

    private var financesButton: some View {
        tonalButton("Finanzas", systemImage: "banknote") {
            viewModel.onIntent(.openFinances)
        }
    }

    private var formsButton: some View {
        tonalButton("Formularios", systemImage: "doc.text") {
            viewModel.onIntent(.openForms)
        }
    }

    /// Same shape as "Cerrar sesión", in the tonal color.
    private func tonalButton(_ title: String, systemImage: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 8) {
                Image(systemName: systemImage)
                    .font(.system(size: 18, weight: .semibold))
                    .accessibilityHidden(true)
                Text(title)
                    .font(OtoGynTypography.buttonLabel)
            }
            .foregroundStyle(OtoGynTheme.primary)
            .frame(maxWidth: .infinity, minHeight: 60)
            .background(OtoGynTheme.tonalSurface)
            .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
            .contentShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
        }
        .buttonStyle(.plain)
    }

    private var hero: some View {
        ZStack(alignment: .topTrailing) {
            OtoGynTheme.primary
            SoftStarShape()
                .fill(Color.white.opacity(0.12))
                .frame(width: 170, height: 170)
                .offset(x: 24, y: -28)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 14) {
                InitialsAvatar(
                    name: viewModel.state.session.name,
                    size: 96,
                    cornerRadius: 28,
                    tone: .teal,
                    font: .system(size: initialsSize, weight: .bold)
                )
                VStack(alignment: .leading, spacing: 2) {
                    Text(viewModel.state.session.name)
                        .font(.system(size: nameSize, weight: .bold))
                        .foregroundStyle(.white)
                        .fixedSize(horizontal: false, vertical: true)
                    Text(viewModel.state.session.email)
                        .font(OtoGynTypography.heroEmail)
                        .foregroundStyle(OtoGynTheme.primarySoft)
                        .fixedSize(horizontal: false, vertical: true)
                }
                Text(viewModel.state.roleName)
                    .font(OtoGynTypography.chip.weight(.bold))
                    .foregroundStyle(OtoGynTheme.onPrimaryContainer)
                    .padding(.horizontal, 12)
                    .padding(.vertical, 6)
                    .background(OtoGynTheme.primarySoft)
                    .clipShape(Capsule())
            }
            .padding(.vertical, 32)
            .padding(.horizontal, 24)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .clipShape(
            UnevenRoundedRectangle(
                topLeadingRadius: 44,
                bottomLeadingRadius: 12,
                bottomTrailingRadius: 44,
                topTrailingRadius: 44,
                style: .continuous
            )
        )
    }

    private var signOutButton: some View {
        Button(role: .destructive) {
            viewModel.onIntent(.signOut)
        } label: {
            HStack(spacing: 8) {
                Image(systemName: "rectangle.portrait.and.arrow.right")
                    .font(.system(size: 18, weight: .semibold))
                    .accessibilityHidden(true)
                Text("Cerrar sesión")
                    .font(OtoGynTypography.buttonLabel)
            }
            .foregroundStyle(OtoGynTheme.error)
            .frame(maxWidth: .infinity, minHeight: 60)
            .background(OtoGynTheme.errorSoft)
            .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
            .contentShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
            .opacity(viewModel.state.isSigningOut ? 0.5 : 1)
        }
        .buttonStyle(.plain)
        .disabled(viewModel.state.isSigningOut)
    }
}
