package dev.tvhome.launcher.data

import android.content.Context

class WeatherStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadPrefs(): WeatherPrefs {
        return WeatherPrefs(
            cityId = prefs.getString(KEY_CITY, CyprusCities.nicosia.id) ?: CyprusCities.nicosia.id,
            useFahrenheit = prefs.getBoolean(KEY_FAHRENHEIT, false),
        )
    }

    fun savePrefs(value: WeatherPrefs) {
        prefs.edit()
            .putString(KEY_CITY, value.cityId)
            .putBoolean(KEY_FAHRENHEIT, value.useFahrenheit)
            .apply()
    }

    fun loadCache(): WeatherSnapshot? {
        if (!prefs.contains(KEY_TEMP)) return null
        return WeatherSnapshot(
            temperatureC = prefs.getFloat(KEY_TEMP, 0f).toDouble(),
            weatherCode = prefs.getInt(KEY_CODE, 3),
            cityId = prefs.getString(KEY_CACHE_CITY, CyprusCities.nicosia.id) ?: CyprusCities.nicosia.id,
            fetchedAtMs = prefs.getLong(KEY_FETCHED, 0L),
        )
    }

    fun saveCache(snapshot: WeatherSnapshot) {
        prefs.edit()
            .putFloat(KEY_TEMP, snapshot.temperatureC.toFloat())
            .putInt(KEY_CODE, snapshot.weatherCode)
            .putString(KEY_CACHE_CITY, snapshot.cityId)
            .putLong(KEY_FETCHED, snapshot.fetchedAtMs)
            .apply()
    }

    companion object {
        private const val PREFS = "tv_home_weather"
        private const val KEY_CITY = "city_id"
        private const val KEY_FAHRENHEIT = "use_fahrenheit"
        private const val KEY_TEMP = "cache_temp_c"
        private const val KEY_CODE = "cache_code"
        private const val KEY_CACHE_CITY = "cache_city"
        private const val KEY_FETCHED = "cache_fetched_at"
    }
}
