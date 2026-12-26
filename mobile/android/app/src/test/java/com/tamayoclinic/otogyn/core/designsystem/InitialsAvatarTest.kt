package com.tamayoclinic.otogyn.core.designsystem

import org.junit.Assert.assertEquals
import org.junit.Test

class InitialsAvatarTest {
    @Test
    fun initialsUseFirstAndLastWords() {
        assertEquals("CE", initialsOf("Carlos Ejemplo"))
        assertEquals("DD", initialsOf("Dra. Demo"))
        assertEquals("AL", initialsOf("  ana   maria  lopez "))
    }

    @Test
    fun singleWordUsesItsFirstLetter() {
        assertEquals("A", initialsOf("ana"))
    }

    @Test
    fun emptyNameHasNoInitials() {
        assertEquals("", initialsOf("   "))
    }

    @Test
    fun toneIsStableForTheSameName() {
        assertEquals(initialsToneFor("Carlos Ejemplo"), initialsToneFor("Carlos Ejemplo"))
    }
}
