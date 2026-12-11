package dev.andrei.alauncher.ui.settings

import androidx.compose.foundation.layout.size
import dev.andrei.alauncher.data.prefs.LauncherSettings
import android.content.ActivityNotFoundException
import android.content.Context
import android.text.format.DateFormat
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.andrei.alauncher.data.focus.FocusSchedule
import dev.andrei.alauncher.data.focus.Schedule
import dev.andrei.alauncher.data.prefs.ClockFormatPref
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale
import android.content.Intent
import android.provider.ContactsContract
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.andrei.alauncher.data.apps.AppEntry
import dev.andrei.alauncher.data.focus.CallRule
import dev.andrei.alauncher.data.focus.FocusCodec
import dev.andrei.alauncher.data.focus.FocusMode
import dev.andrei.alauncher.data.focus.OtherNotifications
import dev.andrei.alauncher.ui.theme.LauncherColors
import dev.andrei.alauncher.ui.theme.LocalAccent
import dev.andrei.alauncher.ui.theme.UiIcons

/** "2 apps · Starred contacts", counting only apps that are still installed. */
internal fun focusSummary(mode: FocusMode, installed: List<AppEntry>): String {
    val count = installed.count { it.packageName in mode.allowedApps }
    val apps = when (count) { 0 -> "No apps"; 1 -> "1 app"; else -> "$count apps" }
    return "$apps · ${mode.calls.label}"
}

/** 12/24-hour as the user set it for the clock (System follows Android's setting). */
internal fun use24Hour(context: Context, pref: ClockFormatPref): Boolean = when (pref) {
    ClockFormatPref.SYSTEM -> DateFormat.is24HourFormat(context)
    ClockFormatPref.H12 -> false
    ClockFormatPref.H24 -> true
}

/** A mode in the settings list: name, what gets through, and its schedule if it has one. */
@Composable
internal fun FocusModeRow(mode: FocusMode, installed: List<AppEntry>, use24h: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClickLabel = "Edit ${mode.name}", onClick = onClick)
            .padding(vertical = 8.dp),
    ) {
        Text(mode.name, fontSize = 18.sp, fontWeight = FontWeight.Light, color = LauncherColors.Text)
        Text(focusSummary(mode, installed), fontSize = 13.sp, color = LauncherColors.TextSecondary)
        if (mode.schedule.isActive) {
            Text(FocusSchedule.describe(mode.schedule, use24h), fontSize = 13.sp, color = LauncherColors.TextSecondary)
        }
    }
}

