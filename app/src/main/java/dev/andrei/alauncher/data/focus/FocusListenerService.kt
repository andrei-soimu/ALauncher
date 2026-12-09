package dev.andrei.alauncher.data.focus

import android.app.Notification
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import dev.andrei.alauncher.container

/**
 * Lets allowed apps through a focus mode: DND silences everything, then this re-alerts
 * notifications from the mode's allowed apps, and removes others if the mode says Hide.
 *
 * Shipped disabled; enabled only while the user has focus modes turned on. Notifications
 * are looked at as they arrive and never stored or sent anywhere.
 */
class FocusListenerService : NotificationListenerService() {

    private val alerter by lazy { FocusAlerter(this) }

    /** Keys we alerted for, so "only alert once" updates of them stay quiet. */
    private val alerted = HashSet<String>()
    private var lastAlertAt = 0L

    override fun onNotificationPosted(sbn: StatusBarNotification, rankingMap: RankingMap) {
        val mode = container.settings.settings.value?.focus?.active ?: return
        val ranking = Ranking().takeIf { rankingMap.getRanking(sbn.key, it) }
        val flags = sbn.notification.flags
        val posted = PostedNotification(
            packageName = sbn.packageName,
            ongoing = sbn.isOngoing || flags and Notification.FLAG_FOREGROUND_SERVICE != 0,
            category = sbn.notification.category,
            groupSummary = flags and Notification.FLAG_GROUP_SUMMARY != 0,
            silentUpdate = flags and Notification.FLAG_ONLY_ALERT_ONCE != 0 && sbn.key in alerted,
            importance = ranking?.importance ?: IMPORTANCE_UNKNOWN_AS_DEFAULT,
            passedDnd = ranking?.matchesInterruptionFilter() ?: false,
        )
        val action = FocusRules.decide(posted, mode, packageName)
        if (Log.isLoggable(TAG, Log.DEBUG)) Log.d(TAG, "${sbn.packageName}: $action")
        when (action) {
            FocusAction.ALERT -> {
                alerted += sbn.key
                // One sound for a burst (e.g. several messages arriving together).
                val now = SystemClock.elapsedRealtime()
                if (now - lastAlertAt > MIN_ALERT_GAP_MS) {
                    lastAlertAt = now
                    alerter.alert(ranking?.channel)
                }
            }
            FocusAction.HIDE -> cancelNotification(sbn.key)
            FocusAction.NONE -> Unit
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        alerted -= sbn.key
    }

    override fun onListenerDisconnected() {
        alerted.clear()
    }

    private companion object {
        const val TAG = "ALauncherFocus"
        const val MIN_ALERT_GAP_MS = 2_000L
        const val IMPORTANCE_UNKNOWN_AS_DEFAULT = 3
    }
}
