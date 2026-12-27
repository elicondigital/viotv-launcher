package dev.tvhome.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CategorizerTest {
    @Test
    fun streamingHeuristicsCatchPopularTvApps() {
        assertEquals(DefaultRows.STREAMING, Categorizer.categorize("com.google.android.youtube.tv", "YouTube", -1))
        assertEquals(DefaultRows.STREAMING, Categorizer.categorize("org.smarttube.stable", "SmartTube", -1))
        assertEquals(DefaultRows.STREAMING, Categorizer.categorize("com.netflix.ninja", "Netflix", -1))
        assertEquals(DefaultRows.STREAMING, Categorizer.categorize("com.amazon.amazonvideo.livingroom", "Prime Video", -1))
        assertEquals(DefaultRows.STREAMING, Categorizer.categorize("com.disney.disneyplus", "Disney+", -1))
        assertEquals(DefaultRows.STREAMING, Categorizer.categorize("com.apple.atve.androidtv.appletv", "Apple TV", -1))
        assertEquals(DefaultRows.STREAMING, Categorizer.categorize("com.wbd.stream", "Max", -1))
        assertEquals(DefaultRows.STREAMING, Categorizer.categorize("com.plexapp.android", "Plex", -1))
        assertEquals(DefaultRows.STREAMING, Categorizer.categorize("org.jellyfin.androidtv", "Jellyfin", -1))
        assertEquals(DefaultRows.STREAMING, Categorizer.categorize("com.stremio.one", "Stremio", -1))
        assertEquals(DefaultRows.STREAMING, Categorizer.categorize("org.xbmc.kodi", "Kodi", -1))
        assertEquals(DefaultRows.STREAMING, Categorizer.categorize("org.videolan.vlc", "VLC", -1))
        assertEquals(DefaultRows.STREAMING, Categorizer.categorize("tv.twitch.android.app", "Twitch", -1))
    }

    @Test
    fun musicHeuristicsWinOverGenericYoutubeMatch() {
        assertEquals(DefaultRows.MUSIC, Categorizer.categorize("com.google.android.apps.youtube.music", "YouTube Music", -1))
        assertEquals(DefaultRows.MUSIC, Categorizer.categorize("com.spotify.tv.android", "Spotify", -1))
        assertEquals(DefaultRows.MUSIC, Categorizer.categorize("com.aspiro.tidal", "Tidal", -1))
    }

    @Test
    fun gamesAndUtilitiesAreDetected() {
        assertEquals(DefaultRows.GAMES, Categorizer.categorize("com.retroarch.aarch64", "RetroArch", -1))
        assertEquals(DefaultRows.GAMES, Categorizer.categorize("com.valvesoftware.steamlink", "Steam Link", -1))
        assertEquals(DefaultRows.GAMES, Categorizer.categorize("com.limelight.noir", "Moonlight", -1))
        assertEquals(DefaultRows.UTILITIES, Categorizer.categorize("com.android.tv.settings", "Settings", -1))
        assertEquals(DefaultRows.UTILITIES, Categorizer.categorize("com.android.chrome", "Chrome", -1))
        assertEquals(DefaultRows.UTILITIES, Categorizer.categorize("com.estrongs.android.pop", "ES File Explorer", -1))
    }

    @Test
    fun androidCategoryIsUsedWhenHeuristicsMiss() {
        assertEquals(DefaultRows.GAMES, Categorizer.categorize("com.example.arcade", "Arcade", Categorizer.CATEGORY_GAME))
        assertEquals(DefaultRows.MUSIC, Categorizer.categorize("com.example.radio", "Radio", Categorizer.CATEGORY_AUDIO))
        assertEquals(DefaultRows.STREAMING, Categorizer.categorize("com.example.player", "Player", Categorizer.CATEGORY_VIDEO))
        assertEquals(DefaultRows.UTILITIES, Categorizer.categorize("com.example.office", "Office", Categorizer.CATEGORY_PRODUCTIVITY))
        assertEquals(DefaultRows.OTHER, Categorizer.categorize("com.example.unknown", "Unknown", Categorizer.CATEGORY_UNDEFINED))
    }

    @Test
    fun cytavisionAndGreekTvGoToTvSection() {
        assertEquals(DefaultRows.TV, Categorizer.categorize("cy.com.cytavision.tv", "Cytavision", -1))
        assertEquals(DefaultRows.TV, Categorizer.categorize("com.cyta.mobile", "Cyta", -1))
        assertEquals(DefaultRows.TV, Categorizer.categorize("com.example.player", "Cytavision", -1))
        assertEquals(DefaultRows.TV, Categorizer.categorize("com.greektv.android", "Greek TV", -1))
        assertEquals(DefaultRows.TV, Categorizer.categorize("com.example.radio", "Greek TV & Radio", -1))
        assertEquals(DefaultRows.TV, Categorizer.categorize("tv.greek.player", "Greek TV", -1))
        assertEquals(DefaultRows.TV, Categorizer.categorize("com.example.radio", "Greek Radio", -1))
        assertEquals(DefaultRows.TV, Categorizer.categorize("ar.tvplayer.tv", "TiviMate", -1))
        assertEquals(DefaultRows.TV, Categorizer.categorize("com.example.iptv", "IPTV Smarters", -1))
    }
}