@Composable
private fun DayChips(days: Set<DayOfWeek>, onToggle: (DayOfWeek, Boolean) -> Unit) {
    val accent = LocalAccent.current
    FlowRow(
        modifier = Modifier.padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DayOfWeek.entries.forEach { day ->
            val on = day in days
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .widthIn(min = 52.dp)
                    .border(1.dp, if (on) accent else LauncherColors.Outline, RoundedCornerShape(22.dp))
                    .toggleable(value = on, role = Role.Checkbox) { onToggle(day, it) }
                    .semantics { contentDescription = day.getDisplayName(TextStyle.FULL, Locale.getDefault()) }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(FocusSchedule.dayLabel(day), fontSize = 15.sp, color = if (on) accent else LauncherColors.Text)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(title: String, initial: LocalTime, use24h: Boolean, onPick: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val accent = LocalAccent.current
    val state = rememberTimePickerState(initial.hour, initial.minute, use24h)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LauncherColors.Surface,
        titleContentColor = LauncherColors.Text,
        title = { Text(title) },
        text = {
            TimePicker(
                state = state,
                colors = TimePickerDefaults.colors(
                    clockDialColor = LauncherColors.Background,
                    clockDialSelectedContentColor = LauncherColors.Background,
                    clockDialContentColor = LauncherColors.Text,
                    selectorColor = accent,
                    containerColor = LauncherColors.Surface,
                    periodSelectorBorderColor = LauncherColors.Outline,
                    periodSelectorSelectedContainerColor = accent.copy(alpha = 0.25f),
                    periodSelectorSelectedContentColor = accent,
                    periodSelectorContentColor = LauncherColors.TextSecondary,
                    timeSelectorSelectedContainerColor = accent.copy(alpha = 0.25f),
                    timeSelectorSelectedContentColor = accent,
                    timeSelectorContainerColor = LauncherColors.Background,
                    timeSelectorContentColor = LauncherColors.Text,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = { onPick(LocalTime.of(state.hour, state.minute)) }) { Text("OK", color = accent) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = LauncherColors.TextSecondary) }
        },
    )
}

/** Full-screen editor for one custom mode. Every change is saved immediately. */
@Composable
internal fun FocusModeDialog(
    mode: FocusMode,
    apps: List<AppEntry>,
    hasListenerAccess: Boolean,
    use24h: Boolean,
    canScheduleExact: Boolean,
    onAllowExact: () -> Unit,
    onChange: ((FocusMode) -> FocusMode) -> Unit,
    favouriteApps: List<AppEntry>,
    onOwnFavourites: (Boolean) -> Unit,
    onAddFavourite: (AppEntry) -> Unit,
    onRemoveFavourite: (AppEntry) -> Unit,
    onMoveFavourite: (AppEntry, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val accent = LocalAccent.current
    val context = LocalContext.current
    var pickingFavourite by remember { mutableStateOf(false) }
    val favKeys = mode.favourites.orEmpty()
    val favourites = remember(favKeys, favouriteApps) {
        val byKey = favouriteApps.associateBy { it.key }
        favKeys.mapNotNull { byKey[it] }
    }

    if (pickingFavourite) {
        AppPickerDialog(
            apps = favouriteApps.filter { it.key !in favKeys },
            onPick = { onAddFavourite(it); pickingFavourite = false },
            onDismiss = { pickingFavourite = false },
        )
    }
    var pickingTime by remember { mutableStateOf<Boolean?>(null) } // true = start, false = end
    val schedule = mode.schedule
    fun editSchedule(change: (Schedule) -> Schedule) = onChange { it.copy(schedule = change(it.schedule)) }
    // Edited locally so typing isn't disturbed by the round trip through DataStore.
    var name by remember(mode.id) { mutableStateOf(mode.name) }

    pickingTime?.let { isStart ->
        TimeDialog(
            title = if (isStart) "Starts" else "Ends",
            initial = if (isStart) schedule.start else schedule.end,
            use24h = use24h,
            onPick = { t -> editSchedule { if (isStart) it.copy(start = t) else it.copy(end = t) }; pickingTime = null },
            onDismiss = { pickingTime = null },
        )
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val insets = WindowInsets.safeDrawing.asPaddingValues()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(LauncherColors.Background)
                .padding(top = insets.calculateTopPadding()),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = insets.calculateBottomPadding() + 32.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) { Icon(UiIcons.Back, "Done", tint = LauncherColors.Text) }
                    Text(
                        text = name.ifBlank { mode.name },
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Light,
                        color = LauncherColors.Text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { raw ->
                        name = FocusCodec.cleanName(raw)
                        if (name.isNotBlank()) onChange { it.copy(name = name.trim()) }
                    },
                    label = { Text("Name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = LauncherColors.Outline,
                        focusedLabelColor = accent,
                        cursorColor = accent,
                        focusedTextColor = LauncherColors.Text,
                        unfocusedTextColor = LauncherColors.Text,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                )
            }

            item { SectionTitle("Schedule") }
            item {
                SwitchRow(
                    title = "Turn on automatically",
                    subtitle = if (schedule.isActive) FocusSchedule.describe(schedule, use24h)
                    else if (schedule.enabled) "Pick at least one day" else "Off: switch it by hand from the home screen",
                    checked = schedule.enabled,
                    onChange = { on -> editSchedule { it.copy(enabled = on) } },
                )
            }
            if (schedule.enabled) {
                item {
                    DayChips(schedule.days) { day, on ->
                        editSchedule { it.copy(days = if (on) it.days + day else it.days - day) }
                    }
                }
                item {
                    SettingRow(
                        label = "Starts",
                        value = FocusSchedule.formatTime(schedule.start, use24h),
                        icon = {},
                        onClick = { pickingTime = true },
                    )
                }
                item {
                    val nextDay = !schedule.end.isAfter(schedule.start)
                    SettingRow(
                        label = "Ends",
                        value = FocusSchedule.formatTime(schedule.end, use24h) + if (nextDay) " next day" else "",
                        icon = {},
                        onClick = { pickingTime = false },
                    )
                }
                item { Hint("Switching by hand still works; the schedule takes over again at its next start or end.") }
                if (!canScheduleExact) {
                    item {
                        Column {
                            Hint("Android may switch up to about 10 minutes late unless ALauncher is allowed to set alarms (Alarms & reminders).")
                            TextButton(onClick = onAllowExact) { Text("Allow", color = accent) }
                        }
                    }
                }
            }

            item { SectionTitle(if (mode.ownFavourites) "Favourites  ${favourites.size}/${LauncherSettings.MAX_FAVOURITES}" else "Favourites") }
            item {
                SwitchRow(
                    title = "Own favourites",
                    subtitle = if (mode.ownFavourites) "Home shows these while ${mode.name} is on"
                    else "Off: Home shows your usual favourites",
                    checked = mode.ownFavourites,
                    onChange = onOwnFavourites,
                )
            }
            if (mode.ownFavourites) {
                if (favourites.isEmpty()) item { Hint("No favourites for this mode yet.") }
                items(favourites, key = { "fav:" + it.key }) { app ->
                    val index = favourites.indexOf(app)
                    FavouriteEditRow(
                        app = app,
                        canMoveUp = index > 0,
                        canMoveDown = index < favourites.lastIndex,
                        onUp = { onMoveFavourite(app, -1) },
                        onDown = { onMoveFavourite(app, +1) },
                        onRemove = { onRemoveFavourite(app) },
                    )
                }
                if (favourites.size < LauncherSettings.MAX_FAVOURITES) {
                    item {
                        TextButton(onClick = { pickingFavourite = true }) {
                            Icon(UiIcons.Plus, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Add app", color = accent, fontSize = 16.sp)
                        }
                    }
                }
            }

            item { SectionTitle("Calls from") }
            item {
                ChoiceRow(
                    options = CallRule.entries,
                    selected = mode.calls,
                    label = { it.label },
                    onSelect = { rule -> onChange { it.copy(calls = rule) } },
                )
            }
            if (mode.calls == CallRule.STARRED) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Hint("Star people in your Contacts app.", modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI))
                            } catch (_: ActivityNotFoundException) {
                            }
                        }) { Text("Open Contacts", color = accent) }
                    }
                }
            }
            if (mode.calls != CallRule.EVERYONE) {
                item {
                    SwitchRow(
                        title = "Repeat callers",
                        subtitle = "A second call from the same number within 15 minutes rings",
                        checked = mode.repeatCallers,
                        onChange = { on -> onChange { it.copy(repeatCallers = on) } },
                    )
                }
            }

            item { SectionTitle("Other apps' notifications") }
            item {
                ChoiceRow(
                    options = OtherNotifications.entries,
                    selected = mode.others,
                    label = { it.label },
                    onSelect = { choice -> onChange { it.copy(others = choice) } },
                )
            }
            item {
                Hint(
                    when (mode.others) {
                        OtherNotifications.SILENT -> "They stay in the notification shade without sound, for later."
                        OtherNotifications.HIDE -> "They are removed as they arrive and can't be seen later."
                    },
                )
            }

            val allowed = apps.count { it.packageName in mode.allowedApps }
            item { SectionTitle("Allowed apps  $allowed") }
            item {
                Hint(
                    if (hasListenerAccess) "Notifications from these apps still make a sound."
                    else "Needs notification access (Settings › Focus modes). Until then these apps are silenced too.",
                )
            }
            items(apps, key = { it.packageName }) { app ->
                val checked = app.packageName in mode.allowedApps
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .toggleable(value = checked, role = Role.Checkbox) { on ->
                            onChange { m -> m.copy(allowedApps = if (on) m.allowedApps + app.packageName else m.allowedApps - app.packageName) }
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = app.label,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Light,
                        color = LauncherColors.Text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(16.dp))
                    Checkbox(
                        checked = checked,
                        onCheckedChange = null,
                        colors = CheckboxDefaults.colors(
                            checkedColor = accent,
                            checkmarkColor = LauncherColors.Background,
                            uncheckedColor = LauncherColors.TextMuted,
                        ),
                    )
                }
            }
        }
    }
}

