package dev.tvhome.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UniversalSearchTest {
    @Test
    fun mergePutsPlexFirstAndDropsDuplicateStreamingTitles() {
        val plex = SearchHit(
            title = DiscoverTitle(
                key = "plex:101",
                plexRatingKey = "101",
                kind = MediaKind.Plex,
                title = "Dune",
                year = "2021",
            ),
        )
        val streamingSame = SearchHit(
            title = DiscoverTitle(
                key = "movie:1",
                tmdbId = 1,
                kind = MediaKind.Movie,
                title = "Dune",
                year = "2021",
            ),
            providers = listOf(StreamService.Prime),
        )
        val streamingOther = SearchHit(
            title = DiscoverTitle(
                key = "movie:2",
                tmdbId = 2,
                kind = MediaKind.Movie,
                title = "Heat",
                year = "1995",
            ),
            providers = listOf(StreamService.Netflix),
        )
        val merged = SearchMerge.merge(listOf(plex), listOf(streamingSame, streamingOther))
        assertEquals(listOf("plex:101", "movie:2"), merged.map { it.title.key })
        assertEquals(listOf(StreamService.Plex), merged[0].providers)
        assertEquals(listOf(StreamService.Netflix), merged[1].providers)
    }

    @Test
    fun parseSearchMultiKeepsMoviesAndShows() {
        val titles = TmdbParser.parseSearchMulti(
            """
            {"results":[
              {"id":11,"media_type":"movie","title":"Dune","release_date":"2021-10-22","poster_path":"/p.jpg"},
              {"id":12,"media_type":"tv","name":"Dark","first_air_date":"2017-12-01"},
              {"id":13,"media_type":"person","name":"Someone"}
            ]}
            """.trimIndent(),
        )
        assertEquals(listOf("Dune", "Dark"), titles.map { it.title })
        assertEquals(listOf(MediaKind.Movie, MediaKind.Series), titles.map { it.kind })
        assertTrue(titles[0].posterUrl!!.contains("/w185/"))
    }
}
