package dev.andrei.alauncher.data.time

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.util.Locale

class ClockFormatTest {

    private val morning = LocalDateTime.of(2026, 12, 11, 9, 5)
    private val evening = LocalDateTime.of(2026, 12, 11, 21, 40)

    @Test
    fun `24 hour time is zero padded`() {
        assertEquals("09:05", ClockFormat.time(morning, is24Hour = true, Locale.ENGLISH))
        assertEquals("21:40", ClockFormat.time(evening, is24Hour = true, Locale.ENGLISH))
    }

    @Test
    fun `12 hour time has no padding and no am pm`() {
        assertEquals("9:05", ClockFormat.time(morning, is24Hour = false, Locale.ENGLISH))
        assertEquals("9:40", ClockFormat.time(evening, is24Hour = false, Locale.ENGLISH))
    }

    @Test
    fun `date matches the design format`() {
        assertEquals("Fri, 11 Dec 2026", ClockFormat.date(morning, Locale.ENGLISH))
    }

    @Test
    fun `date follows locale`() {
        assertEquals("ven, 11 dic 2026", ClockFormat.date(morning, Locale.ITALIAN))
    }
}
