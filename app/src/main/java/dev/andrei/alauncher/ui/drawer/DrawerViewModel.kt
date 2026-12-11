package dev.andrei.alauncher.ui.drawer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.andrei.alauncher.data.apps.AppEntry
import dev.andrei.alauncher.data.apps.AppRepository
import dev.andrei.alauncher.data.apps.AppSections
import dev.andrei.alauncher.data.prefs.FavouritesOps
import dev.andrei.alauncher.data.prefs.LauncherSettings
import dev.andrei.alauncher.data.prefs.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** A row in the drawer list: either a letter heading or an app. */
sealed interface DrawerRow {
    val key: String
    data class Header(val letter: String) : DrawerRow { override val key = "header-$letter" }
    data class App(val entry: AppEntry) : DrawerRow { override val key = entry.key }
}

data class DrawerState(
    val rows: List<DrawerRow> = emptyList(),
    /** Letter -> index of its header in [rows]. Letters without apps are absent. */
    val headerIndex: Map<String, Int> = emptyMap(),
)

class DrawerViewModel(
    private val repository: AppRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    val favouriteKeys: StateFlow<Set<String>> = settings.settings
        .map { it?.shownFavourites.orEmpty().toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    /** Name of the focus mode whose own favourites Home shows; null while Default's list is shown. */
    val favouritesOwner: StateFlow<String?> = settings.settings
        .map { s -> s?.focus?.active?.takeIf { it.ownFavourites }?.name }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Returns false if favourites are already full. */
    fun toggleFavourite(app: AppEntry): Boolean {
        val keys = favouriteKeys.value
        if (app.key in keys) {
            settings.updateFavourites { FavouritesOps.remove(it, app.key) }
            return true
        }
        if (keys.size >= LauncherSettings.MAX_FAVOURITES) return false
        settings.updateFavourites { FavouritesOps.add(it, app.key) }
        return true
    }

    val state: StateFlow<DrawerState> = repository.apps
        .map { apps -> buildState(apps) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DrawerState())

    fun launch(app: AppEntry) = repository.launch(app)
    fun openAppInfo(app: AppEntry) = repository.openAppInfo(app)
    fun uninstall(app: AppEntry) = repository.uninstall(app)

    private fun buildState(apps: List<AppEntry>): DrawerState {
        val rows = mutableListOf<DrawerRow>()
        val index = mutableMapOf<String, Int>()
        AppSections.group(apps) { it.label }.forEach { (letter, entries) ->
            index[letter] = rows.size
            rows += DrawerRow.Header(letter)
            entries.forEach { rows += DrawerRow.App(it) }
        }
        return DrawerState(rows, index)
    }
}
