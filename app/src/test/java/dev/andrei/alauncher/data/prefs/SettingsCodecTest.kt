package dev.andrei.alauncher.data.prefs

import dev.andrei.alauncher.data.dock.DockAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsCodecTest {

    @Test
    fun `list round trips and keeps order`() {
        val keys = listOf("b/.B|0", "a/.A|0", "c/.C|10")
        assertEquals(keys, SettingsCodec.decodeList(SettingsCodec.encodeList(keys)))
    }

    @Test
    fun `missing list is null but empty list is empty`() {
        assertNull(SettingsCodec.decodeList(null))
        assertEquals(emptyList<String>(), SettingsCodec.decodeList(""))
    }

    @Test
    fun `dock defaults when missing and pads or trims to three`() {
        assertEquals(DockAction.DEFAULT, SettingsCodec.decodeDock(null))
        assertEquals(listOf(DockAction.MAPS, DockAction.NONE, DockAction.NONE), SettingsCodec.decodeDock("MAPS"))
        assertEquals(
            listOf(DockAction.PHONE, DockAction.CAMERA, DockAction.TORCH),
            SettingsCodec.decodeDock("PHONE,CAMERA,TORCH,MAPS"),
        )
    }

    @Test
    fun `unknown dock action becomes none`() {
        assertEquals(listOf(DockAction.PHONE, DockAction.NONE, DockAction.CAMERA), SettingsCodec.decodeDock("PHONE,ROCKET,CAMERA"))
    }

    @Test
    fun `enum decode falls back to default`() {
        assertEquals(AccentColor.BLUE, SettingsCodec.decodeEnum("BLUE", AccentColor.AMBER))
        assertEquals(AccentColor.AMBER, SettingsCodec.decodeEnum("PURPLE", AccentColor.AMBER))
        assertEquals(ClockFormatPref.SYSTEM, SettingsCodec.decodeEnum(null, ClockFormatPref.SYSTEM))
    }
}

class FavouritesOpsTest {

    private val list = listOf("a", "b", "c")

    @Test
    fun `add appends and ignores duplicates`() {
        assertEquals(listOf("a", "b", "c", "d"), FavouritesOps.add(list, "d"))
        assertEquals(list, FavouritesOps.add(list, "b"))
    }

    @Test
    fun `add respects the maximum`() {
        assertEquals(list, FavouritesOps.add(list, "d", max = 3))
    }

    @Test
    fun `remove drops the key`() {
        assertEquals(listOf("a", "c"), FavouritesOps.remove(list, "b"))
        assertEquals(list, FavouritesOps.remove(list, "z"))
    }

    @Test
    fun `move up and down within bounds`() {
        assertEquals(listOf("b", "a", "c"), FavouritesOps.move(list, "b", -1))
        assertEquals(listOf("a", "c", "b"), FavouritesOps.move(list, "b", +1))
        assertEquals(list, FavouritesOps.move(list, "a", -1))
        assertEquals(list, FavouritesOps.move(list, "c", +1))
        assertEquals(list, FavouritesOps.move(list, "z", +1))
    }
}
