package dev.andrei.alauncher

import android.app.Application
import android.content.Context
import dev.andrei.alauncher.data.apps.AppRepository
import dev.andrei.alauncher.data.prefs.SettingsRepository
import dev.andrei.alauncher.data.torch.TorchController
import dev.andrei.alauncher.data.weather.WeatherRepository

/** Manual dependency container; one per process. */
class AppContainer(context: Context) {
    val appRepository = AppRepository(context.applicationContext)
    val torch = TorchController(context.applicationContext)
    val settings = SettingsRepository(context.applicationContext)
    val weather = WeatherRepository(context.applicationContext)
}

class LauncherApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

val Context.container: AppContainer
    get() = (applicationContext as LauncherApplication).container
