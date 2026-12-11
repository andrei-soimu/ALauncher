package dev.andrei.alauncher.ui.settings

import androidx.compose.ui.semantics.heading
import dev.andrei.alauncher.data.weather.TemperatureUnit
import dev.andrei.alauncher.data.prefs.WeatherMode
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.selection.toggleable
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.Manifest
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.andrei.alauncher.data.apps.AppEntry
import dev.andrei.alauncher.data.focus.FocusController
import androidx.compose.ui.platform.LocalContext
import dev.andrei.alauncher.data.dock.DockAction
import dev.andrei.alauncher.data.prefs.AccentColor
import dev.andrei.alauncher.data.prefs.ClockFormatPref
import dev.andrei.alauncher.data.prefs.LauncherSettings
import dev.andrei.alauncher.ui.home.DockIcons
import dev.andrei.alauncher.ui.theme.LauncherColors
import dev.andrei.alauncher.ui.theme.LocalAccent
import dev.andrei.alauncher.ui.theme.UiIcons

private val SLOT_NAMES = listOf("Left", "Middle", "Right")

@Composable
fun SettingsScreen(state: SettingsUiState, viewModel: SettingsViewModel, onBack: () -> Unit, initialMode: Int? = null) {
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    var pickingApp by remember { mutableStateOf(false) }
    var pickingSlot by remember { mutableStateOf<Int?>(null) }
    var editingMode by remember { mutableStateOf(initialMode) }
    val context = LocalContext.current
    var hasFocusAccess by remember { mutableStateOf(viewModel.hasFocusAccess()) }
    var hasListenerAccess by remember { mutableStateOf(viewModel.hasListenerAccess()) }
    var canExact by remember { mutableStateOf(viewModel.canScheduleExact()) }
    var focusPrompt by remember { mutableStateOf<FocusPrompt?>(null) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasFocusAccess = viewModel.hasFocusAccess()
        hasListenerAccess = viewModel.hasListenerAccess()
        canExact = viewModel.canScheduleExact()
        viewModel.refreshFocus()
    }
    val s = state.settings
    val use24h = use24Hour(context, s.clockFormat)
    val search by viewModel.search.collectAsStateWithLifecycle()

    var hasLocationPermission by remember { mutableStateOf(viewModel.hasLocationPermission()) }
    var permissionDenied by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { hasLocationPermission = viewModel.hasLocationPermission() }
    val requestLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasLocationPermission = granted
        permissionDenied = !granted
        if (granted) viewModel.useDeviceLocation()
    }

    LazyColumn(
        // Clip below the status bar so rows don't scroll under the system clock.
        modifier = Modifier
            .fillMaxSize()
            .background(LauncherColors.Background)
            .padding(top = insets.calculateTopPadding()),
        contentPadding = PaddingValues(
            start = 24.dp,
            end = 24.dp,
            top = 16.dp,
            bottom = insets.calculateBottomPadding() + 32.dp,
        ),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(UiIcons.Back, contentDescription = "Back", tint = LauncherColors.Text)
                }
                Text("Settings", fontSize = 28.sp, fontWeight = FontWeight.Light, color = LauncherColors.Text)
            }
        }

        // Favourites
        item { SectionTitle("Favourites  ${state.favourites.size}/${LauncherSettings.MAX_FAVOURITES}") }
        if (state.favourites.isEmpty()) {
            item { Hint("No favourites yet. Add apps here or long-press one in the app list.") }
        }
        state.settings.focus.active?.takeIf { it.ownFavourites }?.let { mode ->
            item { Hint("${mode.name} is on, so Home shows its own favourites. Change them in Focus modes › ${mode.name}.") }
        }
        items(state.favourites, key = { it.key }) { app ->
            val index = state.favourites.indexOf(app)
            FavouriteEditRow(
                app = app,
                canMoveUp = index > 0,
                canMoveDown = index < state.favourites.lastIndex,
                onUp = { viewModel.moveFavourite(app, -1) },
                onDown = { viewModel.moveFavourite(app, +1) },
                onRemove = { viewModel.removeFavourite(app) },
            )
        }
        if (state.favourites.size < LauncherSettings.MAX_FAVOURITES) {
            item {
                TextButton(onClick = { pickingApp = true }) {
                    Icon(UiIcons.Plus, contentDescription = null, tint = LocalAccent.current, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add app", color = LocalAccent.current, fontSize = 16.sp)
                }
            }
        }

        // Dock
        item { SectionTitle("Bottom shortcuts") }
        items(s.dock.size) { slot ->
            val action = s.dock[slot]
            SettingRow(
                label = SLOT_NAMES.getOrElse(slot) { "Slot ${slot + 1}" },
                value = action.label,
                icon = { DockIcons.of(action)?.let { Icon(it, null, tint = LauncherColors.Text, modifier = Modifier.size(20.dp)) } },
                onClick = { pickingSlot = slot },
            )
        }

        // Clock
        item { SectionTitle("Clock") }
        item {
            ChoiceRow(
                options = ClockFormatPref.entries,
                selected = s.clockFormat,
                label = { it.label },
                onSelect = viewModel::setClockFormat,
            )
        }

        // Weather
        item { SectionTitle("Weather") }
        item { SwitchRow("Show weather", checked = s.weatherEnabled, onChange = viewModel::setWeatherEnabled) }
        if (s.weatherEnabled) {
            item {
                ChoiceRow(
                    options = TemperatureUnit.entries,
                    selected = s.temperatureUnit,
                    label = { it.label },
                    onSelect = viewModel::setTemperatureUnit,
                )
            }
            item {
                LocationOption(
                    title = "Use my location",
                    subtitle = when {
                        s.weatherMode == WeatherMode.AUTO && !hasLocationPermission -> "Location permission needed — tap to allow"
                        permissionDenied -> "Permission denied. You can type a city instead."
                        else -> "Approximate location; asks for permission once"
                    },
                    selected = s.weatherMode == WeatherMode.AUTO,
                    onClick = {
                        if (hasLocationPermission) viewModel.useDeviceLocation()
                        else requestLocation.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    },
                )
            }
            item {
                LocationOption(
                    title = "City",
                    subtitle = s.city?.let { listOf(it.name, it.detail).filter(String::isNotBlank).joinToString(", ") }
                        ?: "Search for a city below",
                    selected = s.weatherMode == WeatherMode.CITY,
                    onClick = { s.city?.let(viewModel::pickCity) },
                )
            }
            item {
                CitySearchField(
                    query = search.query,
                    searching = search.searching,
                    onQueryChange = viewModel::setQuery,
                    onSearch = viewModel::searchCity,
                )
            }
            search.message?.let { item { Hint(it) } }
            items(search.results) { place ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable(onClickLabel = "Use ${place.name}") { viewModel.pickCity(place) }
                        .padding(start = 8.dp, top = 8.dp, bottom = 8.dp),
                ) {
                    Text(place.name, fontSize = 18.sp, fontWeight = FontWeight.Light, color = LauncherColors.Text)
                    if (place.detail.isNotBlank()) Text(place.detail, fontSize = 13.sp, color = LauncherColors.TextSecondary)
                }
            }
        }

        // Focus modes (opt-in)
        item { SectionTitle("Focus modes") }
        if (!FocusController.isSupported) {
            item { Hint("Focus modes need Android 10 or newer.") }
        } else item {
            SwitchRow(
                title = "Use focus modes",
                subtitle = "Silence everything except the apps and callers you choose. Off: nothing changes.",
                checked = s.focus.enabled,
                onChange = { on ->
                    viewModel.setFocusEnabled(on)
                    focusPrompt = when {
                        on && !hasFocusAccess -> FocusPrompt.GRANT
                        !on && hasFocusAccess -> FocusPrompt.REVOKE
                        else -> null
                    }
                },
            )
        }
        if (s.focus.enabled && FocusController.isSupported) {
            item {
                SettingRow(
                    label = "Do Not Disturb access",
                    value = if (hasFocusAccess) "Allowed" else "Needed · tap to allow",
                    icon = {},
                    onClick = { context.startActivity(viewModel.focusAccessIntent()) },
                )
            }
            item {
                SettingRow(
                    label = "Notification access",
                    value = if (hasListenerAccess) "Allowed" else "Needed · tap to allow",
                    icon = {},
                    onClick = { context.startActivity(viewModel.listenerAccessIntent()) },
                )
            }
            if (!hasListenerAccess) {
                item {
                    RestrictedSettingsHint(onAppInfo = { context.startActivity(viewModel.appInfoIntent()) })
                }
            }
            items(s.focus.modes, key = { "focus-${it.id}" }) { mode ->
                FocusModeRow(mode, state.packages, use24h) { editingMode = mode.id }
            }
        }

        // Accent
        item { SectionTitle("Accent colour") }
        item {
            Row(
                modifier = Modifier
                    .padding(vertical = 8.dp)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AccentColor.entries.forEach { accent ->
                    val selected = accent == s.accent
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .selectable(selected = selected, role = Role.RadioButton) { viewModel.setAccent(accent) }
                            .semantics { contentDescription = accent.label }
                            .border(2.dp, if (selected) LauncherColors.Text else Color.Transparent, CircleShape)
                            .padding(6.dp)
                            .background(Color(accent.argb), CircleShape),
                    )
                }
            }
        }

        item {
            Hint(
                "Tip: long-press empty space on the home screen to open these settings.",
                modifier = Modifier.padding(top = 32.dp),
            )
        }
    }

    if (pickingApp) {
        AppPickerDialog(
            apps = state.addable,
            onPick = { viewModel.addFavourite(it); pickingApp = false },
            onDismiss = { pickingApp = false },
        )
    }
    focusPrompt?.let { prompt ->
        FocusPromptDialog(
            prompt = prompt,
            onOpenSettings = { focusPrompt = null; context.startActivity(viewModel.focusAccessIntent()) },
            dndGranted = hasFocusAccess,
            onDismiss = { focusPrompt = null },
        )
    }
    editingMode?.let { id ->
        s.focus.modes.firstOrNull { it.id == id }?.let { mode ->
            FocusModeDialog(
                mode = mode,
                apps = state.packages,
                hasListenerAccess = hasListenerAccess,
                use24h = use24h,
                canScheduleExact = canExact,
                onAllowExact = { context.startActivity(viewModel.exactAlarmIntent()) },
                onChange = { transform -> viewModel.updateFocusMode(id, transform) },
                favouriteApps = state.apps,
                onOwnFavourites = { viewModel.setOwnFavourites(id, it) },
                onAddFavourite = { viewModel.addFavourite(it, id) },
                onRemoveFavourite = { viewModel.removeFavourite(it, id) },
                onMoveFavourite = { app, delta -> viewModel.moveFavourite(app, delta, id) },
                onDismiss = { editingMode = null },
            )
        }
    }
    pickingSlot?.let { slot ->
        DockActionDialog(
            title = "${SLOT_NAMES.getOrElse(slot) { "Slot" }} shortcut",
            selected = s.dock[slot],
            onPick = { viewModel.setDockSlot(slot, it); pickingSlot = null },
            onDismiss = { pickingSlot = null },
        )
    }
}

