package com.tamayoclinic.otogyn.core.format

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormattingTest {
    @Test
    fun timesInsideAnyLabelUseTwentyFourHourFormat() {
        assertEquals("Desde 16:30", toTwentyFourHour("Desde 4:30 p. m."))
    }

    @Test
    fun convertsTwelveHourTimesWithPeriodsAndSpaces() {
        assertEquals("15:00", toTwentyFourHour("03:00 p. m."))
        assertEquals("09:00", toTwentyFourHour("09:00 a.\u00A0m."))
        assertEquals("12:00", toTwentyFourHour("12:00 p.\u202Fm."))
        assertEquals("00:15", toTwentyFourHour("12:15 a. m."))
        assertEquals("09:05", toTwentyFourHour("9:05 a. m."))
    }

    @Test
    fun leavesTwentyFourHourTimesUnchanged() {
        assertEquals("10:30 - 11:00", toTwentyFourHour("10:30 - 11:00"))
    }
}
