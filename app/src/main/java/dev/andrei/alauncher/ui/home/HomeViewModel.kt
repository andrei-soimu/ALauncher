package dev.andrei.alauncher.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.andrei.alauncher.data.apps.AppEntry
import dev.andrei.alauncher.data.apps.AppRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class HomeViewModel(
    private val repository: AppRepository,
    private val favouritePackages: List<String>,
) : ViewModel() {

    /** Favourites that are actually installed, in the chosen order. */
    val favourites: StateFlow<List<AppEntry>> = repository.apps
        .map { apps ->
            favouritePackages.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun launch(app: AppEntry) = repository.launch(app)
    fun openAppInfo(app: AppEntry) = repository.openAppInfo(app)
}
