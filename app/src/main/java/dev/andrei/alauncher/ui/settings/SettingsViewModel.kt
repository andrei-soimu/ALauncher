package dev.andrei.alauncher.ui.settings

import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import dev.andrei.alauncher.data.weather.WeatherRepository
import dev.andrei.alauncher.data.weather.TemperatureUnit
import dev.andrei.alauncher.data.weather.Place
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.andrei.alauncher.data.apps.AppEntry
import dev.andrei.alauncher.data.apps.AppRepository
import dev.andrei.alauncher.data.dock.DockAction
import dev.andrei.alauncher.data.focus.FocusController
import dev.andrei.alauncher.data.focus.FocusSettings
import dev.andrei.alauncher.data.focus.FocusScheduler
import dev.andrei.alauncher.data.focus.FocusMode
import dev.andrei.alauncher.data.prefs.AccentColor
import dev.andrei.alauncher.data.prefs.ClockFormatPref
import dev.andrei.alauncher.data.prefs.FavouritesOps
import dev.andrei.alauncher.data.prefs.LauncherSettings
import dev.andrei.alauncher.data.prefs.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn

data class SettingsUiState(
    val settings: LauncherSettings = LauncherSettings(),
    /** Saved favourites that are installed, in order. */
    val favourites: List<AppEntry> = emptyList(),
    /** Apps that could still be added as favourites. */
    val addable: List<AppEntry> = emptyList(),
    /** One entry per package, for the focus-mode app picker. */
    val packages: List<AppEntry> = emptyList(),
    /** Every launchable app, for picking a focus mode's favourites. */
    val apps: List<AppEntry> = emptyList(),
)

data class CitySearchState(
    val query: String = "",
    val results: List<Place> = emptyList(),
    val searching: Boolean = false,
    val message: String? = null,
)

class SettingsViewModel(
    apps: AppRepository,
    private val settings: SettingsRepository,
    private val weather: WeatherRepository,
    private val focus: FocusController,
    private val scheduler: FocusScheduler,
) : ViewModel() {

    fun canScheduleExact() = scheduler.canScheduleExact()
    fun exactAlarmIntent() = scheduler.exactAlarmSettingsIntent()

    fun hasFocusAccess() = focus.hasAccess()
    fun focusAccessIntent() = focus.accessSettingsIntent()
    fun refreshFocus() = focus.refresh()
    fun hasListenerAccess() = focus.hasListenerAccess()
    fun listenerAccessIntent() = focus.listenerSettingsIntent()
    fun appInfoIntent() = focus.appInfoIntent()


    private val _search = MutableStateFlow(CitySearchState())
    val search: StateFlow<CitySearchState> = _search.asStateFlow()

    fun hasLocationPermission() = weather.hasLocationPermission()

    fun setQuery(query: String) = _search.update { it.copy(query = query) }

    fun searchCity() {
        val query = _search.value.query
        if (query.isBlank()) return
        _search.update { it.copy(searching = true, message = null) }
        viewModelScope.launch {
            val result = runCatching { weather.searchCities(query) }
            _search.update {
                it.copy(
                    searching = false,
                    results = result.getOrDefault(emptyList()),
                    message = when {
                        result.isFailure -> "Couldn't search — check your connection"
                        result.getOrNull().isNullOrEmpty() -> "No places found for \"$query\""
                        else -> null
                    },
                )
            }
        }
    }

    fun pickCity(place: Place) {
        settings.useCity(place)
        _search.value = CitySearchState()
    }

    fun useDeviceLocation() = settings.useDeviceLocation()
    fun setWeatherEnabled(enabled: Boolean) = settings.setWeatherEnabled(enabled)
    fun setTemperatureUnit(unit: TemperatureUnit) = settings.setTemperatureUnit(unit)

    val state: StateFlow<SettingsUiState> =
        combine(apps.apps, settings.settings.filterNotNull()) { all, s ->
            val byKey = all.associateBy { it.key }
            val favKeys = s.favourites.orEmpty()
            SettingsUiState(
                settings = s,
                favourites = favKeys.mapNotNull { byKey[it] },
                addable = all.filter { it.key !in favKeys },
                packages = all.distinctBy { it.packageName },
                apps = all,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    // listId: FocusSettings.DEFAULT_ID for the Default list (Settings › Favourites), else a mode id.
    fun addFavourite(app: AppEntry, listId: Int = FocusSettings.DEFAULT_ID) =
        settings.updateFavourites(listId) { FavouritesOps.add(it, app.key) }
    fun removeFavourite(app: AppEntry, listId: Int = FocusSettings.DEFAULT_ID) =
        settings.updateFavourites(listId) { FavouritesOps.remove(it, app.key) }
    fun moveFavourite(app: AppEntry, delta: Int, listId: Int = FocusSettings.DEFAULT_ID) =
        settings.updateFavourites(listId) { FavouritesOps.move(it, app.key, delta) }
    fun setOwnFavourites(modeId: Int, own: Boolean) = settings.setOwnFavourites(modeId, own)
    fun setDockSlot(slot: Int, action: DockAction) = settings.setDockSlot(slot, action)
    fun setClockFormat(format: ClockFormatPref) = settings.setClockFormat(format)
    fun setAccent(accent: AccentColor) = settings.setAccent(accent)
    fun setFocusEnabled(enabled: Boolean) = settings.setFocusEnabled(enabled)
    fun updateFocusMode(id: Int, transform: (FocusMode) -> FocusMode) = settings.updateFocusMode(id, transform)
}
