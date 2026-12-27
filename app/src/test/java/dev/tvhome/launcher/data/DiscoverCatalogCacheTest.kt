package dev.tvhome.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class DiscoverCatalogCacheTest {
    @Test
    fun cacheRoundTripAndThirtyMinuteTtl() {
        val dir = createTempDirectory("discover-cache").toFile()
        try {
            val cache = DiscoverCatalogCache(dir)
            val rows = listOf(
                DiscoverRow(
                    id = "top_movies",
                    title = "Top Rated Movies",
                    titles = listOf(
                        DiscoverTitle(
                            key = "movie:1",
                            tmdbId = 1,
                            kind = MediaKind.Movie,
                            title = "Dune",
                            posterUrl = "https://image.tmdb.org/t/p/w185/p.jpg",
                        ),
                    ),
                ),
            )
            val savedAt = 1_000_000L
            cache.save(DiscoverFilter.Netflix, CachedDiscoverCatalog(rows, savedAt))
            val loaded = cache.load(DiscoverFilter.Netflix)
            assertNotNull(loaded)
            assertEquals(savedAt, loaded!!.savedAtMs)
            assertEquals(listOf("Dune"), loaded.rows.single().titles.map { it.title })
            assertTrue(DiscoverCatalogCodec.isFresh(savedAt, nowMs = savedAt + 10 * 60 * 1000L))
            assertFalse(DiscoverCatalogCodec.isFresh(savedAt, nowMs = savedAt + DiscoverCatalogCodec.TTL_MS))
            assertTrue(File(dir, "discover_netflix.json").isFile)
            cache.clear(DiscoverFilter.Netflix)
            assertEquals(null, cache.load(DiscoverFilter.Netflix))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun providerCachesStayIndependent() {
        val encoded = DiscoverCatalogCodec.encode(
            CachedDiscoverCatalog(
                rows = listOf(DiscoverRow("fresh", "New & Fresh in Cyprus")),
                savedAtMs = 42L,
            ),
        )
        val decoded = DiscoverCatalogCodec.decode(encoded)
        requireNotNull(decoded)
        assertEquals(42L, decoded.savedAtMs)
        assertEquals("fresh", decoded.rows.single().id)
        assertTrue(DiscoverCatalogCodec.isFresh(100L, nowMs = 100L + DiscoverCatalogCodec.TTL_MS - 1))
        assertFalse(DiscoverCatalogCodec.isFresh(100L, nowMs = 100L + DiscoverCatalogCodec.TTL_MS))
    }
}
