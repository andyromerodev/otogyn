import Combine
import SwiftUI
import UIKit

struct LoginScreen: View {
    @State private var viewModel: LoginViewModel
    @State private var isPasswordVisible = false
    @State private var isKeyboardVisible = false
    @State private var isScrolled = false
    @State private var restorePasswordFocus = false
    @FocusState private var focusedField: LoginFieldKind?
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    private let onSignedIn: (UserSession) -> Void

    init(viewModel: LoginViewModel, onSignedIn: @escaping (UserSession) -> Void) {
        _viewModel = State(initialValue: viewModel)
        self.onSignedIn = onSignedIn
    }

    var body: some View {
        GeometryReader { proxy in
            ScrollView {
                VStack(spacing: 0) {
                    header(topInset: proxy.safeAreaInsets.top)
                    form
                }
                .background {
                    GeometryReader { contentProxy in
                        Color.clear.preference(
                            key: LoginScrollOffsetKey.self,
                            value: contentProxy.frame(in: .named("loginScroll")).minY
                        )
                    }
                }
            }
            .ignoresSafeArea(edges: .top)
            .coordinateSpace(name: "loginScroll")
            .overlay(alignment: .top) {
                if isScrolled {
                    // Keeps the status bar readable once the header scrolls away (e.g. with the keyboard open).
                    ZStack {
                        OtoGynTheme.background
                        OtoGynTheme.primarySoft
                    }
                    .frame(maxWidth: .infinity)
                    .frame(height: proxy.safeAreaInsets.top)
                    .allowsHitTesting(false)
                    .accessibilityHidden(true)
                }
            }
            .scrollDismissesKeyboard(.interactively)
            .onPreferenceChange(LoginScrollOffsetKey.self) { minY in
                let scrolled = minY < -0.5
                if isScrolled != scrolled {
                    isScrolled = scrolled
                }
            }
        }
        .otoGynTheme()
        .onReceive(NotificationCenter.default.publisher(for: UIResponder.keyboardWillShowNotification)) { _ in
            isKeyboardVisible = true
        }
        .onReceive(NotificationCenter.default.publisher(for: UIResponder.keyboardWillHideNotification)) { _ in
            isKeyboardVisible = false
        }
        .onChange(of: isPasswordVisible) { _, _ in
            if restorePasswordFocus {
                restorePasswordFocus = false
                focusedField = .password
            }
        }
        .onChange(of: viewModel.state.isLoading) { _, isLoading in
            // VoiceOver does not announce a button title changing to the loading state.
            if isLoading {
                AccessibilityNotification.Announcement(submitButtonTitle(isLoading: true)).post()
            }
        }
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

    private func header(topInset: CGFloat) -> some View {
        let shape = UnevenRoundedRectangle(
            topLeadingRadius: 0,
            bottomLeadingRadius: 36,
            bottomTrailingRadius: 36,
            topTrailingRadius: 0,
            style: .continuous
        )

        return ZStack(alignment: .bottomTrailing) {
            VStack(alignment: .leading, spacing: 4) {
                Text("OtoGyn")
                    .font(.largeTitle.weight(.bold))
                    .foregroundStyle(OtoGynTheme.textPrimary)
                    .lineLimit(1)
                    .minimumScaleFactor(0.5)
                    .accessibilityAddTraits(.isHeader)
                    .accessibilityIdentifier("login_title")
                if !isKeyboardVisible {
                    Text("Tu consultorio al día")
                        .font(.body)
                        .foregroundStyle(OtoGynTheme.textPrimary)
                        .transition(.opacity)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.leading, 24)
            .padding(.trailing, 112)
            .padding(.top, isKeyboardVisible ? 12 : 28)
            .padding(.bottom, isKeyboardVisible ? 12 : 24)
            .frame(maxWidth: .infinity, minHeight: 112, alignment: .topLeading)

            decorativeSquare
                .padding(.trailing, 20)
                .padding(.bottom, 20)
        }
        .padding(.top, topInset)
        .background {
            shape
                .fill(OtoGynTheme.primarySoft)
                .overlay(alignment: .topTrailing) {
                    decorativeCircle
                }
                .clipShape(shape)
        }
        .animation(reduceMotion ? nil : .snappy(duration: 0.3), value: isKeyboardVisible)
    }

    private var decorativeCircle: some View {
        Circle()
            .fill(OtoGynTheme.primary.opacity(0.10))
            .frame(width: 184, height: 184)
            .offset(x: 64, y: -64)
            .allowsHitTesting(false)
            .accessibilityHidden(true)
    }

    private var decorativeSquare: some View {
        RoundedRectangle(cornerRadius: 22, style: .continuous)
            .fill(OtoGynTheme.primary)
            .frame(width: 74, height: 74)
            .rotationEffect(.degrees(18))
            .allowsHitTesting(false)
            .accessibilityHidden(true)
    }

    private var form: some View {
        VStack(alignment: .leading, spacing: 0) {
            Text("Iniciar sesión")
                .font(.title2.weight(.bold))
                .foregroundStyle(OtoGynTheme.textPrimary)
                .accessibilityAddTraits(.isHeader)
                .padding(.bottom, 20)

            LoginTextField(
                label: "Correo",
                text: email,
                field: .email,
                focus: $focusedField,
                keyboardType: .emailAddress,
                textContentType: .username,
                submitLabel: .next,
                isError: hasError,
                isEnabled: !viewModel.state.isLoading,
                onSubmit: { focusedField = .password },
                accessibilityIdentifier: "login_email"
            )
            .padding(.bottom, 14)

            LoginTextField(
                label: "Contraseña",
                text: password,
                field: .password,
                focus: $focusedField,
                textContentType: .password,
                submitLabel: .done,
                isSecure: true,
                isSecureVisible: isPasswordVisible,
                onToggleSecureVisibility: togglePasswordVisibility,
                isError: hasError,
                isEnabled: !viewModel.state.isLoading,
                onSubmit: submitFromKeyboard,
                accessibilityIdentifier: "login_password"
            )

            if let error = viewModel.state.error {
                LoginErrorBanner(message: error)
                    .padding(.top, 16)
            }

            LoginSubmitButton(
                isLoading: viewModel.state.isLoading,
                isEnabled: viewModel.state.canSubmit,
                reduceMotion: reduceMotion,
                action: { viewModel.onIntent(.submit) }
            )
            .padding(.top, 24)
        }
        .padding(.horizontal, 24)
        .padding(.top, 24)
        .padding(.bottom, 32)
    }

    private var hasError: Bool {
        viewModel.state.error != nil
    }

    private var email: Binding<String> {
        Binding(get: { viewModel.state.email }, set: { viewModel.onIntent(.emailChanged($0)) })
    }

    private var password: Binding<String> {
        Binding(get: { viewModel.state.password }, set: { viewModel.onIntent(.passwordChanged($0)) })
    }

    private func togglePasswordVisibility() {
        restorePasswordFocus = focusedField == .password
        isPasswordVisible.toggle()
    }

    private func submitFromKeyboard() {
        guard viewModel.state.canSubmit else { return }
        focusedField = nil
        viewModel.onIntent(.submit)
    }
}

private struct LoginScrollOffsetKey: PreferenceKey {
    static let defaultValue: CGFloat = 0

    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) {
        value = nextValue()
    }
}

private enum LoginFieldKind: Hashable {
    case email
    case password
}

private struct LoginTextField: View {
    let label: String
    @Binding var text: String
    let field: LoginFieldKind
    let focus: FocusState<LoginFieldKind?>.Binding
    var keyboardType: UIKeyboardType = .default
    var textContentType: UITextContentType? = nil
    var submitLabel: SubmitLabel = .done
    var isSecure: Bool = false
    var isSecureVisible: Bool = false
    var onToggleSecureVisibility: (() -> Void)? = nil
    var isError: Bool = false
    var isEnabled: Bool = true
    var onSubmit: () -> Void = {}
    let accessibilityIdentifier: String