@Composable
internal fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 1.5.sp,
        color = LauncherColors.TextMuted,
        modifier = Modifier
            .padding(top = 32.dp, bottom = 8.dp)
            .semantics { heading() },
    )
}

@Composable
internal fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit, subtitle: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.Light, color = LauncherColors.Text)
            subtitle?.let { Text(it, fontSize = 13.sp, color = LauncherColors.TextSecondary) }
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = LocalAccent.current,
                checkedThumbColor = LauncherColors.Background,
                uncheckedTrackColor = LauncherColors.Background,
                uncheckedBorderColor = LauncherColors.Outline,
                uncheckedThumbColor = LauncherColors.TextMuted,
            ),
        )
    }
}

@Composable
internal fun Hint(text: String, modifier: Modifier = Modifier) {
    Text(text, fontSize = 14.sp, color = LauncherColors.TextSecondary, modifier = modifier.padding(vertical = 8.dp))
}

@Composable
internal fun FavouriteEditRow(
    app: AppEntry,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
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
        IconButton(onClick = onUp, enabled = canMoveUp) {
            Icon(UiIcons.Up, "Move ${app.label} up", tint = if (canMoveUp) LauncherColors.TextSecondary else LauncherColors.Disabled)
        }
        IconButton(onClick = onDown, enabled = canMoveDown) {
            Icon(UiIcons.Down, "Move ${app.label} down", tint = if (canMoveDown) LauncherColors.TextSecondary else LauncherColors.Disabled)
        }
        IconButton(onClick = onRemove) {
            Icon(UiIcons.Close, "Remove ${app.label}", tint = LauncherColors.TextSecondary)
        }
    }
}

