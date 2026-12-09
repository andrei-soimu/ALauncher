package dev.andrei.alauncher.data.focus

import android.app.AutomaticZenRule
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.service.notification.NotificationListenerService
import androidx.core.app.NotificationManagerCompat
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import android.service.notification.Condition
import android.service.notification.ZenPolicy
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import dev.andrei.alauncher.MainActivity
import dev.andrei.alauncher.data.prefs.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Applies focus modes to the system as Do Not Disturb rules ([AutomaticZenRule], one per
 * custom mode) and keeps the launcher in step when DND is changed elsewhere.
 *
 * Nothing is created until the user opts in; opting out removes every rule we own.
 * Needs Android 10 (API 29) for per-rule [ZenPolicy]; older versions don't offer focus modes.
 */
class FocusController(context: Context, private val settings: SettingsRepository) {

    private val app = context.applicationContext
    private val nm = app.getSystemService(NotificationManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val lock = Mutex()

    /** The mode id we last put into effect; null until the first sync after process start. */
    private var applied: Int? = null

    fun hasAccess(): Boolean = isSupported && nm.isNotificationPolicyAccessGranted

    private val listener = ComponentName(app, FocusListenerService::class.java)

    /** Notification access, needed to let allowed apps' notifications through. */
    fun hasListenerAccess(): Boolean =
        isSupported && NotificationManagerCompat.getEnabledListenerPackages(app).contains(app.packageName)

    /** Straight to ALauncher's switch on Android 11+, otherwise the list of apps. */
    fun listenerSettingsIntent(): Intent =
        (if (Build.VERSION.SDK_INT >= 30) {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, listener.flattenToString())
        } else {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        })

    /** App info, where sideloaded apps on Android 13+ must "Allow restricted settings" first. */
    fun appInfoIntent(): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", app.packageName, null))

    /** The listener only exists for the system while focus modes are on. */
    private fun setListenerEnabled(enabled: Boolean) {
        val pm = app.packageManager
        val wanted = if (enabled) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        if (pm.getComponentEnabledSetting(listener) == wanted) return
        pm.setComponentEnabledSetting(listener, wanted, PackageManager.DONT_KILL_APP)
        if (enabled && hasListenerAccess()) NotificationListenerService.requestRebind(listener)
    }

