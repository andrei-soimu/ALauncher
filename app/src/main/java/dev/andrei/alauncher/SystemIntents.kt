package dev.andrei.alauncher

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import dev.andrei.alauncher.data.dock.DockAction

/** Fire-and-forget intents for system apps; silently ignored if nothing handles them. */
object SystemIntents {

    fun openAlarms(context: Context) = start(context, Intent(AlarmClock.ACTION_SHOW_ALARMS))
    fun openCalendar(context: Context) = start(context, category(Intent.CATEGORY_APP_CALENDAR))
    fun openDialer(context: Context) = start(context, Intent(Intent.ACTION_DIAL))
    fun openCamera(context: Context) = start(context, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))

    /** Opens the target of a dock action. TORCH and NONE are handled by the caller. */
    fun open(context: Context, action: DockAction) {
        when (action) {
            DockAction.PHONE -> openDialer(context)
            DockAction.CAMERA -> openCamera(context)
            DockAction.MESSAGES -> start(context, category(Intent.CATEGORY_APP_MESSAGING))
            DockAction.BROWSER -> start(context, category(Intent.CATEGORY_APP_BROWSER))
            DockAction.ALARMS -> openAlarms(context)
            DockAction.CALENDAR -> openCalendar(context)
            DockAction.MAPS -> start(context, category(Intent.CATEGORY_APP_MAPS))
            DockAction.SETTINGS -> start(context, Intent(Settings.ACTION_SETTINGS))
            DockAction.TORCH, DockAction.NONE -> Unit
        }
    }

    private fun category(category: String) = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, category)

    private fun start(context: Context, intent: Intent) {
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}
