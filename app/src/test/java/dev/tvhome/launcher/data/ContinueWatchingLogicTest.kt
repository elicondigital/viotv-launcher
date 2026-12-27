package dev.tvhome.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ContinueWatchingLogicTest {
    @Test
    fun mergesPlexThenLaunchedThenWatchNextAndDedupes() {
        val plex = ContinueWatchingLogic.plexItem(plexTitle("101", "Show • S02E04"))
        val launchedNewer = ContinueWatchingLogic.streamingItem(movie("movie:1", "Dune"), StreamService.Netflix, 20)
        val launchedOlder = ContinueWatchingLogic.streamingItem(movie("movie:2", "Heat"), StreamService.Prime, 10)
        val watch = ContinueWatchingLogic.watchNextItem(
            WatchNextItem(9, "Episode 3", "com.netflix.ninja", "Netflix", null, null, 100, 20, 5),
        )
        val merged = ContinueWatchingLogic.merge(
            plex = listOf(plex, plex),
            launched = listOf(launchedOlder, launchedNewer),
            watchNext = listOf(watch),
            dismissed = emptySet(),
            seen = emptySet(),
        )
        assertEquals(listOf("Show • S02E04", "Dune", "Heat", "Episode 3"), merged.map { it.title })
    }

    @Test
    fun dismissedAndSeenItemsStayOutOfTheQueue() {
        val plex = ContinueWatchingLogic.plexItem(plexTitle("101", "Show • S02E04"))
        val launched = ContinueWatchingLogic.streamingItem(movie("movie:1", "Dune"), StreamService.Netflix, 20)
        val merged = ContinueWatchingLogic.merge(
            plex = listOf(plex),
            launched = listOf(launched),
            watchNext = emptyList(),
            dismissed = setOf(plex.id),
            seen = setOf("movie:1"),
        )
        assertEquals(emptyList<ContinueItem>(), merged)
    }

    @Test
    fun recordLaunchPutsNewestFirstAndCapsAtTwenty() {
        var queue = emptyList<ContinueItem>()
        repeat(22) { index ->
            queue = ContinueWatchingLogic.recordLaunch(
                queue,
                ContinueWatchingLogic.streamingItem(movie("movie:$index", "Title $index"), StreamService.AppleTv, index.toLong()),
            )
        }
        assertEquals(20, queue.size)
        assertEquals("Title 21", queue.first().title)
        assertFalse(queue.any { it.title == "Title 0" })
        val encoded = ContinueCodec.decode(ContinueCodec.encode(queue))
        assertEquals(queue.map { it.id }, encoded.map { it.id })
    }

    private fun plexTitle(id: String, title: String) = DiscoverTitle(
        key = "plex:$id",
        plexRatingKey = id,
        kind = MediaKind.Plex,
        title = title,
        posterUrl = "http://192.168.1.8:32400/library/metadata/$id/thumb?X-Plex-Token=abc",
        progress = 0.4f,
        subtitle = "Plex",
    )

    private fun movie(key: String, title: String) = DiscoverTitle(
        key = key,
        tmdbId = key.substringAfter(":").toInt(),
        kind = MediaKind.Movie,
        title = title,
        posterUrl = "https://image.tmdb.org/t/p/w342/p.jpg",
    )
}
