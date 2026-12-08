package dev.andrei.alauncher.ui.home

import androidx.compose.ui.graphics.vector.ImageVector
import dev.andrei.alauncher.data.dock.DockAction
import dev.andrei.alauncher.ui.theme.strokeIcon

/**
 * Thin-stroke 24×24 icons for the dock, matching the design (outline style, 1.6 stroke).
 * Path data adapted from Feather Icons (MIT).
 */
object DockIcons {

    fun of(action: DockAction): ImageVector? = when (action) {
        DockAction.PHONE -> Phone
        DockAction.TORCH -> Torch
        DockAction.CAMERA -> Camera
        DockAction.MESSAGES -> Messages
        DockAction.BROWSER -> Browser
        DockAction.ALARMS -> Alarms
        DockAction.CALENDAR -> Calendar
        DockAction.MAPS -> Maps
        DockAction.SETTINGS -> Settings
        DockAction.NONE -> null
    }

    private val Phone = stroke(
        "Phone",
        "M22 16.9v3a2 2 0 0 1-2.2 2 19.8 19.8 0 0 1-8.6-3.1 19.5 19.5 0 0 1-6-6A19.8 19.8 0 0 1 2.1 4.2 2 2 0 0 1 4.1 2h3a2 2 0 0 1 2 1.7c.1 1 .4 1.9.7 2.8a2 2 0 0 1-.5 2.1L8 9.9a16 16 0 0 0 6 6l1.3-1.3a2 2 0 0 1 2.1-.4c.9.3 1.8.6 2.8.7a2 2 0 0 1 1.7 2z",
    )
    private val Torch = stroke("Torch", "M8 2h8v4l-2 4v12h-4V10L8 6z", "M8 6h8M12 13v2")
    private val Camera = stroke(
        "Camera",
        "M23 19a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h4l2-3h6l2 3h4a2 2 0 0 1 2 2z",
        "M16 13a4 4 0 1 1-8 0 4 4 0 0 1 8 0z",
    )
    private val Messages = stroke("Messages", "M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z")
    private val Browser = stroke(
        "Browser",
        "M22 12a10 10 0 1 1-20 0 10 10 0 0 1 20 0z",
        "M2 12h20",
        "M12 2a15.3 15.3 0 0 1 4 10 15.3 15.3 0 0 1-4 10 15.3 15.3 0 0 1-4-10 15.3 15.3 0 0 1 4-10z",
    )
    private val Alarms = stroke(
        "Alarms",
        "M20 13a8 8 0 1 1-16 0 8 8 0 0 1 16 0z",
        "M12 9v4l2 2",
        "M5 3L2 6M22 6l-3-3",
    )
    private val Calendar = stroke(
        "Calendar",
        "M5 4h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z",
        "M16 2v4M8 2v4M3 10h18",
    )
    private val Maps = stroke(
        "Maps",
        "M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z",
        "M15 10a3 3 0 1 1-6 0 3 3 0 0 1 6 0z",
    )
    private val Settings = stroke(
        "Settings",
        "M4 21v-7M4 10V3M12 21v-9M12 8V3M20 21v-5M20 12V3M1 14h6M9 8h6M17 16h6",
    )

    private fun stroke(name: String, vararg paths: String): ImageVector = strokeIcon(name, *paths)
}
