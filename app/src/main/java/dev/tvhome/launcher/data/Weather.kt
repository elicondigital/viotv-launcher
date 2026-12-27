package dev.tvhome.launcher.data

import kotlin.math.roundToInt

data class CyprusCity(
    val id: String,
    val title: String,
    val latitude: Double,
    val longitude: Double,
)

object CyprusCities {
    val nicosia = CyprusCity("nicosia", "Nicosia", 35.1856, 33.3823)
    val all: List<CyprusCity> = listOf(
        nicosia,
        CyprusCity("limassol", "Limassol", 34.7071, 33.0226),
        CyprusCity("larnaca", "Larnaca", 34.9003, 33.6232),
        CyprusCity("paphos", "Paphos", 34.7720, 32.4297),
        CyprusCity("famagusta", "Famagusta", 35.1149, 33.9192),
    )

    fun byId(id: String?): CyprusCity = all.find { it.id == id } ?: nicosia
}

data class WeatherSnapshot(
    val temperatureC: Double,
    val weatherCode: Int,
    val cityId: String,
    val fetchedAtMs: Long,
)

data class WeatherPrefs(
    val cityId: String = CyprusCities.nicosia.id,
    val useFahrenheit: Boolean = false,
)

object WeatherCodes {
    fun label(code: Int): String = when (code) {
        0 -> "Clear"
        1 -> "Mainly clear"
        2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Fog"
        51, 53, 55 -> "Drizzle"
        56, 57 -> "Freezing drizzle"
        61, 63, 65 -> "Rain"
        66, 67 -> "Freezing rain"
        71, 73, 75 -> "Snow"
        77 -> "Snow grains"
        80, 81, 82 -> "Rain showers"
        85, 86 -> "Snow showers"
        95 -> "Thunderstorm"
        96, 99 -> "Thunderstorm"
        else -> "Cloudy"
    }

    fun glyph(code: Int): WeatherGlyph = when (code) {
        0, 1 -> WeatherGlyph.Clear
        2 -> WeatherGlyph.PartlyCloudy
        3 -> WeatherGlyph.Cloudy
        45, 48 -> WeatherGlyph.Fog
        51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> WeatherGlyph.Rain
        71, 73, 75, 77, 85, 86 -> WeatherGlyph.Snow
        95, 96, 99 -> WeatherGlyph.Storm
        else -> WeatherGlyph.Cloudy
    }
}

enum class WeatherGlyph { Clear, PartlyCloudy, Cloudy, Fog, Rain, Snow, Storm }

object WeatherFormat {
    fun temperature(celsius: Double, useFahrenheit: Boolean): String {
        val value = if (useFahrenheit) celsius * 9.0 / 5.0 + 32.0 else celsius
        val unit = if (useFahrenheit) "F" else "C"
        return "${value.roundToInt()}°$unit"
    }
}
