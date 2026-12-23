package com.tamayoclinic.otogyn.app

import org.junit.Assert.assertEquals
import org.junit.Test

class AppNavigationTest {
    @Test
    fun tabLabelsCapFontScaleAtDefault() {
        assertEquals(1f, tabLabelFontScale(2f))
        assertEquals(1f, tabLabelFontScale(1.5f))
        assertEquals(0.85f, tabLabelFontScale(0.85f))
    }
}
