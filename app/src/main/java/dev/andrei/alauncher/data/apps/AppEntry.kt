package dev.andrei.alauncher.data.apps

import android.content.ComponentName
import android.os.UserHandle

/** One launchable activity, as shown in the drawer. */
data class AppEntry(
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
    /** UserManager serial number of [user]; stable across reboots, unlike the handle. */
    val userSerial: Long,
) {
    /** Stable id, unique across work/personal profiles. Persisted for favourites. */
    val key: String = "${component.flattenToString()}|$userSerial"
    val packageName: String get() = component.packageName
}
