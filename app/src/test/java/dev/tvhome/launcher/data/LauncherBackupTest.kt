package dev.tvhome.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherBackupTest {
    @Test
    fun backupRoundTripOmitsSecrets() {
        val backup = LauncherBackup(
            layout = LayoutState(
                rows = DefaultRows.builtIn + RowDef("custom_ab", "Cinema", builtIn = false),
                assignments = mapOf("com.netflix.ninja" to "streaming"),
                order = mapOf("streaming" to listOf("com.netflix.ninja")),
                hidden = setOf("com.hidden.app"),
                use24HourClock = true,
            ),
            watchlist = listOf(
                DiscoverTitle(key = "movie:1", tmdbId = 1, kind = MediaKind.Movie, title = "Dune"),
            ),
            continueWatching = listOf(
                ContinueItem(
                    id = "stream:Netflix:movie:1",
                    title = "Dune",
                    subtitle = "Netflix",
                    source = ContinueSource.Streaming,
                    service = StreamService.Netflix,
                ),
            ),
            seen = setOf("movie:9"),
            dismissed = setOf("tv:3"),
            continueDismissed = setOf("plex:1"),
            weatherCityId = "limassol",
            weatherFahrenheit = true,
            header = HeaderPrefs(dynamicBackdrops = false, showBtcWidget = true, showF1Widget = false),
        )
        val json = LauncherBackupCodec.encode(backup)
        assertFalse(LauncherBackupCodec.containsSecrets(json))
        assertFalse(json.contains("plexToken"))
        assertFalse(json.contains("accessToken"))
        val decoded = LauncherBackupCodec.decode(json)
        requireNotNull(decoded)
        assertEquals(1, decoded.version)
        assertEquals(listOf("Cinema"), decoded.layout.rows.filterNot { it.builtIn }.map { it.title })
        assertEquals(setOf("com.hidden.app"), decoded.layout.hidden)
        assertTrue(decoded.layout.use24HourClock)
        assertEquals(listOf("Dune"), decoded.watchlist.map { it.title })
        assertEquals(listOf("Dune"), decoded.continueWatching.map { it.title })
        assertEquals(setOf("movie:9"), decoded.seen)
        assertEquals("limassol", decoded.weatherCityId)
        assertTrue(decoded.weatherFahrenheit)
        assertFalse(decoded.header.dynamicBackdrops)
        assertFalse(decoded.header.showF1Widget)
    }
}
