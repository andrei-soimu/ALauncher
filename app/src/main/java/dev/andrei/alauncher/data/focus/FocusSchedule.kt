package dev.andrei.alauncher.data.focus

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** One run of a scheduled mode, from [start] (inclusive) to [end] (exclusive). */
data class ScheduleWindow(val modeId: Int, val start: ZonedDateTime, val end: ZonedDateTime) {
    operator fun contains(t: ZonedDateTime) = !t.isBefore(start) && t.isBefore(end)
}

/** Pure schedule arithmetic (java.time, no Android), unit-tested. */
object FocusSchedule {

    /** Longest window is 24 h, so a day either side plus a week ahead covers every case. */
    private const val DAYS_BACK = 1L
    private const val DAYS_AHEAD = 8L

    /**
     * The window that starts on [date]. Times that don't exist (DST gap) move forward by the
     * gap; times that exist twice (DST overlap) use the first occurrence.
     */
    fun windowOn(modeId: Int, schedule: Schedule, date: LocalDate, now: ZonedDateTime): ScheduleWindow {
        val zone = now.zone
        val start = ZonedDateTime.of(date, schedule.start, zone)
        val endDate = if (schedule.end.isAfter(schedule.start)) date else date.plusDays(1)
        val end = ZonedDateTime.of(endDate, schedule.end, zone)
        return ScheduleWindow(modeId, start, end)
    }

    /** Every window of every scheduled mode that could matter around [now]. */
    fun windowsAround(modes: List<FocusMode>, now: ZonedDateTime): List<ScheduleWindow> {
        val today = now.toLocalDate()
        return modes.filter { it.schedule.isActive }.flatMap { mode ->
            (-DAYS_BACK..DAYS_AHEAD).map { today.plusDays(it) }
                .filter { it.dayOfWeek in mode.schedule.days }
                .map { windowOn(mode.id, mode.schedule, it, now) }
        }
    }

    /**
     * The mode that should be on at [now], or null for Default. When windows overlap, the one
     * that started most recently wins (ties: the lower mode id).
     */
    fun activeAt(modes: List<FocusMode>, now: ZonedDateTime): ScheduleWindow? =
        windowsAround(modes, now)
            .filter { now in it }
            .sortedWith(compareByDescending<ScheduleWindow> { it.start.toInstant() }.thenBy { it.modeId })
            .firstOrNull()

    /** The next moment any schedule starts or ends, strictly after [now]; null if none. */
    fun nextBoundary(modes: List<FocusMode>, now: ZonedDateTime): ZonedDateTime? =
        windowsAround(modes, now)
            .flatMap { listOf(it.start, it.end) }
            .filter { it.isAfter(now) }
            .minByOrNull { it.toInstant() }

    /** "Mon–Fri 22:30–07:00", "Every day 9:00 PM–7:00 AM", "Mon, Wed 9:00–12:00". */
    fun describe(schedule: Schedule, use24h: Boolean, locale: Locale = Locale.getDefault()): String =
        "${describeDays(schedule.days, locale)} ${formatTime(schedule.start, use24h, locale)}–${formatTime(schedule.end, use24h, locale)}"

    fun formatTime(time: LocalTime, use24h: Boolean, locale: Locale = Locale.getDefault()): String =
        time.format(DateTimeFormatter.ofPattern(if (use24h) "HH:mm" else "h:mm a", locale))

    fun dayLabel(day: DayOfWeek, locale: Locale = Locale.getDefault()): String =
        day.getDisplayName(TextStyle.SHORT, locale)

    fun describeDays(days: Set<DayOfWeek>, locale: Locale = Locale.getDefault()): String {
        val sorted = days.sorted()
        return when {
            sorted.isEmpty() -> "No days"
            sorted.size == 7 -> "Every day"
            days == Schedule.WEEKDAYS -> "${dayLabel(DayOfWeek.MONDAY, locale)}–${dayLabel(DayOfWeek.FRIDAY, locale)}"
            days == setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY) -> "Weekends"
            isRun(sorted) && sorted.size >= 3 -> "${dayLabel(sorted.first(), locale)}–${dayLabel(sorted.last(), locale)}"
            else -> sorted.joinToString(", ") { dayLabel(it, locale) }
        }
    }

    private fun isRun(sorted: List<DayOfWeek>) =
        sorted.zipWithNext().all { (a, b) -> b.value == a.value + 1 }
}