internal enum class FocusPrompt { GRANT, REVOKE }

/** Explains the permissions when opting in, and how to take them back when opting out. */
@Composable
internal fun FocusPromptDialog(
    prompt: FocusPrompt,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    dndGranted: Boolean = true,
) {
    val accent = LocalAccent.current
    val (title, text) = when (prompt) {
        FocusPrompt.GRANT -> "Allow Do Not Disturb access" to
            "To silence notifications and calls, ALauncher needs Do Not Disturb access. " +
            "Android will show a list: turn on ALauncher, then come back. " +
            "Notification access, to let your chosen apps through, can be allowed next in settings."
        FocusPrompt.REVOKE -> "Focus modes are off" to
            "ALauncher's modes were removed and it no longer looks at notifications " +
            "(Android also withdraws its notification access). It still has Do Not Disturb " +
            "access; you can turn that off in system settings."
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LauncherColors.Surface,
        titleContentColor = LauncherColors.Text,
        textContentColor = LauncherColors.TextSecondary,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                if (prompt == FocusPrompt.GRANT || dndGranted) {
                    TextButton(onClick = onOpenSettings) {
                        Text(if (prompt == FocusPrompt.GRANT) "Open settings" else "Do Not Disturb access", color = accent)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(if (prompt == FocusPrompt.GRANT) "Later" else "Keep", color = LauncherColors.TextSecondary)
                }
            }
        },
    )
}

/** Android 13+ blocks notification access for sideloaded apps until the user allows it. */
@Composable
internal fun RestrictedSettingsHint(onAppInfo: () -> Unit) {
    Column {
        Hint(
            "Notification access lets your allowed apps make a sound. If Android says the setting " +
                "is restricted (apps installed from a download): open App info, tap ⋮ › " +
                "Allow restricted settings, then try again.",
        )
        TextButton(onClick = onAppInfo) { Text("App info", color = LocalAccent.current) }
    }
}
