import SwiftUI

struct AccountScreen: View {
    @State private var viewModel: AccountViewModel
    private let onSignedOut: () -> Void

    init(viewModel: AccountViewModel, onSignedOut: @escaping () -> Void) {
        _viewModel = State(initialValue: viewModel)
        self.onSignedOut = onSignedOut
    }

    var body: some View {
        NavigationStack {
            List {
                Section {
                    Text(viewModel.state.session.name)
                        .font(.headline)
                    Text(viewModel.state.session.email)
                    Text(viewModel.state.roleName)
                }

                Section {
                    Button("Cerrar sesión", role: .destructive) {
                        viewModel.onIntent(.signOut)
                    }
                    .disabled(viewModel.state.isSigningOut)
                }
            }
            .navigationTitle("Cuenta")
            .hidesTabRootTitle()
        }
        .onChange(of: viewModel.pendingEffects.count, initial: true) {
            for effect in viewModel.consumeEffects() {
                switch effect {
                case .signedOut:
                    onSignedOut()
                }
            }
        }
    }
}