    private var isFocused: Bool {
        focus.wrappedValue == field
    }

    private var borderColor: Color {
        if isError { return OtoGynTheme.error }
        if isFocused { return OtoGynTheme.primary }
        return OtoGynTheme.primary.opacity(0.35)
    }

    private var borderWidth: CGFloat {
        isError || isFocused ? 1.5 : 1
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(label)
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(OtoGynTheme.textPrimary)
                .accessibilityHidden(true)

            HStack(spacing: 0) {
                fieldText
                    .focused(focus, equals: field)
                    .font(.body)
                    .keyboardType(keyboardType)
                    .textContentType(textContentType)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                    .submitLabel(submitLabel)
                    .onSubmit(onSubmit)
                    .foregroundStyle(OtoGynTheme.textPrimary)
                    .padding(.leading, 16)
                    .padding(.trailing, isSecure ? 0 : 16)
                    .frame(minHeight: 56)
                    .accessibilityLabel(label)
                    .accessibilityIdentifier(accessibilityIdentifier)
                    .disabled(!isEnabled)

                if isSecure, let onToggleSecureVisibility {
                    Button(action: onToggleSecureVisibility) {
                        Image(systemName: isSecureVisible ? "eye.slash" : "eye")
                            .font(.body.weight(.semibold))
                            .foregroundStyle(OtoGynTheme.primary)
                            .frame(minWidth: 44, minHeight: 44)
                            .contentShape(Rectangle())
                            .accessibilityHidden(true)
                    }
                    .buttonStyle(.plain)
                    .padding(.trailing, 6)
                    .disabled(!isEnabled)
                    .accessibilityLabel(passwordToggleDescription(isVisible: isSecureVisible))
                    .accessibilityIdentifier("login_password_toggle")
                }
            }
            .frame(minHeight: 56)
            .background(
                OtoGynTheme.primarySoft.opacity(0.45),
                in: RoundedRectangle(cornerRadius: 18, style: .continuous)
            )
            .overlay {
                RoundedRectangle(cornerRadius: 18, style: .continuous)
                    .strokeBorder(borderColor, lineWidth: borderWidth)
            }
            .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
            .contentShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
            .opacity(isEnabled ? 1 : 0.65)
        }
    }

