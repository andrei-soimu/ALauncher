package dev.andrei.alauncher.data.favourites

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/**
 * First-run favourites, picked from what the user actually has installed: the default
 * app for each category below, in this order. Replaced by user choice in milestone 5.
 */
object DefaultFavourites {

    private val CATEGORIES = listOf(
        Intent.CATEGORY_APP_MESSAGING,
        Intent.CATEGORY_APP_CALENDAR,
        Intent.CATEGORY_APP_MAPS,
        Intent.CATEGORY_APP_EMAIL,
        Intent.CATEGORY_APP_MUSIC,
        Intent.CATEGORY_APP_BROWSER,
    )

    /** Package names of the default apps, de-duplicated, in category order. */
    fun packages(context: Context): List<String> {
        val pm = context.packageManager
        return CATEGORIES.mapNotNull { category ->
            val intent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, category)
            pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
                ?.activityInfo?.packageName
                // "android" = the system chooser: no single default for this category.
                ?.takeIf { it != "android" }
        }.distinct()
    }
}
