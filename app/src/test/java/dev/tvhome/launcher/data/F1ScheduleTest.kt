package dev.tvhome.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class F1ScheduleTest {
    private val sample = """
        {"MRData":{"RaceTable":{"season":"2026","Races":[
          {"season":"2026","raceName":"Australian Grand Prix","date":"2026-03-08","time":"04:00:00Z",
           "Circuit":{"Location":{"locality":"Melbourne","country":"Australia"}}},
          {"season":"2026","raceName":"Abu Dhabi Grand Prix","date":"2026-12-06","time":"13:00:00Z",
           "Circuit":{"Location":{"locality":"Abu Dhabi","country":"UAE"}}}
        ]}}}
    """.trimIndent()

    private val nextYear = """
        {"MRData":{"RaceTable":{"season":"2027","Races":[
          {"season":"2027","raceName":"Australian Grand Prix","date":"2027-03-07","time":"04:00:00Z",
           "Circuit":{"Location":{"locality":"Melbourne","country":"Australia"}}}
        ]}}}
    """.trimIndent()

    @Test
    fun countdownUsesDaysHoursAndRaceDay() {
        val races = F1Parser.parseRaces(sample)
        val australia = races.first()
        assertEquals("F1: Melbourne · 72d", F1Parser.countdownLabel(australia, Instant.parse("2025-12-26T04:00:00Z")))
        assertEquals("F1: Melbourne · 4h 20m", F1Parser.countdownLabel(australia, Instant.parse("2026-03-07T23:40:00Z")))
        assertEquals("F1: Race Day", F1Parser.countdownLabel(australia, Instant.parse("2026-03-08T01:00:00Z")))
    }

    @Test
    fun offSeasonRollsToNextYearWhenCurrentRacesAreOver() {
        val current = F1Parser.parseRaces(sample)
        val now = Instant.parse("2026-12-27T12:00:00Z")
        assertNull(F1Parser.nextRace(current, now))
        val upcoming = F1Parser.nextRace(F1Parser.parseRaces(nextYear), now)
        requireNotNull(upcoming)
        assertEquals(2027, upcoming.season)
        assertTrue(F1Parser.countdownLabel(upcoming, now).startsWith("F1: Melbourne · "))
        assertTrue(F1Parser.countdownLabel(upcoming, now).endsWith("d"))
    }
}
