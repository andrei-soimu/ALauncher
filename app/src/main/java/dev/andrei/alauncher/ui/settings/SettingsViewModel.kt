package dev.andrei.alauncher.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.andrei.alauncher.data.apps.AppEntry
import dev.andrei.alauncher.data.apps.AppRepository
import dev.andrei.alauncher.data.dock.DockAction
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
)

class SettingsViewModel(
    apps: AppRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    val state: StateFlow<SettingsUiState> =
        combine(apps.apps, settings.settings.filterNotNull()) { all, s ->
            val byKey = all.associateBy { it.key }
            val favKeys = s.favourites.orEmpty()
            SettingsUiState(
                settings = s,
                favourites = favKeys.mapNotNull { byKey[it] },
                addable = all.filter { it.key !in favKeys },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun addFavourite(app: AppEntry) = settings.updateFavourites { FavouritesOps.add(it, app.key) }
    fun removeFavourite(app: AppEntry) = settings.updateFavourites { FavouritesOps.remove(it, app.key) }
    fun moveFavourite(app: AppEntry, delta: Int) = settings.updateFavourites { FavouritesOps.move(it, app.key, delta) }
    fun setDockSlot(slot: Int, action: DockAction) = settings.setDockSlot(slot, action)
    fun setClockFormat(format: ClockFormatPref) = settings.setClockFormat(format)
    fun setAccent(accent: AccentColor) = settings.setAccent(accent)
}
