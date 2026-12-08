package dev.andrei.alauncher.ui.drawer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.andrei.alauncher.data.apps.AppEntry
import dev.andrei.alauncher.data.apps.AppRepository
import dev.andrei.alauncher.data.apps.AppSections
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

class DrawerViewModel(private val repository: AppRepository) : ViewModel() {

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
