package dev.andrei.alauncher.data.focus

import org.junit.Assert.assertEquals
import org.junit.Test

class FocusRulesTest {

    private val own = "dev.andrei.alauncher"
    private val silentMode = FocusMode(1, "Focus", allowedApps = setOf("org.signal"), others = OtherNotifications.SILENT)
    private val hideMode = silentMode.copy(others = OtherNotifications.HIDE)

    private fun post(
        pkg: String = "org.signal",
        ongoing: Boolean = false,
        category: String? = "msg",
        groupSummary: Boolean = false,
        silentUpdate: Boolean = false,
        importance: Int = 4,
        passedDnd: Boolean = false,
    ) = PostedNotification(pkg, ongoing, category, groupSummary, silentUpdate, importance, passedDnd)

    @Test
    fun `default mode leaves everything alone`() {
        assertEquals(FocusAction.NONE, FocusRules.decide(post(), null, own))
        assertEquals(FocusAction.NONE, FocusRules.decide(post(pkg = "com.spam"), null, own))
    }

    @Test
    fun `allowed app is re-alerted`() {
        assertEquals(FocusAction.ALERT, FocusRules.decide(post(), silentMode, own))
        assertEquals(FocusAction.ALERT, FocusRules.decide(post(), hideMode, own))
    }

    @Test
    fun `allowed app is not alerted when it wouldn't have made a sound`() {
        assertEquals(FocusAction.NONE, FocusRules.decide(post(importance = 2), silentMode, own))
        assertEquals(FocusAction.NONE, FocusRules.decide(post(groupSummary = true), silentMode, own))
        assertEquals(FocusAction.NONE, FocusRules.decide(post(silentUpdate = true), silentMode, own))
    }

    @Test
    fun `no double alert when DND already let it through`() {
        assertEquals(FocusAction.NONE, FocusRules.decide(post(passedDnd = true), silentMode, own))
    }

    @Test
    fun `other apps stay silent or are hidden`() {
        assertEquals(FocusAction.NONE, FocusRules.decide(post(pkg = "com.spam"), silentMode, own))
        assertEquals(FocusAction.HIDE, FocusRules.decide(post(pkg = "com.spam"), hideMode, own))
    }

    @Test
    fun `ongoing, calls, alarms, system and own notifications are never touched`() {
        listOf(
            post(pkg = "com.spotify", ongoing = true),
            post(pkg = "com.dialer", category = "call"),
            post(pkg = "com.clock", category = "alarm"),
            post(pkg = "com.maps", category = "navigation"),
            post(pkg = "com.android.systemui"),
            post(pkg = own),
        ).forEach { assertEquals(it.toString(), FocusAction.NONE, FocusRules.decide(it, hideMode, own)) }
    }
}
