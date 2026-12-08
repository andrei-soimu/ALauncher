package dev.andrei.alauncher.data.weather

import android.content.Context
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.andrei.alauncher.data.prefs.LauncherSettings
import dev.andrei.alauncher.data.prefs.SettingsCodec
import dev.andrei.alauncher.data.prefs.WeatherMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private val Context.weatherCache by preferencesDataStore(name = "weather_cache")

enum class WeatherStatus { OK, LOADING, NEEDS_SETUP, NEEDS_PERMISSION, NO_LOCATION, ERROR }

/** What Home shows: the last good reading (may be stale) plus what's happening now. */
data class WeatherUi(val weather: Weather? = null, val status: WeatherStatus = WeatherStatus.NEEDS_SETUP)

/**
 * Fetches current weather from Open-Meteo for the configured source, caches the last good
 * reading on disk (so Home shows it instantly after a restart), and refreshes at most every
 * [MAX_AGE_MS] unless forced. Refreshes are triggered by Home resuming — a launcher is in
 * front often enough that no background job is needed.
 */
class WeatherRepository(context: Context) {

    private val store = context.applicationContext.weatherCache
    private val location = DeviceLocation(context.applicationContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutex = Mutex()

    private val _state = MutableStateFlow(WeatherUi())
    val state: StateFlow<WeatherUi> = _state.asStateFlow()

    private var cachedSourceKey: String? = null

    private object Keys {
        val TEMP = doublePreferencesKey("temp_c")
        val CONDITION = stringPreferencesKey("condition")
        val PLACE = stringPreferencesKey("place")
        val FETCHED = longPreferencesKey("fetched_at")
        val SOURCE = stringPreferencesKey("source")
    }

    init {
        // Load the cached reading before any refresh runs (same mutex), so Home shows it at once.
        scope.launch { mutex.withLock { loadCache() } }
    }

    private suspend fun loadCache() {
        val p = store.data.first()
        val temp = p[Keys.TEMP] ?: return
        cachedSourceKey = p[Keys.SOURCE]
        val cached = Weather(
            temperatureC = temp,
            condition = SettingsCodec.decodeEnum(p[Keys.CONDITION], WeatherCondition.CLOUDY),
            placeName = p[Keys.PLACE].orEmpty(),
            fetchedAtMillis = p[Keys.FETCHED] ?: 0L,
        )
        if (_state.value.weather == null) _state.value = WeatherUi(cached, WeatherStatus.OK)
    }

    fun hasLocationPermission(): Boolean = location.hasPermission()

    fun refresh(settings: LauncherSettings, force: Boolean = false) {
        if (!settings.weatherEnabled) return
        scope.launch { mutex.withLock { doRefresh(settings, force) } }
    }

    private suspend fun doRefresh(settings: LauncherSettings, force: Boolean) {
        val sourceKey = settings.weatherSourceKey
        // Different place than the cached reading: don't show the old one.
        val current = _state.value.weather?.takeIf { cachedSourceKey == sourceKey }

        when {
            settings.weatherMode == WeatherMode.NONE || sourceKey == "none" -> {
                _state.value = WeatherUi(null, WeatherStatus.NEEDS_SETUP); return
            }
            settings.weatherMode == WeatherMode.AUTO && !location.hasPermission() -> {
                _state.value = WeatherUi(current, WeatherStatus.NEEDS_PERMISSION); return
            }
        }

        val fresh = current != null && System.currentTimeMillis() - current.fetchedAtMillis < MAX_AGE_MS
        if (fresh && !force) {
            _state.value = WeatherUi(current, WeatherStatus.OK); return
        }

        _state.value = WeatherUi(current, WeatherStatus.LOADING)
        val place = when (settings.weatherMode) {
            WeatherMode.CITY -> settings.city
            else -> location.currentPlace()
        }
        if (place == null) {
            _state.value = WeatherUi(current, WeatherStatus.NO_LOCATION); return
        }

        val result = runCatching {
            withContext(Dispatchers.IO) { OpenMeteo.parseCurrent(OpenMeteo.get(OpenMeteo.forecastUrl(place.latitude, place.longitude))) }
        }
        result.onSuccess { (tempC, condition) ->
            val weather = Weather(tempC, condition, place.name, System.currentTimeMillis())
            cachedSourceKey = sourceKey
            _state.value = WeatherUi(weather, WeatherStatus.OK)
            store.edit {
                it[Keys.TEMP] = tempC
                it[Keys.CONDITION] = condition.name
                it[Keys.PLACE] = place.name
                it[Keys.FETCHED] = weather.fetchedAtMillis
                it[Keys.SOURCE] = sourceKey
            }
        }.onFailure {
            _state.value = WeatherUi(current, WeatherStatus.ERROR)
        }
    }

    /** City search for the settings screen. Throws on network errors. */
    suspend fun searchCities(query: String): List<Place> = withContext(Dispatchers.IO) {
        if (query.isBlank()) emptyList() else OpenMeteo.parseSearch(OpenMeteo.get(OpenMeteo.searchUrl(query)))
    }

    companion object {
        const val MAX_AGE_MS = 30 * 60 * 1000L
    }
}
