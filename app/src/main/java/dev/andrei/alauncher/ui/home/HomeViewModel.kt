package dev.andrei.alauncher.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.andrei.alauncher.data.apps.AppEntry
import dev.andrei.alauncher.data.apps.AppRepository
import dev.andrei.alauncher.data.prefs.FavouritesOps
import dev.andrei.alauncher.data.prefs.LauncherSettings
import dev.andrei.alauncher.data.prefs.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repository: AppRepository,
    private val settings: SettingsRepository,
    /** Packages to seed favourites with on first run. Evaluated lazily, once. */
    defaultPackages: () -> List<String>,
) : ViewModel() {

    init {
        viewModelScope.launch {
            val current = settings.settings.filterNotNull().first()
            if (current.favourites == null) {
                val apps = repository.apps.first { it.isNotEmpty() }
                val seeded = defaultPackages().mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg }?.key }
                settings.setFavourites(seeded.take(LauncherSettings.MAX_FAVOURITES))
            }
        }
    }

    /** Favourites that are actually installed, in the saved order. */
    val favourites: StateFlow<List<AppEntry>> =
        combine(repository.apps, settings.settings.filterNotNull()) { apps, s ->
            val byKey = apps.associateBy { it.key }
            s.shownFavourites.orEmpty().mapNotNull { byKey[it] }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun launch(app: AppEntry) = repository.launch(app)
    fun openAppInfo(app: AppEntry) = repository.openAppInfo(app)
    fun removeFavourite(app: AppEntry) = settings.updateFavourites { FavouritesOps.remove(it, app.key) }
}
