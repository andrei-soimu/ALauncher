package dev.andrei.alauncher

import android.app.Application
import android.content.Context
import dev.andrei.alauncher.data.apps.AppRepository
import dev.andrei.alauncher.data.focus.FocusController
import dev.andrei.alauncher.data.focus.FocusScheduler
import dev.andrei.alauncher.data.prefs.SettingsRepository
import dev.andrei.alauncher.data.torch.TorchController
import dev.andrei.alauncher.data.weather.WeatherRepository

/** Manual dependency container; one per process. */
class AppContainer(context: Context) {
    val appRepository = AppRepository(context.applicationContext)
    val torch = TorchController(context.applicationContext)
    val settings = SettingsRepository(context.applicationContext)
    val weather = WeatherRepository(context.applicationContext)
    val focus = FocusController(context.applicationContext, settings)
    val focusScheduler = FocusScheduler(context.applicationContext, settings, focus)
}

class LauncherApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.focus.start()
        container.focusScheduler.start()
    }
}

val Context.container: AppContainer
    get() = (applicationContext as LauncherApplication).container
