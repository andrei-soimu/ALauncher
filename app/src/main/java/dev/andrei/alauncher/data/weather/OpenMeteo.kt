package dev.andrei.alauncher.data.weather

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * Minimal client for Open-Meteo (free, no API key). URL building and parsing are
 * separated from I/O so they can be unit-tested.
 */
object OpenMeteo {

    /**
     * Coordinates are rounded to 2 decimals (about 1 km) before leaving the device: plenty
     * for weather, and it avoids sending a precise position.
     */
    fun forecastUrl(latitude: Double, longitude: Double): String =
        "https://api.open-meteo.com/v1/forecast" +
            "?latitude=${"%.2f".format(Locale.ROOT, latitude)}" +
            "&longitude=${"%.2f".format(Locale.ROOT, longitude)}" +
            "&current=temperature_2m,weather_code,is_day" +
            "&timezone=auto"

    fun searchUrl(query: String, language: String = Locale.getDefault().language): String =
        "https://geocoding-api.open-meteo.com/v1/search" +
            "?name=${URLEncoder.encode(query.trim(), "UTF-8")}" +
            "&count=8&format=json&language=$language"

    /** Returns (temperature °C, condition) from a forecast response. */
    fun parseCurrent(json: String): Pair<Double, WeatherCondition> {
        val current = JSONObject(json).getJSONObject("current")
        val temp = current.getDouble("temperature_2m")
        val code = current.getInt("weather_code")
        val isDay = current.optInt("is_day", 1) == 1
        return temp to WeatherCondition.fromWmo(code, isDay)
    }

    fun parseSearch(json: String): List<Place> {
        val results = JSONObject(json).optJSONArray("results") ?: return emptyList()
        return (0 until results.length()).map { i ->
            val r = results.getJSONObject(i)
            val detail = listOf(r.optString("admin1"), r.optString("country"))
                .filter { it.isNotBlank() }
                .joinToString(", ")
            Place(r.getString("name"), r.getDouble("latitude"), r.getDouble("longitude"), detail)
        }
    }

    /** Blocking GET; call from Dispatchers.IO. */
    fun get(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.setRequestProperty("Accept", "application/json")
            val code = connection.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
