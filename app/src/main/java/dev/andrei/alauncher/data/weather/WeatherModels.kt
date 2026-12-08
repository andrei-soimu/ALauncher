package dev.andrei.alauncher.data.weather

import kotlin.math.roundToInt

enum class TemperatureUnit(val label: String, val symbol: String) {
    CELSIUS("Celsius", "°"),
    FAHRENHEIT("Fahrenheit", "°");

    /** Temperatures are always fetched in °C; convert for display. */
    fun format(celsius: Double): String {
        val value = if (this == FAHRENHEIT) celsius * 9 / 5 + 32 else celsius
        // roundToInt on -0.4 gives 0, never "-0".
        return "${value.roundToInt()}$symbol"
    }
}

enum class WeatherCondition(val description: String) {
    CLEAR_DAY("Clear"),
    CLEAR_NIGHT("Clear"),
    PARTLY_CLOUDY("Partly cloudy"),
    CLOUDY("Cloudy"),
    FOG("Fog"),
    DRIZZLE("Drizzle"),
    RAIN("Rain"),
    SNOW("Snow"),
    STORM("Thunderstorm");

    companion object {
        /** WMO weather interpretation codes, as returned by Open-Meteo. */
        fun fromWmo(code: Int, isDay: Boolean): WeatherCondition = when (code) {
            0 -> if (isDay) CLEAR_DAY else CLEAR_NIGHT
            1, 2 -> PARTLY_CLOUDY
            3 -> CLOUDY
            45, 48 -> FOG
            in 51..57 -> DRIZZLE
            in 61..67, in 80..82 -> RAIN
            in 71..77, 85, 86 -> SNOW
            in 95..99 -> STORM
            else -> CLOUDY
        }
    }
}

/** A coordinate with a display name, from city search or reverse geocoding. */
data class Place(val name: String, val latitude: Double, val longitude: Double, val detail: String = "")

data class Weather(
    val temperatureC: Double,
    val condition: WeatherCondition,
    val placeName: String,
    val fetchedAtMillis: Long,
)
