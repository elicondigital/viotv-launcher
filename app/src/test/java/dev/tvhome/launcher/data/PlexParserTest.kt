package dev.tvhome.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlexParserTest {
    @Test
    fun parsesPlexJsonHubsAndMetadata() {
        val titles = PlexParser.parse(
            """
            {"MediaContainer":{"Hub":[{"title":"Continue Watching","Metadata":[
              {"ratingKey":"101","title":"Episode 2","grandparentTitle":"Show","type":"episode","parentIndex":2,"index":4,"thumb":"/library/metadata/101/thumb","year":2024,"summary":"Next","duration":3600000,"viewOffset":900000}
            ]}],"Metadata":[
              {"ratingKey":"202","title":"Recent Movie","type":"movie","thumb":"/library/metadata/202/thumb","year":2023}
            ]}}
            """.trimIndent(),
            serverUrl = "http://192.168.1.8:32400",
            token = "abc",
        )
        assertEquals(listOf("Show • S02E04", "Recent Movie"), titles.map { it.title })
        assertEquals("plex:101", titles[0].key)
        assertEquals(60, titles[0].runtimeMinutes)
        assertEquals(0.25f, titles[0].progress)
        assertTrue(titles[0].posterUrl!!.contains("X-Plex-Token=abc"))
        assertTrue(titles[0].posterUrl!!.contains("/photo/:/transcode"))
        assertTrue(titles[0].posterUrl!!.contains("width=220"))
        assertTrue(titles[0].posterUrl!!.contains("height=330"))
        assertTrue(titles[0].backdropUrl!!.contains("width=1280"))
        assertTrue(titles[0].backdropUrl!!.contains("height=720"))
        assertTrue(titles[0].posterUrl!!.startsWith("http://192.168.1.8:32400/photo/:/transcode"))
    }

    @Test
    fun parsesPlexXmlVideos() {
        val titles = PlexParser.parse(
            """
            <MediaContainer size="1">
              <Video ratingKey="55" title="Plex Film" year="2021" thumb="/library/metadata/55/thumb" summary="A film" duration="7200000"/>
            </MediaContainer>
            """.trimIndent(),
            serverUrl = "http://192.168.1.8:32400/",
            token = "xyz",
        )
        assertEquals(1, titles.size)
        assertEquals("Plex Film", titles[0].title)
        assertEquals("2021", titles[0].year)
        assertEquals(120, titles[0].runtimeMinutes)
        assertTrue(titles[0].posterUrl!!.contains("X-Plex-Token=xyz"))
        assertTrue(titles[0].posterUrl!!.contains("/photo/:/transcode"))
    }

    @Test
    fun parsesMovieAndShowLibrarySections() {
        val sections = PlexParser.parseSections(
            """
            {"MediaContainer":{"Directory":[
              {"key":"1","title":"Movies","type":"movie"},
              {"key":"2","title":"TV Shows","type":"show"},
              {"key":"3","title":"Music","type":"artist"}
            ]}}
            """.trimIndent(),
        )
        assertEquals(listOf("Movies", "TV Shows", "Music"), sections.map { it.title })
        assertEquals(listOf("movie", "show", "artist"), sections.map { it.type })
    }
}
