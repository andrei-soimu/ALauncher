package dev.andrei.alauncher.data.focus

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
) {
    companion object {
        const val MAX_NAME = 20
        val DEFAULTS = listOf(FocusMode(1, "Focus"), FocusMode(2, "Sleep"))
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

    /** Fields: name, calls, repeat callers (1/0), others, comma-separated packages. */
    fun encode(mode: FocusMode): String = listOf(
        cleanName(mode.name),
        mode.calls.name,
        if (mode.repeatCallers) "1" else "0",
        mode.others.name,
        mode.allowedApps.sorted().joinToString(APP),
    ).joinToString(FIELD)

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
        )
    }
}
