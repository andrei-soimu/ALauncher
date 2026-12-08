package dev.andrei.alauncher.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.andrei.alauncher.data.dock.DockAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val Context.dataStore by preferencesDataStore(name = "launcher_settings")

class SettingsRepository(context: Context) {

    private val store = context.applicationContext.dataStore
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private object Keys {
        val FAVOURITES = stringPreferencesKey("favourites")
        val DOCK = stringPreferencesKey("dock")
        val CLOCK = stringPreferencesKey("clock_format")
        val ACCENT = stringPreferencesKey("accent")
    }

    private val flow: Flow<LauncherSettings> = store.data.map { p ->
        LauncherSettings(
            favourites = SettingsCodec.decodeList(p[Keys.FAVOURITES]),
            dock = SettingsCodec.decodeDock(p[Keys.DOCK]),
            clockFormat = SettingsCodec.decodeEnum(p[Keys.CLOCK], ClockFormatPref.SYSTEM),
            accent = SettingsCodec.decodeEnum(p[Keys.ACCENT], AccentColor.AMBER),
        )
    }

    /** Null until the first read completes, so callers can tell "loading" from "defaults". */
    val settings: StateFlow<LauncherSettings?> = flow.stateIn(scope, SharingStarted.Eagerly, null)

    fun setFavourites(keys: List<String>) = edit { it[Keys.FAVOURITES] = SettingsCodec.encodeList(keys) }

    fun updateFavourites(transform: (List<String>) -> List<String>) = edit { p ->
        val current = SettingsCodec.decodeList(p[Keys.FAVOURITES]) ?: emptyList()
        p[Keys.FAVOURITES] = SettingsCodec.encodeList(transform(current))
    }

    fun setDockSlot(slot: Int, action: DockAction) = edit { p ->
        val dock = SettingsCodec.decodeDock(p[Keys.DOCK]).toMutableList()
        if (slot in dock.indices) dock[slot] = action
        p[Keys.DOCK] = SettingsCodec.encodeDock(dock)
    }

    fun setClockFormat(format: ClockFormatPref) = edit { it[Keys.CLOCK] = format.name }
    fun setAccent(accent: AccentColor) = edit { it[Keys.ACCENT] = accent.name }

    private fun edit(block: (MutablePreferences) -> Unit) {
        scope.launch { store.edit { block(it) } }
    }
}

