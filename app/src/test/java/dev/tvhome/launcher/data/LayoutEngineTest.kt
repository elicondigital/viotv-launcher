package dev.tvhome.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutEngineTest {
    private val youtube = app("com.google.android.youtube.tv", "YouTube", DefaultRows.STREAMING)
    private val netflix = app("com.netflix.ninja", "Netflix", DefaultRows.STREAMING)
    private val spotify = app("com.spotify.tv.android", "Spotify", DefaultRows.MUSIC)
    private val settings = app("com.android.tv.settings", "Settings", DefaultRows.UTILITIES)

    @Test
    fun emptyRowsAreHiddenAndAppsAreAlphabeticalByDefault() {
        val rows = LayoutEngine.visibleRows(LayoutEngine.defaults(), listOf(netflix, youtube, spotify))
        assertEquals(listOf("streaming", "music"), rows.map { it.row.id })
        assertEquals(listOf("Netflix", "YouTube"), rows[0].apps.map { it.label })
    }

    @Test
    fun hideRemovesAppAndUnhideRestoresIt() {
        val hidden = LayoutEngine.hide(LayoutEngine.defaults(), youtube.packageName)
        val hiddenRows = LayoutEngine.visibleRows(hidden, listOf(youtube, netflix))
        assertEquals(listOf("Netflix"), hiddenRows.single().apps.map { it.label })

        val restored = LayoutEngine.unhide(hidden, youtube.packageName)
        val restoredRows = LayoutEngine.visibleRows(restored, listOf(youtube, netflix))
        assertEquals(listOf("Netflix", "YouTube"), restoredRows.single().apps.map { it.label })
    }

    @Test
    fun moveRightPersistsCustomOrder() {
        val moved = LayoutEngine.moveRight(LayoutEngine.defaults(), listOf(netflix, youtube), netflix.packageName)
        val rows = LayoutEngine.visibleRows(moved, listOf(netflix, youtube))
        assertEquals(listOf("YouTube", "Netflix"), rows.single().apps.map { it.label })
    }

    @Test
    fun moveLeftPersistsCustomOrder() {
        val moved = LayoutEngine.moveLeft(LayoutEngine.defaults(), listOf(netflix, youtube), youtube.packageName)
        val rows = LayoutEngine.visibleRows(moved, listOf(netflix, youtube))
        assertEquals(listOf("YouTube", "Netflix"), rows.single().apps.map { it.label })
    }

    @Test
    fun moveToTvCategoryPersistsImmediately() {
        val moved = LayoutEngine.moveToRow(LayoutEngine.defaults(), youtube.packageName, DefaultRows.TV)
        val rows = LayoutEngine.visibleRows(moved, listOf(youtube, netflix))
        assertEquals(listOf(DefaultRows.TV, DefaultRows.STREAMING), rows.map { it.row.id })
        assertEquals(listOf("YouTube"), rows.first().apps.map { it.label })
    }

    @Test
    fun moveToCategoryOverridesAutoRow() {
        val moved = LayoutEngine.moveToRow(LayoutEngine.defaults(), youtube.packageName, DefaultRows.UTILITIES)
        val rows = LayoutEngine.visibleRows(moved, listOf(youtube, settings))
        assertEquals(listOf("utilities"), rows.map { it.row.id })
        assertTrue(rows.single().apps.any { it.packageName == youtube.packageName })
    }

    @Test
    fun customRowsCanBeCreatedRenamedAndDeleted() {
        var state = LayoutEngine.createRow(LayoutEngine.defaults(), "Kids", "custom_kids")
        state = LayoutEngine.renameRow(state, "custom_kids", "Family")
        state = LayoutEngine.moveToRow(state, youtube.packageName, "custom_kids")
        assertEquals("Family", state.rows.last().title)

        val visible = LayoutEngine.visibleRows(state, listOf(youtube))
        assertEquals("custom_kids", visible.single().row.id)

        state = LayoutEngine.deleteRow(state, "custom_kids")
        assertFalse(state.rows.any { it.id == "custom_kids" })
        val afterDelete = LayoutEngine.visibleRows(state, listOf(youtube))
        assertEquals(DefaultRows.STREAMING, afterDelete.single().row.id)
    }

    @Test
    fun resetLayoutKeepsClockPreference() {
        val customized = LayoutEngine.hide(
            LayoutEngine.setUse24HourClock(LayoutEngine.defaults(), true),
            youtube.packageName,
        )
        val reset = LayoutEngine.resetLayout(customized)
        assertTrue(reset.use24HourClock)
        assertTrue(reset.hidden.isEmpty())
        assertEquals(DefaultRows.builtIn, reset.rows)
    }

    @Test
    fun upgradeFromV1InsertsTvRowFirstAndRecategorizesUnassignedApps() {
        val v1Rows = listOf(
            RowDef(DefaultRows.STREAMING, "Streaming", builtIn = true),
            RowDef(DefaultRows.MUSIC, "Music", builtIn = true),
            RowDef(DefaultRows.GAMES, "Games", builtIn = true),
            RowDef(DefaultRows.UTILITIES, "Utilities", builtIn = true),
            RowDef(DefaultRows.OTHER, "Other", builtIn = true),
        )
        val v1 = LayoutEngine.defaults().copy(rows = v1Rows)
        val migrated = LayoutEngine.ensureBuiltInRows(v1)
        assertEquals(DefaultRows.TV, migrated.rows.first().id)

        val cytavision = app(
            "cy.com.cytavision.tv",
            "Cytavision",
            Categorizer.categorize("cy.com.cytavision.tv", "Cytavision", -1),
        )
        val greek = app(
            "com.example.greektv",
            "Greek TV & Radio",
            Categorizer.categorize("com.example.greektv", "Greek TV & Radio", -1),
        )
        val rows = LayoutEngine.visibleRows(migrated, listOf(cytavision, greek, youtube))
        assertEquals(DefaultRows.TV, rows.first().row.id)
        assertEquals(listOf("Cytavision", "Greek TV & Radio"), rows.first().apps.map { it.label })
        assertEquals(DefaultRows.STREAMING, rows[1].row.id)
    }

    @Test
    fun manualAssignmentsSurviveUpgradeRecategorization() {
        val cytavision = app("cy.com.cytavision.tv", "Cytavision", DefaultRows.TV)
        val assigned = LayoutEngine.moveToRow(LayoutEngine.defaults(), cytavision.packageName, DefaultRows.STREAMING)
        val rows = LayoutEngine.visibleRows(assigned, listOf(cytavision))
        assertEquals(DefaultRows.STREAMING, rows.single().row.id)
    }

    @Test
    fun pruneDropsUninstalledPackages() {
        val state = LayoutEngine.hide(
            LayoutEngine.moveToRow(LayoutEngine.defaults(), youtube.packageName, DefaultRows.OTHER),
            netflix.packageName,
        )
        val pruned = LayoutEngine.prune(state, setOf(spotify.packageName))
        assertTrue(pruned.hidden.isEmpty())
        assertTrue(pruned.assignments.isEmpty())
    }

    private fun app(packageName: String, label: String, autoRowId: String) = AppRecord(
        packageName = packageName,
        activityName = "$packageName.Main",
        label = label,
        isLeanback = true,
        hasBanner = true,
        autoRowId = autoRowId,
    )
}