    @ViewBuilder
    private var fieldText: some View {
        if isSecure && !isSecureVisible {
            SecureField(label, text: $text)
        } else {
            TextField(label, text: $text)
        }
    }
}

private struct LoginErrorBanner: View {
    let message: String

    var body: some View {
        HStack(alignment: .top, spacing: 10) {
            Image(systemName: "exclamationmark.circle.fill")
                .font(.body)
                .foregroundStyle(OtoGynTheme.error)
                .accessibilityHidden(true)
            Text(message)
                .font(.footnote)
                .foregroundStyle(OtoGynTheme.error)
                .multilineTextAlignment(.leading)
                .fixedSize(horizontal: false, vertical: true)
                .frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(14)
        .background(
            OtoGynTheme.error.opacity(0.10),
            in: RoundedRectangle(cornerRadius: 16, style: .continuous)
        )
        .accessibilityElement(children: .combine)
        .accessibilityIdentifier("login_error")
    }
}

private struct LoginSubmitButton: View {
    let isLoading: Bool
    let isEnabled: Bool
    let reduceMotion: Bool
    let action: () -> Void

    private var cornerRadius: CGFloat {
        isLoading ? 16 : 26
    }

    var body: some View {
        Button(action: action) {
            HStack(spacing: 10) {
                if isLoading {
                    ProgressView()
                        .controlSize(.small)
                        .tint(.white)
                        .accessibilityHidden(true)
                }
                Text(submitButtonTitle(isLoading: isLoading))
                    .font(.headline)
                if !isLoading {
                    Image(systemName: "arrow.right")
                        .font(.headline.weight(.semibold))
                        .accessibilityHidden(true)
                }
            }
            .foregroundStyle(.white)
            .padding(.horizontal, 20)
            .padding(.vertical, 12)
            .frame(maxWidth: .infinity, minHeight: 52)
            .background(
                OtoGynTheme.primary,
                in: RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
            )
            .contentShape(RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
            .animation(reduceMotion ? nil : .snappy(duration: 0.3), value: isLoading)
            .opacity(isEnabled || isLoading ? 1 : 0.5)
        }
        .disabled(!isEnabled)
        .accessibilityIdentifier("login_submit")
    }
}

func submitButtonTitle(isLoading: Bool) -> String {
    isLoading ? "Entrando" : "Entrar"
}

func passwordToggleDescription(isVisible: Bool) -> String {
    isVisible ? "Ocultar contraseña" : "Mostrar contraseña"
}
