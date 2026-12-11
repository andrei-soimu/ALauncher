package dev.andrei.alauncher.data.prefs

import dev.andrei.alauncher.data.focus.FocusMode
import dev.andrei.alauncher.data.focus.FocusSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class ShownFavouritesTest {

    private val default = listOf("mail", "maps")
    private val work = FocusMode(1, "Work", ownFavourites = true, favourites = listOf("slack", "calendar"))
    private val sleep = FocusMode(2, "Sleep", favourites = listOf("podcasts"))

    private fun settings(enabled: Boolean = true, active: Int = FocusSettings.DEFAULT_ID) =
        LauncherSettings(favourites = default, focus = FocusSettings(enabled, active, listOf(work, sleep)))

    @Test
    fun `no mode on shows Default`() {
        val s = settings(active = FocusSettings.DEFAULT_ID)
        assertEquals(FocusSettings.DEFAULT_ID, s.shownFavouritesId)
        assertEquals(default, s.shownFavourites)
    }

    @Test
    fun `mode with own list shows that list`() {
        val s = settings(active = 1)
        assertEquals(1, s.shownFavouritesId)
        assertEquals(listOf("slack", "calendar"), s.shownFavourites)
    }

    @Test
    fun `mode using Default keeps Default even if it saved a list before`() {
        val s = settings(active = 2)
        assertEquals(FocusSettings.DEFAULT_ID, s.shownFavouritesId)
        assertEquals(default, s.shownFavourites)
    }

    @Test
    fun `focus modes turned off show Default`() {
        val s = settings(enabled = false, active = 1)
        assertEquals(FocusSettings.DEFAULT_ID, s.shownFavouritesId)
        assertEquals(default, s.shownFavourites)
    }

    @Test
    fun `own list that is empty stays empty rather than falling back`() {
        val s = LauncherSettings(
            favourites = default,
            focus = FocusSettings(true, 1, listOf(work.copy(favourites = null))),
        )
        assertEquals(emptyList<String>(), s.shownFavourites)
    }

    @Test
    fun `favouritesOf picks the right list`() {
        val s = settings()
        assertEquals(default, s.favouritesOf(FocusSettings.DEFAULT_ID))
        assertEquals(listOf("podcasts"), s.favouritesOf(2))
        assertEquals(emptyList<String>(), s.favouritesOf(9))
    }
}
