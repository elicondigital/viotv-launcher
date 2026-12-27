package dev.tvhome.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class WeatherCodesTest {
    @Test
    fun openMeteoCodesMapToShortLabels() {
        assertEquals("Clear", WeatherCodes.label(0))
        assertEquals("Mainly clear", WeatherCodes.label(1))
        assertEquals("Partly cloudy", WeatherCodes.label(2))
        assertEquals("Overcast", WeatherCodes.label(3))
        assertEquals("Fog", WeatherCodes.label(45))
        assertEquals("Drizzle", WeatherCodes.label(53))
        assertEquals("Rain", WeatherCodes.label(63))
        assertEquals("Snow", WeatherCodes.label(73))
        assertEquals("Rain showers", WeatherCodes.label(81))
        assertEquals("Thunderstorm", WeatherCodes.label(95))
        assertEquals("Cloudy", WeatherCodes.label(1234))
    }

    @Test
    fun glyphsFollowConditionFamilies() {
        assertEquals(WeatherGlyph.Clear, WeatherCodes.glyph(0))
        assertEquals(WeatherGlyph.PartlyCloudy, WeatherCodes.glyph(2))
        assertEquals(WeatherGlyph.Rain, WeatherCodes.glyph(61))
        assertEquals(WeatherGlyph.Snow, WeatherCodes.glyph(71))
        assertEquals(WeatherGlyph.Storm, WeatherCodes.glyph(95))
    }

    @Test
    fun temperatureFormatsInCelsiusAndFahrenheit() {
        assertEquals("14°C", WeatherFormat.temperature(14.2, useFahrenheit = false))
        assertEquals("58°F", WeatherFormat.temperature(14.2, useFahrenheit = true))
    }

    @Test
    fun openMeteoPayloadParsesCurrentConditions() {
        val body = """
            {"current":{"temperature_2m":14.2,"weather_code":2}}
        """.trimIndent()
        val snapshot = WeatherClient.parse(body, "nicosia", 1_700_000_000_000L)
        assertNotNull(snapshot)
        assertEquals(14.2, snapshot!!.temperatureC, 0.001)
        assertEquals(2, snapshot.weatherCode)
        assertEquals("nicosia", snapshot.cityId)
    }

    @Test
    fun nicosiaIsTheDefaultCity() {
        assertEquals("nicosia", CyprusCities.byId(null).id)
        assertEquals(35.1856, CyprusCities.nicosia.latitude, 0.0001)
        assertEquals(33.3823, CyprusCities.nicosia.longitude, 0.0001)
        assertEquals(5, CyprusCities.all.size)
    }
}
