package dev.andrei.alauncher.data.apps

import java.text.Collator
import java.text.Normalizer
import java.util.Locale

/** Pure sorting / grouping logic for the drawer, kept Android-free so it is unit-testable. */
object AppSections {

    const val OTHER = "#"
    val ALPHABET: List<String> = listOf(OTHER) + ('A'..'Z').map { it.toString() }

    /** "Éclair" -> "E", "1Password" -> "#", "ß" -> "#". */
    fun sectionOf(label: String): String {
        val first = label.trimStart().firstOrNull() ?: return OTHER
        val base = Normalizer.normalize(first.toString(), Normalizer.Form.NFD)
            .firstOrNull()?.uppercaseChar() ?: return OTHER
        return if (base in 'A'..'Z') base.toString() else OTHER
    }

    fun <T> sort(items: List<T>, locale: Locale = Locale.getDefault(), label: (T) -> String): List<T> {
        val collator = Collator.getInstance(locale).apply { strength = Collator.PRIMARY }
        // "#" first, then A..Z; within a section, locale-aware order.
        return items.sortedWith(
            compareBy<T> { ALPHABET.indexOf(sectionOf(label(it))) }
                .thenComparator { a, b -> collator.compare(label(a).trim(), label(b).trim()) }
        )
    }

    /** Sections in display order, each with its sorted items. Empty sections are omitted. */
    fun <T> group(items: List<T>, locale: Locale = Locale.getDefault(), label: (T) -> String): List<Pair<String, List<T>>> =
        sort(items, locale, label)
            .groupBy { sectionOf(label(it)) }
            .toList()
}
