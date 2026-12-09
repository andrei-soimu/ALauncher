package dev.andrei.alauncher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.andrei.alauncher.data.prefs.AccentColor
import dev.andrei.alauncher.ui.pager.LauncherPager
import dev.andrei.alauncher.ui.theme.ALauncherTheme
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

class MainActivity : ComponentActivity() {

    // Conflated channel: a Home press that arrives before Compose is collecting is kept, not lost.
    private val homePressed = Channel<Unit>(Channel.CONFLATED)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            val settings by container.settings.settings.collectAsStateWithLifecycle()
            ALauncherTheme(accent = Color(settings?.accent?.argb ?: AccentColor.AMBER.argb)) {
                // Settings load in a few ms; render nothing (black window) until then so
                // Home never flashes defaults.
                settings?.let { LauncherPager(it, homePressed.receiveAsFlow()) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Catch DND changes made while we weren't listening (e.g. permission revoked).
        container.focus.refresh()
    }

    /** singleTask: pressing Home while we are in front delivers a new HOME intent here. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) homePressed.trySend(Unit)
    }
}
