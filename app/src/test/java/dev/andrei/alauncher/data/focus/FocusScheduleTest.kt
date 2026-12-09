package dev.andrei.alauncher.data.focus

import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FocusScheduleTest {

    private val rome = ZoneId.of("Europe/Rome")

    /** 2026-12-07 is a Monday. */
    private fun at(day: Int, hour: Int, minute: Int = 0, month: Int = 12, zone: ZoneId = rome) =
        ZonedDateTime.of(2026, month, day, hour, minute, 0, 0, zone)

    private fun mode(id: Int, start: String, end: String, vararg days: java.time.DayOfWeek, enabled: Boolean = true) =
        FocusMode(id, "M$id", schedule = Schedule(enabled, days.toSet(), LocalTime.parse(start), LocalTime.parse(end)))

    private fun active(modes: List<FocusMode>, t: ZonedDateTime) = FocusSchedule.activeAt(modes, t)?.modeId

    @Test
    fun `same-day window`() {
        val m = listOf(mode(1, "09:00", "12:00", MONDAY))
        assertNull(active(m, at(7, 8, 59)))
        assertEquals(1, active(m, at(7, 9, 0)))
        assertEquals(1, active(m, at(7, 11, 59)))
        assertNull(active(m, at(7, 12, 0)))
        assertNull(active(m, at(8, 10)))
    }

    @Test
    fun `overnight window ends the next day`() {
        val m = listOf(mode(1, "22:30", "07:00", MONDAY))
        assertNull(active(m, at(7, 22, 29)))
        assertEquals(1, active(m, at(7, 23, 0)))
        assertEquals(1, active(m, at(8, 6, 59)))
        assertNull(active(m, at(8, 7, 0)))
        assertNull(active(m, at(6, 23, 0)))
    }

    @Test
    fun `friday night runs into saturday and sunday wraps into monday`() {
        val fri = listOf(mode(1, "22:00", "08:00", FRIDAY))
        assertEquals(1, active(fri, at(12, 7, 0)))
        val sun = listOf(mode(1, "22:00", "06:00", SUNDAY))
        assertEquals(1, active(sun, at(14, 5, 0)))
    }

    @Test
    fun `equal start and end is a whole day`() {
        val m = listOf(mode(1, "08:00", "08:00", MONDAY))
        assertEquals(1, active(m, at(8, 7, 59)))
        assertNull(active(m, at(8, 8, 0)))
    }

    @Test
    fun `disabled schedule or no days never runs`() {
        assertNull(active(listOf(mode(1, "00:00", "23:59", MONDAY, enabled = false)), at(7, 10)))
        assertNull(active(listOf(mode(1, "00:00", "23:59")), at(7, 10)))
        assertNull(FocusSchedule.nextBoundary(listOf(mode(1, "00:00", "23:59")), at(7, 10)))
    }

    @Test
    fun `overlap - the latest start wins, then the other comes back`() {
        val m = listOf(mode(1, "20:00", "23:00", MONDAY), mode(2, "21:00", "22:00", MONDAY))
        assertEquals(1, active(m, at(7, 20, 30)))
        assertEquals(2, active(m, at(7, 21, 30)))
        assertEquals(1, active(m, at(7, 22, 30)))
        assertNull(active(m, at(7, 23, 30)))
    }

    @Test
    fun `next boundary is the nearest start or end`() {
        val m = listOf(mode(1, "22:30", "07:00", MONDAY, WEDNESDAY))
        assertEquals(at(7, 22, 30), FocusSchedule.nextBoundary(m, at(7, 12)))
        assertEquals(at(8, 7, 0), FocusSchedule.nextBoundary(m, at(7, 22, 30)))
        assertEquals(at(9, 22, 30), FocusSchedule.nextBoundary(m, at(8, 7, 0)))
        // Wednesday night → next Monday.
        assertEquals(at(14, 22, 30), FocusSchedule.nextBoundary(m, at(10, 8)))
    }

    @Test
    fun `spring forward - a start in the missing hour moves forward`() {
        // 2026-03-29 in Rome: 02:00 jumps to 03:00 (a Sunday).
        val m = listOf(mode(1, "02:30", "06:00", SUNDAY))
        val start = FocusSchedule.activeAt(m, at(29, 4, month = 3))!!.start
        assertEquals(LocalTime.of(3, 30), start.toLocalTime())
        assertNull(active(m, at(29, 1, 59, month = 3)))
    }

    @Test
    fun `fall back - a time that happens twice uses the first one`() {
        // 2026-10-25 in Rome: 03:00 goes back to 02:00 (a Sunday).
        val m = listOf(mode(1, "01:00", "02:30", SUNDAY))
        val window = FocusSchedule.activeAt(m, at(25, 1, 30, month = 10))!!
        assertEquals(90, java.time.Duration.between(window.start, window.end).toMinutes())
    }

    @Test
    fun `descriptions`() {
        val en = Locale.ENGLISH
        assertEquals("Mon–Fri 22:30–07:00", FocusSchedule.describe(Schedule(true, Schedule.WEEKDAYS, LocalTime.of(22, 30), LocalTime.of(7, 0)), true, en))
        assertEquals("Every day 9:00 PM–7:00 AM", FocusSchedule.describe(Schedule(true, Schedule.EVERY_DAY, LocalTime.of(21, 0), LocalTime.of(7, 0)), false, en))
        assertEquals("Weekends", FocusSchedule.describeDays(setOf(SATURDAY, SUNDAY), en))
        assertEquals("Mon, Wed, Fri", FocusSchedule.describeDays(setOf(FRIDAY, MONDAY, WEDNESDAY), en))
        assertEquals("Wed–Sat", FocusSchedule.describeDays(setOf(WEDNESDAY, java.time.DayOfWeek.THURSDAY, FRIDAY, SATURDAY), en))
    }

    @Test
    fun `schedule survives the codec and old data has none`() {
        val m = FocusMode(2, "Sleep", schedule = Schedule(true, setOf(MONDAY, FRIDAY), LocalTime.of(22, 45), LocalTime.of(6, 15)))
        assertEquals(m, FocusCodec.decode(2, FocusCodec.encode(m)))
        val oldFormat = "Sleep\tSTARRED\t1\tSILENT\torg.signal"
        assertEquals(FocusMode.default(2).schedule, FocusCodec.decode(2, oldFormat).schedule)
        val noDays = m.copy(schedule = m.schedule.copy(days = emptySet()))
        assertEquals(noDays, FocusCodec.decode(2, FocusCodec.encode(noDays)))
    }
}
