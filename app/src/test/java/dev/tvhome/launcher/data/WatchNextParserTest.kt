package dev.tvhome.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WatchNextParserTest {
    @Test
    fun parsesWatchNextProgramAndProgress() {
        val item = WatchNextParser.fromMap(
            mapOf(
                WatchNextParser.COL_ID to 42L,
                WatchNextParser.COL_TITLE to "Episode 3",
                WatchNextParser.COL_PACKAGE to "com.netflix.ninja",
                WatchNextParser.COL_INTENT to "intent:#Intent;action=android.intent.action.VIEW;end",
                WatchNextParser.COL_POSTER to "content://art/42",
                WatchNextParser.COL_DURATION to 3_600_000L,
                WatchNextParser.COL_POSITION to 900_000L,
                WatchNextParser.COL_ENGAGEMENT to 1000L,
            ),
            sourceLabel = "Netflix",
        )
        requireNotNull(item)
        assertEquals(42L, item.id)
        assertEquals("Episode 3", item.title)
        assertEquals("Netflix", item.sourceLabel)
        assertEquals(0.25f, item.progress)
    }

    @Test
    fun rejectsRowsWithoutTitleOrId() {
        assertNull(WatchNextParser.fromMap(mapOf(WatchNextParser.COL_TITLE to "No id"), "TV"))
        assertNull(WatchNextParser.fromMap(mapOf(WatchNextParser.COL_ID to 1L), "TV"))
    }

    @Test
    fun dismissedProgramsAreHiddenAndNewestStayFirst() {
        val older = item(1, "Older", 10)
        val newer = item(2, "Newer", 20)
        val dismissed = item(3, "Gone", 30)
        val visible = WatchNextParser.visible(listOf(older, newer, dismissed), setOf(3L))
        assertEquals(listOf("Newer", "Older"), visible.map { it.title })
    }

    private fun item(id: Long, title: String, engagement: Long) = WatchNextItem(
        id = id,
        title = title,
        packageName = "pkg",
        sourceLabel = "App",
        intentUri = null,
        posterUri = null,
        durationMs = 0,
        positionMs = 0,
        engagementMs = engagement,
    )
}
