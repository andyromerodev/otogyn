package com.tamayoclinic.otogyn.core.designsystem

import org.junit.Assert.assertEquals
import org.junit.Test

class GroupedRowTest {
    @Test
    fun cornersRoundTheOuterEdgesOfTheGroup() {
        assertEquals(GroupedRowCorners(top = 24, bottom = 24), groupedRowCorners(0, 1))
        assertEquals(GroupedRowCorners(top = 24, bottom = 6), groupedRowCorners(0, 3))
        assertEquals(GroupedRowCorners(top = 6, bottom = 6), groupedRowCorners(1, 3))
        assertEquals(GroupedRowCorners(top = 6, bottom = 24), groupedRowCorners(2, 3))
    }
}
