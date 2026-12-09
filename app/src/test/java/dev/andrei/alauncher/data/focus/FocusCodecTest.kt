package dev.andrei.alauncher.data.focus

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class FocusCodecTest {

    @Test
    fun `mode round trips`() {
        val mode = FocusMode(
            id = 2,
            name = "Deep work",
            allowedApps = setOf("org.signal", "com.whatsapp"),
            calls = CallRule.CONTACTS,
            repeatCallers = false,
            others = OtherNotifications.HIDE,
        )
        assertEquals(mode, FocusCodec.decode(2, FocusCodec.encode(mode)))
    }

    @Test
    fun `empty app list round trips`() {
        val mode = FocusMode(1, "Focus")
        assertEquals(mode, FocusCodec.decode(1, FocusCodec.encode(mode)))
    }

    @Test
    fun `missing or damaged data falls back to defaults`() {
        assertEquals(FocusMode.default(1), FocusCodec.decode(1, null))
        assertEquals(FocusMode.default(2), FocusCodec.decode(2, ""))
        val damaged = FocusCodec.decode(1, "Work\tBOGUS\tx")
        assertEquals("Work", damaged.name)
        assertEquals(CallRule.STARRED, damaged.calls)
        assertEquals(true, damaged.repeatCallers)
        assertEquals(OtherNotifications.SILENT, damaged.others)
        assertEquals(emptySet<String>(), damaged.allowedApps)
    }

    @Test
    fun `names lose tabs and newlines and are capped`() {
        assertEquals("a b c", FocusCodec.cleanName("a\tb\nc"))
        assertEquals(FocusMode.MAX_NAME, FocusCodec.cleanName("x".repeat(50)).length)
        val mode = FocusMode(1, "Tab\there")
        assertEquals("Tab here", FocusCodec.decode(1, FocusCodec.encode(mode)).name)
    }

    @Test
    fun `focus is off by default and no mode is active while off`() {
        val defaults = FocusSettings()
        assertFalse(defaults.enabled)
        assertNull(defaults.active)
        assertNull(FocusSettings(enabled = false, activeId = 1).active)
        assertEquals(1, FocusSettings(enabled = true, activeId = 1).active?.id)
        assertNull(FocusSettings(enabled = true, activeId = FocusSettings.DEFAULT_ID).active)
    }
}
