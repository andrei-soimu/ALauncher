package dev.andrei.alauncher.data.apps

import android.content.ComponentName
import android.os.UserHandle

/** One launchable activity, as shown in the drawer. */
data class AppEntry(
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
) {
    /** Stable id, unique across work/personal profiles. */
    val key: String = "${component.flattenToShortString()}#${user.hashCode()}"
    val packageName: String get() = component.packageName
}
