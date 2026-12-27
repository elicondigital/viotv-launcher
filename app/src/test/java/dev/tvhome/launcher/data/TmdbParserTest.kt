package dev.tvhome.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TmdbParserTest {
    @Test
    fun parsesMovieAndSeriesDiscoverPayloads() {
        val movies = TmdbParser.parseDiscover(
            """
            {"results":[
              {"id":550,"title":"Fight Club","overview":"Soap","poster_path":"/p.jpg","backdrop_path":"/b.jpg","release_date":"1999-10-15","vote_average":8.4},
              {"id":0,"title":"Broken"}
            ]}
            """.trimIndent(),
            MediaKind.Movie,
        )
        assertEquals(1, movies.size)
        assertEquals("movie:550", movies[0].key)
        assertEquals("Fight Club", movies[0].title)
        assertEquals("1999", movies[0].year)
        assertEquals("https://image.tmdb.org/t/p/w185/p.jpg", movies[0].posterUrl)
        assertEquals("https://image.tmdb.org/t/p/w500/b.jpg", movies[0].backdropUrl)

        val series = TmdbParser.parseDiscover(
            """{"results":[{"id":1396,"name":"Breaking Bad","first_air_date":"2008-01-20","poster_path":"/bb.jpg","vote_average":8.9}]}""",
            MediaKind.Series,
        )
        assertEquals("tv:1396", series.single().key)
        assertEquals("Breaking Bad", series.single().title)
        assertEquals("2008", series.single().year)
    }

    @Test
    fun parsesDetailsRuntimeAndGenres() {
        val details = TmdbParser.parseDetails(
            """{"id":550,"title":"Fight Club","runtime":139,"genres":[{"id":18,"name":"Drama"}],"release_date":"1999-10-15","vote_average":8.4}""",
            MediaKind.Movie,
        )
        requireNotNull(details)
        assertEquals(139, details.runtimeMinutes)
        assertEquals(listOf("Drama"), details.genres)
    }

    @Test
    fun cyprusWatchProvidersKeepNetflixPrimeAndAppleOnly() {
        val providers = TmdbParser.parseCyprusProviders(
            """
            {"id":550,"results":{
              "US":{"flatrate":[{"provider_id":8,"provider_name":"Netflix"}]},
              "CY":{"flatrate":[
                {"provider_id":8,"provider_name":"Netflix"},
                {"provider_id":119,"provider_name":"Amazon Prime Video"},
                {"provider_id":350,"provider_name":"Apple TV Plus"},
                {"provider_id":337,"provider_name":"Disney Plus"}
              ]}
            }}
            """.trimIndent(),
        )
        assertEquals(listOf(StreamService.Netflix, StreamService.Prime, StreamService.AppleTv), providers)
        assertTrue(TmdbParser.cyprusServices(listOf(9)).contains(StreamService.Prime))
        assertTrue(TmdbParser.parseCyprusProviders("""{"results":{"US":{"flatrate":[{"provider_id":8}]}}}""").isEmpty())
    }
}
