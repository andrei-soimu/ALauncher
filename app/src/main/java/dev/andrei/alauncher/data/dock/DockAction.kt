package dev.andrei.alauncher.data.dock

/** What a dock slot does. Icons live in ui/home/DockIcons; intents in SystemIntents. */
enum class DockAction(val label: String) {
    PHONE("Phone"),
    TORCH("Torch"),
    CAMERA("Camera"),
    MESSAGES("Messages"),
    BROWSER("Browser"),
    ALARMS("Alarms"),
    CALENDAR("Calendar"),
    MAPS("Maps"),
    SETTINGS("Settings"),
    NONE("Empty");

    companion object {
        val DEFAULT = listOf(PHONE, TORCH, CAMERA)
        const val SLOTS = 3
    }
}
