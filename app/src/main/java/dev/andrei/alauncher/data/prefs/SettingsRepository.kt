package dev.andrei.alauncher.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.intPreferencesKey
import dev.andrei.alauncher.data.dock.DockAction
import dev.andrei.alauncher.data.focus.FocusCodec
import dev.andrei.alauncher.data.focus.FocusMode
import dev.andrei.alauncher.data.focus.FocusSettings
import dev.andrei.alauncher.data.weather.Place
import dev.andrei.alauncher.data.weather.TemperatureUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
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
        val WEATHER_ENABLED = booleanPreferencesKey("weather_enabled")
        val WEATHER_MODE = stringPreferencesKey("weather_mode")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val TEMP_UNIT = stringPreferencesKey("temperature_unit")
        val FOCUS_ENABLED = booleanPreferencesKey("focus_enabled")
        val FOCUS_ACTIVE = intPreferencesKey("focus_active")
        fun focusMode(id: Int) = stringPreferencesKey("focus_mode_$id")
        fun ownFavourites(id: Int) = booleanPreferencesKey("favourites_own_$id")
        fun modeFavourites(id: Int) = stringPreferencesKey("favourites_mode_$id")
        fun favourites(listId: Int) = if (listId == FocusSettings.DEFAULT_ID) FAVOURITES else modeFavourites(listId)
    }

    private val flow: Flow<LauncherSettings> = store.data.map(::read)

    private fun read(p: Preferences) =
        LauncherSettings(
            favourites = SettingsCodec.decodeList(p[Keys.FAVOURITES]),
            dock = SettingsCodec.decodeDock(p[Keys.DOCK]),
            clockFormat = SettingsCodec.decodeEnum(p[Keys.CLOCK], ClockFormatPref.SYSTEM),
            accent = SettingsCodec.decodeEnum(p[Keys.ACCENT], AccentColor.AMBER),
            weatherEnabled = p[Keys.WEATHER_ENABLED] ?: true,
            weatherMode = SettingsCodec.decodeEnum(p[Keys.WEATHER_MODE], WeatherMode.NONE),
            city = SettingsCodec.decodePlace(p[Keys.WEATHER_CITY]),
            temperatureUnit = SettingsCodec.decodeEnum(p[Keys.TEMP_UNIT], LauncherSettings.defaultUnit()),
            focus = FocusSettings(
                enabled = p[Keys.FOCUS_ENABLED] ?: false,
                activeId = p[Keys.FOCUS_ACTIVE] ?: FocusSettings.DEFAULT_ID,
                modes = FocusMode.DEFAULTS.map {
                    FocusCodec.decode(it.id, p[Keys.focusMode(it.id)]).copy(
                        ownFavourites = p[Keys.ownFavourites(it.id)] ?: false,
                        favourites = SettingsCodec.decodeList(p[Keys.modeFavourites(it.id)]),
                    )
                },
            ),
        )

    /** Null until the first read completes, so callers can tell "loading" from "defaults". */
    val settings: StateFlow<LauncherSettings?> = flow.stateIn(scope, SharingStarted.Eagerly, null)

    fun setFavourites(keys: List<String>) = edit { it[Keys.FAVOURITES] = SettingsCodec.encodeList(keys) }

    /** Edits the list Home shows right now (Default's, or the active mode's own list). */
    fun updateFavourites(transform: (List<String>) -> List<String>) = edit { p ->
        updateList(p, read(p).shownFavouritesId, transform)
    }

    /** Edits one list: [FocusSettings.DEFAULT_ID] for Default, otherwise a mode id. */
    fun updateFavourites(listId: Int, transform: (List<String>) -> List<String>) = edit { p ->
        updateList(p, listId, transform)
    }

    private fun updateList(p: MutablePreferences, listId: Int, transform: (List<String>) -> List<String>) {
        val key = Keys.favourites(listId)
        p[key] = SettingsCodec.encodeList(transform(SettingsCodec.decodeList(p[key]).orEmpty()))
    }

    /**
     * Gives a mode its own favourites, or back to Default's. The first time, the mode's list
     * starts as a copy of Default's; after that the saved list is kept while switched off.
     */
    fun setOwnFavourites(modeId: Int, own: Boolean) = edit { p ->
        p[Keys.ownFavourites(modeId)] = own
        if (own && p[Keys.modeFavourites(modeId)] == null) {
            p[Keys.modeFavourites(modeId)] = p[Keys.FAVOURITES] ?: ""
        }
    }

    fun setDockSlot(slot: Int, action: DockAction) = edit { p ->
        val dock = SettingsCodec.decodeDock(p[Keys.DOCK]).toMutableList()
        if (slot in dock.indices) dock[slot] = action
        p[Keys.DOCK] = SettingsCodec.encodeDock(dock)
    }

    fun setClockFormat(format: ClockFormatPref) = edit { it[Keys.CLOCK] = format.name }
    fun setAccent(accent: AccentColor) = edit { it[Keys.ACCENT] = accent.name }
    fun setWeatherEnabled(enabled: Boolean) = edit { it[Keys.WEATHER_ENABLED] = enabled }
    fun setTemperatureUnit(unit: TemperatureUnit) = edit { it[Keys.TEMP_UNIT] = unit.name }
    fun useDeviceLocation() = edit { it[Keys.WEATHER_MODE] = WeatherMode.AUTO.name }
    fun useCity(place: Place) = edit {
        it[Keys.WEATHER_MODE] = WeatherMode.CITY.name
        it[Keys.WEATHER_CITY] = SettingsCodec.encodePlace(place)
    }

    /** Turning focus modes off also returns to Default; mode settings are kept. */
    fun setFocusEnabled(enabled: Boolean) = edit {
        it[Keys.FOCUS_ENABLED] = enabled
        if (!enabled) it[Keys.FOCUS_ACTIVE] = FocusSettings.DEFAULT_ID
    }

    fun setActiveFocus(id: Int) = edit { it[Keys.FOCUS_ACTIVE] = id }

    /** Like [setActiveFocus], but returns once it is saved (for alarm/boot receivers). */
    suspend fun setActiveFocusNow(id: Int) {
        store.edit { it[Keys.FOCUS_ACTIVE] = id }
    }

    /** The saved settings as of now (waits for the first read). */
    suspend fun current(): LauncherSettings = flow.first()

    fun updateFocusMode(id: Int, transform: (FocusMode) -> FocusMode) = edit { p ->
        val key = Keys.focusMode(id)
        p[key] = FocusCodec.encode(transform(FocusCodec.decode(id, p[key])))
    }

    private fun edit(block: (MutablePreferences) -> Unit) {
        scope.launch { store.edit { block(it) } }
    }
}