@Composable
private fun LocationOption(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    val accent = LocalAccent.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .border(1.5.dp, if (selected) accent else LauncherColors.TextMuted, CircleShape)
                .padding(5.dp)
                .background(if (selected) accent else Color.Transparent, CircleShape),
        )
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.Light, color = LauncherColors.Text)
            Text(subtitle, fontSize = 13.sp, color = LauncherColors.TextSecondary)
        }
    }
}

@Composable
private fun CitySearchField(query: String, searching: Boolean, onQueryChange: (String) -> Unit, onSearch: () -> Unit) {
    val accent = LocalAccent.current
    val keyboard = LocalSoftwareKeyboardController.current
    // Hide the keyboard so the results below the field are visible and tappable.
    val submit = { keyboard?.hide(); onSearch() }
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        label = { Text("City") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, capitalization = KeyboardCapitalization.Words),
        keyboardActions = KeyboardActions(onSearch = { submit() }),
        trailingIcon = {
            if (searching) {
                CircularProgressIndicator(color = accent, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            } else {
                IconButton(onClick = { submit() }, enabled = query.isNotBlank()) {
                    Icon(UiIcons.Search, contentDescription = "Search", tint = if (query.isNotBlank()) accent else LauncherColors.Disabled)
                }
            }
        },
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

@Composable
internal fun SettingRow(label: String, value: String, icon: @Composable () -> Unit, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClickLabel = "Change $label", onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 18.sp, fontWeight = FontWeight.Light, color = LauncherColors.Text, modifier = Modifier.weight(1f))
        icon()
        Spacer(Modifier.width(10.dp))
        Text(value, fontSize = 16.sp, color = LauncherColors.TextSecondary)
    }
}

