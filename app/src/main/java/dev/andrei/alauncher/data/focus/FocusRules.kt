package dev.andrei.alauncher.data.focus

/** What the listener needs to know about a posted notification (Android-free, for tests). */
data class PostedNotification(
    val packageName: String,
    /** Ongoing or foreground-service: music, navigation, downloads, calls in progress. */
    val ongoing: Boolean,
    val category: String?,
    val groupSummary: Boolean,
    /** A repost of a notification we already alerted for, flagged "only alert once". */
    val silentUpdate: Boolean,
    /** The channel's importance (NotificationManager.IMPORTANCE_*). */
    val importance: Int,
    /** True if Do Not Disturb let it through anyway (it already made its sound). */
    val passedDnd: Boolean,
)

enum class FocusAction {
    /** Leave it alone: Default mode, ongoing, system, or already silenced by DND (Keep silently). */
    NONE,
    /** An allowed app: play the sound / vibration DND suppressed. */
    ALERT,
    /** Not allowed and the mode says Hide: remove it. */
    HIDE,
}

object FocusRules {

    /** NotificationManager.IMPORTANCE_DEFAULT: the lowest importance that makes a sound. */
    private const val IMPORTANCE_SOUND = 3

    /** Categories that are never touched: DND rules or the system already handle them. */
    private val PASS_THROUGH_CATEGORIES = setOf(
        "call", "alarm", "navigation", "transport", "stopwatch", "progress", "service", "sys", "err",
    )

    private val SYSTEM_PACKAGES = setOf(
        "android", "com.android.systemui", "com.android.phone", "com.android.server.telecom",
    )

    fun decide(n: PostedNotification, mode: FocusMode?, ownPackage: String): FocusAction {
        if (mode == null) return FocusAction.NONE
        if (n.ongoing || n.packageName == ownPackage || n.packageName in SYSTEM_PACKAGES) return FocusAction.NONE
        if (n.category in PASS_THROUGH_CATEGORIES) return FocusAction.NONE

        if (n.packageName in mode.allowedApps) {
            val wouldSound = n.importance >= IMPORTANCE_SOUND && !n.groupSummary && !n.silentUpdate
            return if (wouldSound && !n.passedDnd) FocusAction.ALERT else FocusAction.NONE
        }
        return when (mode.others) {
            OtherNotifications.SILENT -> FocusAction.NONE
            OtherNotifications.HIDE -> FocusAction.HIDE
        }
    }
}
