package dev.andrei.alauncher.data.prefs

import dev.andrei.alauncher.data.dock.DockAction

enum class ClockFormatPref(val label: String) { SYSTEM("System"), H12("12-hour"), H24("24-hour") }

enum class AccentColor(val label: String, val argb: Long) {
    AMBER("Amber", 0xFFE8B04B),
    BLUE("Blue", 0xFF7FB3FF),
    GREEN("Green", 0xFF9BD6A8),
    WHITE("White", 0xFFEDEDED),
}

data class LauncherSettings(
    /** Ordered favourite app keys (see AppEntry.key); null until first-run defaults are saved. */
    val favourites: List<String>? = null,
    val dock: List<DockAction> = DockAction.DEFAULT,
    val clockFormat: ClockFormatPref = ClockFormatPref.SYSTEM,
    val accent: AccentColor = AccentColor.AMBER,
) {
    companion object {
        const val MAX_FAVOURITES = 8
    }
}

/** Pure list operations and (de)serialisation, Android-free for unit tests. */
object SettingsCodec {

    private const val SEP = "\n"

    fun encodeList(keys: List<String>): String = keys.joinToString(SEP)
    fun decodeList(raw: String?): List<String>? =
        raw?.let { if (it.isEmpty()) emptyList() else it.split(SEP).filter(String::isNotBlank) }

    fun encodeDock(dock: List<DockAction>): String = dock.joinToString(",") { it.name }

    /** Unknown names become NONE; always exactly [DockAction.SLOTS] entries. */
    fun decodeDock(raw: String?): List<DockAction> {
        if (raw.isNullOrBlank()) return DockAction.DEFAULT
        val parsed = raw.split(",").map { name -> DockAction.entries.firstOrNull { it.name == name } ?: DockAction.NONE }
        return (parsed + List(DockAction.SLOTS) { DockAction.NONE }).take(DockAction.SLOTS)
    }

    inline fun <reified E : Enum<E>> decodeEnum(raw: String?, default: E): E =
        enumValues<E>().firstOrNull { it.name == raw } ?: default
}

object FavouritesOps {

    fun add(list: List<String>, key: String, max: Int = LauncherSettings.MAX_FAVOURITES): List<String> =
        if (key in list || list.size >= max) list else list + key

    fun remove(list: List<String>, key: String): List<String> = list - key

    /** Move [key] by [delta] positions, clamped to the list bounds. */
    fun move(list: List<String>, key: String, delta: Int): List<String> {
        val from = list.indexOf(key)
        if (from < 0) return list
        val to = (from + delta).coerceIn(0, list.lastIndex)
        if (to == from) return list
        return list.toMutableList().apply { add(to, removeAt(from)) }
    }
}
