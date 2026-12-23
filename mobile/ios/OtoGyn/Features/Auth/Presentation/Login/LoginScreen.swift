import SwiftUI

struct LoginScreen: View {
    @State private var viewModel: LoginViewModel
    private let onSignedIn: (UserSession) -> Void

    init(viewModel: LoginViewModel, onSignedIn: @escaping (UserSession) -> Void) {
        _viewModel = State(initialValue: viewModel)
        self.onSignedIn = onSignedIn
    }

    var body: some View {
        ScrollView {
            VStack(spacing: 16) {
                Text("OtoGyn")
                    .font(.largeTitle.weight(.bold))
                    .accessibilityAddTraits(.isHeader)

                FormField(label: "Correo", text: email, keyboardType: .emailAddress)
                    .textContentType(.username)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                    .submitLabel(.next)
                    .disabled(viewModel.state.isLoading)

                FormField(label: "Contraseña", text: password, isSecure: true)
                    .textContentType(.password)
                    .submitLabel(.done)
                    .disabled(viewModel.state.isLoading)

                if let error = viewModel.state.error {
                    Text(error)
                        .font(.footnote)
                        .foregroundStyle(OtoGynTheme.error)
                        .multilineTextAlignment(.center)
                }

                PrimaryButton(title: "Entrar", isEnabled: viewModel.state.canSubmit) {
                    viewModel.onIntent(.submit)
                }

                if viewModel.state.isLoading {
                    LoadingView()
                }
            }
            .padding(24)
        }
        .otoGynTheme()
        .onChange(of: viewModel.state.error, initial: true) { _, error in
            // VoiceOver does not read a text that just appears.
            if let error {
                AccessibilityNotification.Announcement(error).post()
            }
        }
        .onChange(of: viewModel.pendingEffects.count, initial: true) {
            for effect in viewModel.consumeEffects() {
                switch effect {
                case let .signedIn(session):
                    onSignedIn(session)
                }
            }
        }
    }

    private var email: Binding<String> {
        Binding(get: { viewModel.state.email }, set: { viewModel.onIntent(.emailChanged($0)) })
    }

    private var password: Binding<String> {
        Binding(get: { viewModel.state.password }, set: { viewModel.onIntent(.passwordChanged($0)) })
    }
}