    fun accessSettingsIntent(): Intent =
        Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)

    /** Starts applying settings changes and listening for outside DND changes. Call once. */
    fun start() {
        if (Build.VERSION.SDK_INT < 29) return
        scope.launch {
            settings.settings.filterNotNull().map { it.focus }.distinctUntilChanged().collect { sync(it) }
        }
        val filter = IntentFilter().apply {
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            addAction(NotificationManager.ACTION_NOTIFICATION_POLICY_ACCESS_GRANTED_CHANGED)
            if (Build.VERSION.SDK_INT >= 35) addAction(NotificationManager.ACTION_AUTOMATIC_ZEN_RULE_STATUS_CHANGED)
        }
        ContextCompat.registerReceiver(app, object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = refresh()
        }, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    /** Applies the saved settings now and returns when done (for alarm/boot receivers). */
    suspend fun syncNow() {
        if (Build.VERSION.SDK_INT < 29) return
        sync(settings.current().focus)
    }

    /** Re-checks the system (Home resumed, permission changed, DND changed elsewhere). */
    fun refresh() {
        if (Build.VERSION.SDK_INT < 29) return
        scope.launch {
            val focus = settings.settings.value?.focus ?: return@launch
            sync(focus, checkSystem = true)
        }
    }

    @RequiresApi(29)
    private suspend fun sync(focus: FocusSettings, checkSystem: Boolean = applied == null) = lock.withLock {
        setListenerEnabled(focus.enabled)
        if (!focus.enabled) {
            if (hasAccess()) ownRules().keys.forEach { runCatching { nm.removeAutomaticZenRule(it) } }
            applied = null
            return@withLock
        }
        if (!hasAccess()) {
            // Never granted, or revoked (Android then drops our rules): nothing can be on.
            if (focus.activeId != FocusSettings.DEFAULT_ID) settings.setActiveFocus(FocusSettings.DEFAULT_ID)
            applied = null
            return@withLock
        }
        val ids = ensureRules(focus.modes)
        // Fresh process: assume the saved mode is in effect, then let the system correct us
        // (e.g. DND turned off while the launcher wasn't running) rather than re-enable it.
        if (applied == null) applied = focus.activeId
        if (checkSystem && followSystem(focus)) return@withLock
        if (applied != focus.activeId) {
            focus.modes.forEach { mode ->
                ids[mode.id]?.let { setState(it, mode.id, on = mode.id == focus.activeId) }
            }
            applied = focus.activeId
        }
    }

    /**
     * Follows DND changes made outside the launcher (Quick Settings, system Modes).
     * Only when the saved mode is the one we applied, so a switch still in flight isn't undone.
     * Returns true if the saved mode was changed.
     */
    private fun followSystem(focus: FocusSettings): Boolean {
        if (applied != focus.activeId) return false
        val actual = if (Build.VERSION.SDK_INT >= 35) {
            // Exact per-rule state; also picks up a mode switched on from system settings.
            ownRules().entries.firstOrNull { nm.getAutomaticZenRuleState(it.key) == Condition.STATE_TRUE }
                ?.let { modeId(it.value.conditionId) } ?: FocusSettings.DEFAULT_ID
        } else if (nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL) {
            FocusSettings.DEFAULT_ID
        } else {
            focus.activeId
        }
        if (actual == focus.activeId) return false
        applied = actual
        settings.setActiveFocus(actual)
        return true
    }

    /** Creates or updates one rule per mode; returns mode id → rule id. */
    @RequiresApi(29)
    private fun ensureRules(modes: List<FocusMode>): Map<Int, String> {
        val existing = ownRules().entries.associate { modeId(it.value.conditionId) to it.key }
        return modes.associate { mode ->
            val rule = buildRule(mode)
            val id = existing[mode.id]
            mode.id to if (id != null) {
                nm.updateAutomaticZenRule(id, rule)
                id
            } else {
                nm.addAutomaticZenRule(rule)
            }
        }
    }

    @RequiresApi(29)
    private fun buildRule(mode: FocusMode): AutomaticZenRule {
        val owner = ComponentName(app, MainActivity::class.java)
        val policy = policyFor(mode)
        return if (Build.VERSION.SDK_INT >= 35) {
            AutomaticZenRule.Builder(mode.name, conditionId(mode.id))
                .setConfigurationActivity(owner)
                .setZenPolicy(policy)
                .setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                .setType(AutomaticZenRule.TYPE_OTHER)
                .setManualInvocationAllowed(true)
                .setTriggerDescription(
                    if (mode.schedule.isActive) FocusSchedule.describe(mode.schedule, DateFormat.is24HourFormat(app))
                    else "Switched from ALauncher",
                )
                .build()
        } else {
            AutomaticZenRule(
                mode.name, null, owner, conditionId(mode.id), policy,
                NotificationManager.INTERRUPTION_FILTER_PRIORITY, true,
            )
        }
    }

    @RequiresApi(29)
    private fun policyFor(mode: FocusMode): ZenPolicy {
        val calls = when (mode.calls) {
            CallRule.NOBODY -> ZenPolicy.PEOPLE_TYPE_NONE
            CallRule.STARRED -> ZenPolicy.PEOPLE_TYPE_STARRED
            CallRule.CONTACTS -> ZenPolicy.PEOPLE_TYPE_CONTACTS
            CallRule.EVERYONE -> ZenPolicy.PEOPLE_TYPE_ANYONE
        }
        return ZenPolicy.Builder()
            .allowCalls(calls)
            .allowRepeatCallers(mode.repeatCallers || mode.calls == CallRule.EVERYONE)
            // Allowed apps are re-alerted by the notification listener (step 3), not by DND.
            .allowMessages(ZenPolicy.PEOPLE_TYPE_NONE)
            .allowEvents(false)
            .allowReminders(false)
            .allowSystem(false)
            .allowAlarms(true)
            .allowMedia(true)
            // Silenced notifications stay visible in the shade and status bar.
            .showInNotificationList(true)
            .showStatusBarIcons(true)
            .showBadges(true)
            .showPeeking(false)
            .showFullScreenIntent(false)
            .showLights(false)
            .showInAmbientDisplay(false)
            .apply {
                if (Build.VERSION.SDK_INT >= 30) allowConversations(ZenPolicy.CONVERSATION_SENDERS_NONE)
                if (Build.VERSION.SDK_INT >= 35) allowPriorityChannels(false)
            }
            .build()
    }

    @RequiresApi(29)
    private fun setState(ruleId: String, modeId: Int, on: Boolean) {
        val state = if (on) Condition.STATE_TRUE else Condition.STATE_FALSE
        val summary = if (on) "On" else "Off"
        val condition = if (Build.VERSION.SDK_INT >= 35) {
            Condition(conditionId(modeId), summary, state, Condition.SOURCE_USER_ACTION)
        } else {
            Condition(conditionId(modeId), summary, state)
        }
        runCatching { nm.setAutomaticZenRuleState(ruleId, condition) }
    }

    /** Rules created by this app, keyed by rule id. */
    private fun ownRules(): Map<String, AutomaticZenRule> =
        runCatching { nm.automaticZenRules }.getOrDefault(emptyMap())
            .filterValues { modeId(it.conditionId) != null }

    private fun conditionId(modeId: Int): Uri =
        Uri.Builder().scheme(Condition.SCHEME).authority(app.packageName).appendPath("focus").appendPath(modeId.toString()).build()

    private fun modeId(uri: Uri?): Int? =
        uri?.takeIf { it.authority == app.packageName && it.pathSegments.firstOrNull() == "focus" }
            ?.lastPathSegment?.toIntOrNull()

    companion object {
        val isSupported: Boolean get() = Build.VERSION.SDK_INT >= 29
    }
}
