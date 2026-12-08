package dev.andrei.alauncher.data.apps

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class AppSectionsTest {

    @Test
    fun `section of plain letters is uppercase`() {
        assertEquals("C", AppSections.sectionOf("calendar"))
        assertEquals("M", AppSections.sectionOf("Maps"))
    }

    @Test
    fun `accented first letters fold to base letter`() {
        assertEquals("E", AppSections.sectionOf("Éclair"))
        assertEquals("S", AppSections.sectionOf("Știri"))
    }

    @Test
    fun `digits symbols and non-latin go to other`() {
        assertEquals("#", AppSections.sectionOf("1Password"))
        assertEquals("#", AppSections.sectionOf("@Home"))
        assertEquals("#", AppSections.sectionOf("Телеграм"))
        assertEquals("#", AppSections.sectionOf(""))
        assertEquals("#", AppSections.sectionOf("   "))
    }

    @Test
    fun `leading whitespace is ignored`() {
        assertEquals("N", AppSections.sectionOf("  Notes"))
    }

    @Test
    fun `sort puts other first then alphabetical case-insensitively`() {
        val sorted = AppSections.sort(
            listOf("maps", "Camera", "1Password", "calculator", "Éclair", "Zoom", "Bank"),
            Locale.ENGLISH,
        ) { it }
        assertEquals(listOf("1Password", "Bank", "calculator", "Camera", "Éclair", "maps", "Zoom"), sorted)
    }

    @Test
    fun `group returns only non-empty sections in order`() {
        val groups = AppSections.group(listOf("Maps", "Mail", "2048", "Camera"), Locale.ENGLISH) { it }
        assertEquals(listOf("#", "C", "M"), groups.map { it.first })
        assertEquals(listOf("Mail", "Maps"), groups.last().second)
    }

    @Test
    fun `alphabet has hash plus 26 letters`() {
        assertEquals(27, AppSections.ALPHABET.size)
        assertEquals("#", AppSections.ALPHABET.first())
        assertEquals("Z", AppSections.ALPHABET.last())
    }
}
