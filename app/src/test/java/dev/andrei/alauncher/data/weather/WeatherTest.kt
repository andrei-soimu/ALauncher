package dev.andrei.alauncher.data.weather

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherTest {

    @Test
    fun `wmo codes map to conditions`() {
        assertEquals(WeatherCondition.CLEAR_DAY, WeatherCondition.fromWmo(0, isDay = true))
        assertEquals(WeatherCondition.CLEAR_NIGHT, WeatherCondition.fromWmo(0, isDay = false))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, WeatherCondition.fromWmo(2, true))
        assertEquals(WeatherCondition.CLOUDY, WeatherCondition.fromWmo(3, true))
        assertEquals(WeatherCondition.FOG, WeatherCondition.fromWmo(45, true))
        assertEquals(WeatherCondition.DRIZZLE, WeatherCondition.fromWmo(53, true))
        assertEquals(WeatherCondition.RAIN, WeatherCondition.fromWmo(63, true))
        assertEquals(WeatherCondition.RAIN, WeatherCondition.fromWmo(81, true))
        assertEquals(WeatherCondition.SNOW, WeatherCondition.fromWmo(75, true))
        assertEquals(WeatherCondition.SNOW, WeatherCondition.fromWmo(86, true))
        assertEquals(WeatherCondition.STORM, WeatherCondition.fromWmo(95, true))
        assertEquals(WeatherCondition.CLOUDY, WeatherCondition.fromWmo(1234, true))
    }

    @Test
    fun `temperature formats in both units and rounds`() {
        assertEquals("31°", TemperatureUnit.CELSIUS.format(30.6))
        assertEquals("87°", TemperatureUnit.FAHRENHEIT.format(30.6))
        assertEquals("32°", TemperatureUnit.FAHRENHEIT.format(0.0))
        assertEquals("0°", TemperatureUnit.CELSIUS.format(-0.4))
        assertEquals("-5°", TemperatureUnit.CELSIUS.format(-4.6))
    }

    @Test
    fun `parses current weather`() {
        val json = """{"latitude":45.0,"current":{"time":"2026-12-08T15:00","temperature_2m":7.3,"weather_code":61,"is_day":1}}"""
        val (temp, condition) = OpenMeteo.parseCurrent(json)
        assertEquals(7.3, temp, 0.001)
        assertEquals(WeatherCondition.RAIN, condition)
    }

    @Test
    fun `parses city search results`() {
        val json = """{"results":[
            {"name":"Turin","latitude":45.07,"longitude":7.68,"country":"Italy","admin1":"Piedmont"},
            {"name":"Turin","latitude":42.5,"longitude":-73.0,"country":"United States"}
        ]}"""
        val places = OpenMeteo.parseSearch(json)
        assertEquals(2, places.size)
        assertEquals(Place("Turin", 45.07, 7.68, "Piedmont, Italy"), places[0])
        assertEquals("United States", places[1].detail)
    }

    @Test
    fun `search with no results is empty`() {
        assertTrue(OpenMeteo.parseSearch("""{"generationtime_ms":0.5}""").isEmpty())
    }

    @Test
    fun `urls are locale independent and encoded`() {
        val url = OpenMeteo.forecastUrl(45.07049, 7.68682)
        assertTrue(url, url.contains("latitude=45.0705&longitude=7.6868"))
        assertTrue(OpenMeteo.searchUrl(" São Paulo ", "pt").contains("name=S%C3%A3o+Paulo&"))
    }
}
