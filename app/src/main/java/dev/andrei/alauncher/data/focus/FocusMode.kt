package dev.andrei.alauncher.data.focus

import java.time.DayOfWeek
import java.time.LocalTime

/** Who may ring the phone while a focus mode is on. */
enum class CallRule(val label: String) {
    NOBODY("Nobody"),
    STARRED("Starred contacts"),
    CONTACTS("All contacts"),
    EVERYONE("Everyone"),
}

/** What happens to notifications from apps that aren't allowed. */
enum class OtherNotifications(val label: String) {
    SILENT("Keep silently"),
    HIDE("Hide"),
}

/**
 * When a mode turns itself on: on each of [days] at [start], until [end]. An [end] at or
 * before [start] is on the next day, so 22:30–07:00 runs overnight. Off unless [enabled].
 */
data class Schedule(
    val enabled: Boolean = false,
    /** The days the window *starts* on. */
    val days: Set<DayOfWeek> = WEEKDAYS,
    val start: LocalTime = LocalTime.of(9, 0),
    val end: LocalTime = LocalTime.of(17, 0),
) {
    val isActive: Boolean get() = enabled && days.isNotEmpty()

    companion object {
        val WEEKDAYS: Set<DayOfWeek> = DayOfWeek.entries.take(5).toSet()
        val EVERY_DAY: Set<DayOfWeek> = DayOfWeek.entries.toSet()
    }
}

/** A custom mode: notifications from [allowedApps] and the calls in [calls] get through. */
data class FocusMode(
    val id: Int,
    val name: String,
    /** Package names; one entry covers the app in every user profile. */
    val allowedApps: Set<String> = emptySet(),
    val calls: CallRule = CallRule.STARRED,
    /** A second call from the same number within 15 minutes rings (Android's repeat-caller rule). */
    val repeatCallers: Boolean = true,
    val others: OtherNotifications = OtherNotifications.SILENT,
    val schedule: Schedule = Schedule(),
    /** Home shows [favourites] while this mode is on; otherwise Default's list. */
    val ownFavourites: Boolean = false,
    /** The mode's own favourites (app keys, in order); null until first turned on. Kept when switched off. */
    val favourites: List<String>? = null,
) {
    companion object {
        const val MAX_NAME = 20
        val DEFAULTS = listOf(
            FocusMode(1, "Focus"),
            FocusMode(2, "Sleep", schedule = Schedule(days = Schedule.EVERY_DAY, start = LocalTime.of(22, 30), end = LocalTime.of(7, 0))),
        )
        fun default(id: Int) = DEFAULTS.firstOrNull { it.id == id } ?: FocusMode(id, "Mode $id")
    }
}

/**
 * Focus modes are opt-in: while [enabled] is false nothing system-wide is set up.
 * [activeId] is 0 for Default, otherwise a [FocusMode.id].
 */
data class FocusSettings(
    val enabled: Boolean = false,
    val activeId: Int = DEFAULT_ID,
    val modes: List<FocusMode> = FocusMode.DEFAULTS,
) {
    val active: FocusMode? get() = if (enabled) modes.firstOrNull { it.id == activeId } else null

    companion object {
        const val DEFAULT_ID = 0
    }
}

/** Android-free (de)serialisation of one mode, for DataStore and unit tests. */
object FocusCodec {

    private const val FIELD = "\t"
    private const val APP = ","

    fun cleanName(raw: String): String =
        raw.replace(Regex("[\\t\\r\\n]"), " ").take(FocusMode.MAX_NAME)

    /**
     * Fields: name, calls, repeat callers (1/0), others, comma-separated packages, then the
     * schedule: on (1/0), ISO day numbers ("12345"), start and end as minutes of the day.
     */
    fun encode(mode: FocusMode): String = listOf(
        cleanName(mode.name),
        mode.calls.name,
        if (mode.repeatCallers) "1" else "0",
        mode.others.name,
        mode.allowedApps.sorted().joinToString(APP),
        if (mode.schedule.enabled) "1" else "0",
        mode.schedule.days.sorted().joinToString("") { it.value.toString() },
        minutes(mode.schedule.start).toString(),
        minutes(mode.schedule.end).toString(),
    ).joinToString(FIELD)

    private fun minutes(t: LocalTime) = t.hour * 60 + t.minute

    private fun time(raw: String?): LocalTime? =
        raw?.toIntOrNull()?.takeIf { it in 0 until 24 * 60 }?.let { LocalTime.of(it / 60, it % 60) }

    /** Data saved before schedules existed has no schedule fields: the default applies. */
    private fun decodeSchedule(f: List<String>, fallback: Schedule): Schedule {
        if (f.size < 9) return fallback
        return Schedule(
            enabled = f[5] == "1",
            days = f[6].mapNotNull { c -> c.digitToIntOrNull()?.takeIf { it in 1..7 }?.let(DayOfWeek::of) }.toSet(),
            start = time(f[7]) ?: fallback.start,
            end = time(f[8]) ?: fallback.end,
        )
    }

    /** Missing or damaged fields fall back to [FocusMode.default] values. */
    fun decode(id: Int, raw: String?): FocusMode {
        val fallback = FocusMode.default(id)
        if (raw.isNullOrEmpty()) return fallback
        val f = raw.split(FIELD)
        return FocusMode(
            id = id,
            name = f.getOrNull(0)?.takeIf { it.isNotBlank() } ?: fallback.name,
            calls = CallRule.entries.firstOrNull { it.name == f.getOrNull(1) } ?: fallback.calls,
            repeatCallers = when (f.getOrNull(2)) { "1" -> true; "0" -> false; else -> fallback.repeatCallers },
            others = OtherNotifications.entries.firstOrNull { it.name == f.getOrNull(3) } ?: fallback.others,
            allowedApps = f.getOrNull(4).orEmpty().split(APP).filter(String::isNotBlank).toSet(),
            schedule = decodeSchedule(f, fallback.schedule),
        )
    }
}
