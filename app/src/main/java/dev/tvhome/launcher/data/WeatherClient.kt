package dev.tvhome.launcher.data

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object WeatherClient {
    fun fetch(city: CyprusCity, nowMs: Long = System.currentTimeMillis()): WeatherSnapshot? {
        val url = URL(
            "https://api.open-meteo.com/v1/forecast" +
                "?latitude=${city.latitude}" +
                "&longitude=${city.longitude}" +
                "&current=temperature_2m,weather_code" +
                "&timezone=auto",
        )
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (connection.responseCode !in 200..299) return null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            parse(body, city.id, nowMs)
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    fun parse(body: String, cityId: String, nowMs: Long): WeatherSnapshot? {
        return runCatching {
            val current = JSONObject(body).getJSONObject("current")
            WeatherSnapshot(
                temperatureC = current.getDouble("temperature_2m"),
                weatherCode = current.getInt("weather_code"),
                cityId = cityId,
                fetchedAtMs = nowMs,
            )
        }.getOrNull()
    }
}
