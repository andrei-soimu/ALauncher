package dev.andrei.alauncher

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.provider.MediaStore

/** Fire-and-forget intents for system apps; silently ignored if nothing handles them. */
object SystemIntents {

    fun openAlarms(context: Context) = start(context, Intent(AlarmClock.ACTION_SHOW_ALARMS))

    fun openCalendar(context: Context) = start(
        context,
        Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR),
    )

    fun openDialer(context: Context) = start(context, Intent(Intent.ACTION_DIAL))

    fun openCamera(context: Context) = start(context, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))

    private fun start(context: Context, intent: Intent) {
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}
