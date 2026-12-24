package com.tamayoclinic.otogyn.features.auth.presentation

import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.tamayoclinic.otogyn.features.auth.presentation.login.loginPasswordVisualTransformation
import com.tamayoclinic.otogyn.features.auth.presentation.login.passwordToggleDescription
import com.tamayoclinic.otogyn.features.auth.presentation.login.submitButtonTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginScreenTest {
    @Test
    fun passwordToggleDescription_namesTheAction() {
        assertEquals("Mostrar contraseña", passwordToggleDescription(false))
        assertEquals("Ocultar contraseña", passwordToggleDescription(true))
    }

    @Test
    fun submitButtonTitle_reflectsLoadingState() {
        assertEquals("Entrar", submitButtonTitle(false))
        assertEquals("Entrando", submitButtonTitle(true))
    }

    @Test
    fun passwordTransformation_masksWhenHidden() {
        assertTrue(loginPasswordVisualTransformation(false) is PasswordVisualTransformation)
    }

    @Test
    fun passwordTransformation_showsPlainTextWhenVisible() {
        assertSame(VisualTransformation.None, loginPasswordVisualTransformation(true))
    }
}
