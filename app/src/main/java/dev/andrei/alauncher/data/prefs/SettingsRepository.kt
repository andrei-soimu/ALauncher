package dev.andrei.alauncher.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.andrei.alauncher.data.dock.DockAction
import dev.andrei.alauncher.data.weather.Place
import dev.andrei.alauncher.data.weather.TemperatureUnit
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
        val WEATHER_ENABLED = booleanPreferencesKey("weather_enabled")
        val WEATHER_MODE = stringPreferencesKey("weather_mode")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val TEMP_UNIT = stringPreferencesKey("temperature_unit")
    }

    private val flow: Flow<LauncherSettings> = store.data.map { p ->
        LauncherSettings(
            favourites = SettingsCodec.decodeList(p[Keys.FAVOURITES]),
            dock = SettingsCodec.decodeDock(p[Keys.DOCK]),
            clockFormat = SettingsCodec.decodeEnum(p[Keys.CLOCK], ClockFormatPref.SYSTEM),
            accent = SettingsCodec.decodeEnum(p[Keys.ACCENT], AccentColor.AMBER),
            weatherEnabled = p[Keys.WEATHER_ENABLED] ?: true,
            weatherMode = SettingsCodec.decodeEnum(p[Keys.WEATHER_MODE], WeatherMode.NONE),
            city = SettingsCodec.decodePlace(p[Keys.WEATHER_CITY]),
            temperatureUnit = SettingsCodec.decodeEnum(p[Keys.TEMP_UNIT], LauncherSettings.defaultUnit()),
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
    fun setWeatherEnabled(enabled: Boolean) = edit { it[Keys.WEATHER_ENABLED] = enabled }
    fun setTemperatureUnit(unit: TemperatureUnit) = edit { it[Keys.TEMP_UNIT] = unit.name }
    fun useDeviceLocation() = edit { it[Keys.WEATHER_MODE] = WeatherMode.AUTO.name }
    fun useCity(place: Place) = edit {
        it[Keys.WEATHER_MODE] = WeatherMode.CITY.name
        it[Keys.WEATHER_CITY] = SettingsCodec.encodePlace(place)
    }

    private fun edit(block: (MutablePreferences) -> Unit) {
        scope.launch { store.edit { block(it) } }
    }
}