@Composable
internal fun <T> ChoiceRow(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    val accent = LocalAccent.current
    // Wraps onto a second line at large font sizes instead of running off screen.
    FlowRow(
        modifier = Modifier
            .padding(vertical = 8.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .border(1.dp, if (isSelected) accent else LauncherColors.Outline, RoundedCornerShape(22.dp))
                    .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(option) }
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label(option), fontSize = 15.sp, color = if (isSelected) accent else LauncherColors.Text)
            }
        }
    }
}

@Composable
internal fun AppPickerDialog(apps: List<AppEntry>, onPick: (AppEntry) -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val insets = WindowInsets.safeDrawing.asPaddingValues()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(LauncherColors.Background)
                .padding(top = insets.calculateTopPadding(), bottom = insets.calculateBottomPadding()),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                IconButton(onClick = onDismiss) { Icon(UiIcons.Close, "Cancel", tint = LauncherColors.Text) }
                Text("Add favourite", fontSize = 24.sp, fontWeight = FontWeight.Light, color = LauncherColors.Text)
            }
            LazyColumn(contentPadding = PaddingValues(horizontal = 32.dp, vertical = 8.dp)) {
                items(apps, key = { it.key }) { app ->
                    Text(
                        text = app.label,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Light,
                        color = LauncherColors.Text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { onPick(app) }
                            .padding(vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DockActionDialog(title: String, selected: DockAction, onPick: (DockAction) -> Unit, onDismiss: () -> Unit) {
    val accent = LocalAccent.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .background(LauncherColors.Surface, RoundedCornerShape(20.dp))
                .padding(vertical = 16.dp)
                .selectableGroup(),
        ) {
            Text(title, fontSize = 20.sp, color = LauncherColors.Text, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
            DockAction.entries.forEach { action ->
                val isSelected = action == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .selectable(selected = isSelected, role = Role.RadioButton) { onPick(action) }
                        .padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                        DockIcons.of(action)?.let {
                            Icon(it, null, tint = if (isSelected) accent else LauncherColors.TextSecondary, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Text(action.label, fontSize = 17.sp, color = if (isSelected) accent else LauncherColors.Text)
                }
            }
        }
    }
}
