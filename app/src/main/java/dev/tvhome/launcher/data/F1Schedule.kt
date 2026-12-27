package dev.tvhome.launcher.data

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeParseException

data class F1Race(
    val name: String,
    val locality: String,
    val country: String,
    val start: Instant,
    val season: Int,
)

data class F1Countdown(
    val race: F1Race,
    val label: String,
)

object F1Parser {
    fun parseRaces(body: String): List<F1Race> {
        return runCatching {
            val table = JSONObject(body).getJSONObject("MRData").getJSONObject("RaceTable")
            val season = table.optString("season").toIntOrNull() ?: 0
            val races = table.optJSONArray("Races") ?: return emptyList()
            buildList {
                for (i in 0 until races.length()) {
                    val item = races.optJSONObject(i) ?: continue
                    val date = item.optString("date")
                    if (date.isBlank()) continue
                    val start = parseStart(date, item.optString("time")) ?: continue
                    val location = item.optJSONObject("Circuit")?.optJSONObject("Location")
                    val locality = location?.optString("locality").orEmpty()
                    val country = location?.optString("country").orEmpty()
                    val name = item.optString("raceName").ifBlank { locality.ifBlank { country } }
                    add(
                        F1Race(
                            name = name,
                            locality = locality.ifBlank { country.ifBlank { name } },
                            country = country,
                            start = start,
                            season = item.optString("season").toIntOrNull() ?: season,
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun nextRace(races: List<F1Race>, now: Instant): F1Race? {
        return races.filter { !it.start.isBefore(now.minus(Duration.ofHours(3))) }
            .minByOrNull { it.start }
    }

    fun countdownLabel(race: F1Race, now: Instant): String {
        val place = shortPlace(race)
        val raceDate = race.start.atZone(ZoneOffset.UTC).toLocalDate()
        val today = now.atZone(ZoneOffset.UTC).toLocalDate()
        if (raceDate == today) return "F1: Race Day"
        val remaining = Duration.between(now, race.start)
        if (remaining.isNegative || remaining.isZero) return "F1: Race Day"
        val days = remaining.toDays()
        if (days >= 1) return "F1: $place · ${days}d"
        val hours = remaining.toHours()
        val minutes = remaining.minusHours(hours).toMinutes()
        return "F1: $place · ${hours}h ${minutes}m"
    }

    fun shortPlace(race: F1Race): String {
        val raw = race.locality.ifBlank { race.country }.ifBlank { race.name }
        return raw.replace(" Grand Prix", "", ignoreCase = true).trim().ifBlank { race.name }
    }

    private fun parseStart(date: String, time: String): Instant? {
        return try {
            val localDate = LocalDate.parse(date)
            val localTime = if (time.isBlank()) {
                LocalTime.MIDNIGHT
            } else {
                LocalTime.parse(time.removeSuffix("Z"))
            }
            localDate.atTime(localTime).toInstant(ZoneOffset.UTC)
        } catch (_: DateTimeParseException) {
            null
        }
    }
}

object F1Client {
    fun fetchRaw(path: String): String? = get("https://api.jolpi.ca/ergast/f1/$path")

    fun fetchSchedule(year: Int): List<F1Race> {
        val current = fetchRaw("current.json")?.let(F1Parser::parseRaces).orEmpty()
        if (current.isNotEmpty()) return current
        return fetchRaw("$year.json")?.let(F1Parser::parseRaces).orEmpty()
    }

    fun fetchYear(year: Int): List<F1Race> {
        return fetchRaw("$year.json")?.let(F1Parser::parseRaces).orEmpty()
    }

    private fun get(url: String): String? {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "TVHomeLauncher/2.3")
        }
        return try {
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }
}
