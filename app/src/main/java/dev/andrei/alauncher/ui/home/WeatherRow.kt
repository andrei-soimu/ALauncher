package dev.andrei.alauncher.ui.home

import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.andrei.alauncher.data.weather.TemperatureUnit
import dev.andrei.alauncher.data.weather.WeatherCondition
import dev.andrei.alauncher.data.weather.WeatherStatus
import dev.andrei.alauncher.data.weather.WeatherUi
import dev.andrei.alauncher.ui.theme.LauncherColors
import dev.andrei.alauncher.ui.theme.LocalAccent
import dev.andrei.alauncher.ui.theme.strokeIcon

/** "☀ 31° · City" under the date. Tap to refresh; when not set up, tap opens settings. */
@Composable
fun WeatherRow(
    ui: WeatherUi,
    unit: TemperatureUnit,
    onRefresh: () -> Unit,
    onSetup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val weather = ui.weather
    if (weather == null) {
        val (text, action) = when (ui.status) {
            WeatherStatus.NEEDS_SETUP -> "Set a location for weather" to onSetup
            WeatherStatus.NEEDS_PERMISSION -> "Allow location for weather" to onSetup
            WeatherStatus.LOADING -> "Loading weather…" to onRefresh
            WeatherStatus.NO_LOCATION -> "Location unavailable · tap to retry" to onRefresh
            WeatherStatus.ERROR, WeatherStatus.OK -> "Weather unavailable · tap to retry" to onRefresh
        }
        Text(
            text = text,
            fontSize = 15.sp,
            color = LauncherColors.TextMuted,
            modifier = modifier
                .heightIn(min = 32.dp)
                .clickable(role = Role.Button, onClick = action),
        )
        return
    }

    val parts = listOf(unit.format(weather.temperatureC), weather.placeName).filter { it.isNotBlank() }
    val spoken = listOf(weather.condition.description, unit.format(weather.temperatureC).replace("°", " degrees"), weather.placeName)
        .filter { it.isNotBlank() }.joinToString(", ")
    Row(
        modifier = modifier
            .heightIn(min = 32.dp)
            .clearAndSetSemantics {
                contentDescription = spoken
                role = Role.Button
                onClick(label = "Refresh weather") { onRefresh(); true }
            }
            .clickable(onClickLabel = "Refresh weather", role = Role.Button, onClick = onRefresh),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = WeatherIcons.of(weather.condition),
            contentDescription = weather.condition.description,
            tint = LocalAccent.current,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = parts.joinToString("  ·  "),
            fontSize = 15.sp,
            color = if (ui.status == WeatherStatus.LOADING) LauncherColors.TextMuted else LauncherColors.TextSecondary,
        )
    }
}

/** Outline weather glyphs (Feather Icons, MIT, plus a sun-behind-cloud composite). */
object WeatherIcons {
    private val Sun = strokeIcon(
        "Sun",
        "M16 12a4 4 0 1 1-8 0 4 4 0 0 1 8 0z",
        "M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4",
    )
    private val Moon = strokeIcon("Moon", "M21 12.8A9 9 0 1 1 11.2 3a7 7 0 0 0 9.8 9.8z")
    private val Cloud = strokeIcon("Cloud", "M18 10h-1.3A8 8 0 1 0 9 20h9a5 5 0 0 0 0-10z")
    private val PartlyCloudy = strokeIcon(
        "PartlyCloudy",
        "M12 2v2M4.9 4.9l1.4 1.4M19.1 4.9l-1.4 1.4M2 12h2",
        "M8.5 11.5a4 4 0 0 1 7-3.5",
        "M17 13h-1a5 5 0 1 0-4.6 7H17a3.5 3.5 0 0 0 0-7z",
    )
    private val Fog = strokeIcon("Fog", "M4 8h16M2 12h20M5 16h14M8 20h8")
    private val Drizzle = strokeIcon(
        "Drizzle",
        "M8 19v2M8 13v2M16 19v2M16 13v2M12 21v2M12 15v2",
        "M20 16.6A5 5 0 0 0 18 7h-1.3A8 8 0 1 0 4 15.3",
    )
    private val Rain = strokeIcon(
        "Rain",
        "M16 13v8M8 13v8M12 15v8",
        "M20 16.6A5 5 0 0 0 18 7h-1.3A8 8 0 1 0 4 15.3",
    )
    private val Snow = strokeIcon(
        "Snow",
        "M20 17.6A5 5 0 0 0 18 8h-1.3A8 8 0 1 0 4 16.3",
        "M8 16h.01M8 20h.01M12 18h.01M12 22h.01M16 16h.01M16 20h.01",
    )
    private val Storm = strokeIcon(
        "Storm",
        "M19 16.9A5 5 0 0 0 18 7h-1.3A8 8 0 1 0 4 15.3",
        "M13 11l-4 6h6l-4 6",
    )

    fun of(condition: WeatherCondition): ImageVector = when (condition) {
        WeatherCondition.CLEAR_DAY -> Sun
        WeatherCondition.CLEAR_NIGHT -> Moon
        WeatherCondition.PARTLY_CLOUDY -> PartlyCloudy
        WeatherCondition.CLOUDY -> Cloud
        WeatherCondition.FOG -> Fog
        WeatherCondition.DRIZZLE -> Drizzle
        WeatherCondition.RAIN -> Rain
        WeatherCondition.SNOW -> Snow
        WeatherCondition.STORM -> Storm
    }
}
