package dev.andrei.alauncher.ui.settings

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.andrei.alauncher.container
import dev.andrei.alauncher.ui.theme.ALauncherTheme

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            val vm: SettingsViewModel = viewModel { SettingsViewModel(container.appRepository, container.settings, container.weather) }
            val state by vm.state.collectAsStateWithLifecycle()
            ALauncherTheme(accent = Color(state.settings.accent.argb)) {
                SettingsScreen(state = state, viewModel = vm, onBack = ::finish)
            }
        }
    }
}
