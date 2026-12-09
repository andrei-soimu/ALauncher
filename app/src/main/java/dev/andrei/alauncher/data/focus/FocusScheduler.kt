package dev.andrei.alauncher.data.focus

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import dev.andrei.alauncher.container
import dev.andrei.alauncher.data.prefs.SettingsRepository
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Turns scheduled modes on and off. One alarm is kept for the nearest start or end across
 * all modes; when it fires, the mode that should be on now is applied and the next alarm set.
 *
 * Switching by hand is left alone until the next start or end ("manual wins until the next
 * boundary"). After a reboot or a clock/timezone change the scheduled state is re-applied.
 */
class FocusScheduler(
    context: Context,
    private val settings: SettingsRepository,
    private val controller: FocusController,
) {
    private val app = context.applicationContext
    private val alarms = app.getSystemService(AlarmManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Exact timing needs "Alarms & reminders" on Android 12+; without it Android may be late. */
    fun canScheduleExact(): Boolean = Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()

    /** Only offered when [canScheduleExact] is false, which needs Android 12+. */
    @SuppressLint("InlinedApi")
    fun exactAlarmSettingsIntent(): Intent =
        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.fromParts("package", app.packageName, null))

    /**
     * Keeps the alarm in step with the settings. A change to the schedules (or turning focus
     * modes on) counts as a boundary, so the scheduled state is applied then; the first value
     * after the process starts only re-arms the alarm, so a manual choice isn't overridden.
     */
    fun start() {
        if (!FocusController.isSupported) return
        scope.launch {
            var first = true
            settings.settings.filterNotNull()
                .map { s -> s.focus.enabled to s.focus.modes.map { it.id to it.schedule } }
                .distinctUntilChanged()
                .collect {
                    if (first) {
                        first = false
                        reschedule()
                    } else {
                        applyAndReschedule(afterEdit = true)
                    }
                }
        }
    }

    /**
     * Applies the mode that should be on now, then arms the next alarm. After a schedule edit
     * ([afterEdit]) a mode switched on by hand is kept unless it's a scheduled mode that is
     * now outside its own times.
     */
    suspend fun applyAndReschedule(afterEdit: Boolean = false) {
        val focus = settings.current().focus
        if (focus.enabled && controller.hasAccess()) {
            val now = ZonedDateTime.now()
            val scheduled = FocusSchedule.activeAt(focus.modes, now)?.modeId
            val current = focus.modes.firstOrNull { it.id == focus.activeId }
            val target = when {
                scheduled != null -> scheduled
                !afterEdit -> FocusSettings.DEFAULT_ID
                current != null && current.schedule.isActive -> FocusSettings.DEFAULT_ID
                else -> focus.activeId
            }
            debug("apply: mode $target (was ${focus.activeId})")
            if (target != focus.activeId) {
                settings.setActiveFocusNow(target)
                controller.syncNow()
            }
        }
        reschedule()
    }

    /** Arms (or cancels) the alarm for the next start or end. */
    suspend fun reschedule() {
        val focus = settings.current().focus
        val intent = alarmIntent()
        alarms.cancel(intent)
        if (!focus.enabled) return
        val next = FocusSchedule.nextBoundary(focus.modes, ZonedDateTime.now()) ?: return
        val at = next.toInstant().toEpochMilli()
        if (canScheduleExact()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        } else {
            // Plain inexact alarms may get an hour-long window; 10 minutes is the narrowest
            // Android allows without the exact-alarm permission.
            alarms.setWindow(AlarmManager.RTC_WAKEUP, at, INEXACT_WINDOW_MS, intent)
        }
        debug("next alarm $next (exact=${canScheduleExact()})")
    }

    private fun alarmIntent(): PendingIntent = PendingIntent.getBroadcast(
        app, 0,
        Intent(app, FocusScheduleReceiver::class.java).setAction(ACTION_BOUNDARY),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun debug(msg: String) {
        if (Log.isLoggable(TAG, Log.DEBUG)) Log.d(TAG, msg)
    }

    companion object {
        const val ACTION_BOUNDARY = "dev.andrei.alauncher.action.FOCUS_SCHEDULE"
        private const val TAG = "ALauncherFocus"
        private const val INEXACT_WINDOW_MS = 10 * 60 * 1000L
    }
}

/** The schedule alarm, plus the system events after which the schedule must be re-applied. */
class FocusScheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!FocusController.isSupported) return
        val scheduler = context.container.focusScheduler
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                when (intent.action) {
                    // Permission changes only affect how precisely the alarm is set.
                    AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> scheduler.reschedule()
                    else -> scheduler.applyAndReschedule()
                }
            } finally {
                pending.finish()
            }
        }
    }
}
