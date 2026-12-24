import Testing

@testable import OtoGyn

struct LoginScreenTest {
    @Test
    func passwordToggleDescription_namesTheAction() {
        #expect(passwordToggleDescription(isVisible: false) == "Mostrar contraseña")
        #expect(passwordToggleDescription(isVisible: true) == "Ocultar contraseña")
    }

    @Test
    func submitButtonTitle_reflectsLoadingState() {
        #expect(submitButtonTitle(isLoading: false) == "Entrar")
        #expect(submitButtonTitle(isLoading: true) == "Entrando")
    }
}
