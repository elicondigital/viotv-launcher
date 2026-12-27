package dev.tvhome.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DiscoverLibraryTest {
    private val dune = title("movie:1", "Dune")
    private val heat = title("movie:2", "Heat")
    private val dark = title("tv:3", "Dark")

    @Test
    fun seenAndNotInterestedAreRemovedAndRowsStayUnique() {
        val rows = DiscoverFilterLogic.visibleRows(
            listOf(
                DiscoverRow("hidden_gems", "Hidden Gems", listOf(dune, heat)),
                DiscoverRow("top_movies", "Top Rated Movies", listOf(dune, dark)),
            ),
            seen = setOf("movie:2"),
            dismissed = setOf("tv:3"),
        )
        assertEquals(listOf("Hidden Gems"), rows.map { it.title })
        assertEquals(listOf("Dune"), rows[0].titles.map { it.title })
    }

    @Test
    fun watchlistHidesSeenTitlesAndRoundTripsThroughCodec() {
        val encoded = LibraryCodec.encodeTitles(listOf(dune, heat))
        val decoded = LibraryCodec.decodeTitles(encoded)
        assertEquals(listOf("Dune", "Heat"), decoded.map { it.title })
        assertEquals("https://image.tmdb.org/t/p/w185/p.jpg", decoded[0].posterUrl)

        val visible = DiscoverFilterLogic.watchlistVisible(decoded, seen = setOf("movie:1"))
        assertEquals(listOf("Heat"), visible.map { it.title })

        val keys = LibraryCodec.decodeKeys(LibraryCodec.encodeKeys(setOf("movie:1", "tv:3")))
        assertEquals(setOf("movie:1", "tv:3"), keys)
    }

    @Test
    fun shuffleAlwaysMovesOffTheCurrentPage() {
        val random = Random(7)
        repeat(20) {
            val next = ShuffleLogic.nextPage(3, random)
            assertTrue(next in 1..ShuffleLogic.MAX_PAGE)
            assertFalse(next == 3)
        }
        val pages = ShuffleLogic.nextPages(mapOf("hidden_gems" to 1), random)
        assertEquals(ShuffleLogic.ROW_IDS.toSet(), pages.keys)
        pages.values.forEach { assertTrue(it in 1..ShuffleLogic.MAX_PAGE) }
    }

    @Test
    fun liveTvPrefersCytavisionAndGreekTv() {
        val apps = listOf(
            app("com.cytavision", "Cytavision"),
            app("com.greek.tv", "Greek TV & Radio"),
            app("com.netflix.ninja", "Netflix", DefaultRows.STREAMING),
        )
        assertEquals(listOf("Cytavision", "Greek TV & Radio"), LiveTvApps.pick(apps).map { it.label })
    }

    private fun title(key: String, name: String) = DiscoverTitle(
        key = key,
        tmdbId = key.substringAfter(":").toInt(),
        kind = if (key.startsWith("tv")) MediaKind.Series else MediaKind.Movie,
        title = name,
        posterPath = "/p.jpg",
        posterUrl = DiscoverConfig.posterUrl("/p.jpg"),
    )

    private fun app(pkg: String, label: String, row: String = DefaultRows.TV) = AppRecord(
        packageName = pkg,
        activityName = "$pkg.Main",
        label = label,
        isLeanback = true,
        hasBanner = true,
        autoRowId = row,
    )
}
