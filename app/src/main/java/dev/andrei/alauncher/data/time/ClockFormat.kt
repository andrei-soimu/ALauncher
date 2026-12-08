package dev.andrei.alauncher.data.time

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Pure formatting for the home clock, kept Android-free for unit tests. */
object ClockFormat {

    /** "09:05" (24h) or "9:05" (12h, no AM/PM — the big clock stays minimal). */
    fun time(now: LocalDateTime, is24Hour: Boolean, locale: Locale = Locale.getDefault()): String =
        now.format(DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm", locale))

    /** "Fri, 11 Dec 2026" — the format from the design. */
    fun date(now: LocalDateTime, locale: Locale = Locale.getDefault()): String =
        now.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale))
}
