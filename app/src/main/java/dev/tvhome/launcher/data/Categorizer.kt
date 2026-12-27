package dev.tvhome.launcher.data

/**
 * Maps an installed app onto a default home row using package/label heuristics
 * first, then [android.content.pm.ApplicationInfo.category].
 */
object Categorizer {
    const val CATEGORY_UNDEFINED = -1
    const val CATEGORY_GAME = 0
    const val CATEGORY_AUDIO = 1
    const val CATEGORY_VIDEO = 2
    const val CATEGORY_IMAGE = 3
    const val CATEGORY_SOCIAL = 4
    const val CATEGORY_NEWS = 5
    const val CATEGORY_MAPS = 6
    const val CATEGORY_PRODUCTIVITY = 7
    const val CATEGORY_ACCESSIBILITY = 8

    private val tvHints = listOf(
        "cytavision",
        "cyta",
        "greek tv",
        "greektv",
        "greek.tv",
        "greekradio",
        "greek radio",
        "greek.radio",
        "iptv",
        "live tv",
        "livetv",
        "live.tv",
        "tivimate",
        "ottnavigator",
        "ott navigator",
        "televizo",
        "sparkle.tv",
        "livechannels",
        "live channels",
        "pluto",
        "sling",
        "fubo",
        "molotov",
        "tvheadend",
        "perfect player",
        "perfectplayer",
        "stbemu",
        "smart iptv",
        "siptv",
    )

    private val musicHints = listOf(
        "youtube.music",
        "youtubemusic",
        "spotify",
        "tidal",
        "deezer",
        "pandora",
        "soundcloud",
        "plexamp",
        "amazon.mp3",
        "apple.android.music",
        "apple.music",
        "qobuz",
        "iheartradio",
        "tunein",
        "sirius",
        "audible",
        "podcast",
        "music",
    )

    private val gameHints = listOf(
        "retroarch",
        "steamlink",
        "steam.link",
        "valvesoftware.steam",
        "moonlight",
        "limelight",
        "nvidia.geforce",
        "nvidia.tegrazone",
        "xbox",
        "playstation",
        "ppsspp",
        "dolphin",
        "aethersx2",
        "nethersx2",
        "lemuroid",
        "drastic",
        "citra",
        "yuzu",
        "sudachi",
        "skyline",
        "mame",
        "emulator",
        "classicboy",
        "retro",
        "game",
    )

    private val streamingHints = listOf(
        "smarttube",
        "liskovsoft",
        "youtube",
        "netflix",
        "amazonvideo",
        "amazon.avod",
        "amazon.firetv",
        "disney",
        "disneyplus",
        "apple.atve",
        "appletv",
        "hbomax",
        "hbo.max",
        "com.hbo",
        "com.wbd",
        "wbd.stream",
        "plexapp",
        "plex.android",
        "jellyfin",
        "emby",
        "stremio",
        "kodi",
        "xbmc",
        "videolan",
        "vlc",
        "twitch",
        "hulu",
        "peacock",
        "paramount",
        "crunchyroll",
        "tubi",
        "dazn",
        "britbox",
        "mubi",
        "haystack",
        "iplayer",
        "itvx",
        "nowtv",
        "showtime",
        "starz",
        "espn",
        "discovery",
        "max.android",
        "google.android.videos",
        "google.android.youtube.tv",
        "cinema",
        "movie",
        "video",
    )

    private val utilityHints = listOf(
        "settings",
        "filemanager",
        "file.manager",
        "documentsui",
        "estrongs",
        "ghisler",
        "fx.file",
        "solidexplorer",
        "cx.file",
        "browser",
        "chrome",
        "firefox",
        "mozilla",
        "opera",
        "brave",
        "emmx",
        "silk",
        "downloader",
        "aptoide",
        "fdroid",
        "aurora.store",
        "packageinstaller",
        "sideload",
        "sendfiles",
        "wifi",
        "speedtest",
        "vending",
        "play.store",
        "weather",
        "calculator",
        "keyboard",
        "leanback.ime",
    )

    fun categorize(packageName: String, label: String, androidCategory: Int): String {
        val key = "$packageName $label".lowercase()

        if (matches(key, tvHints)) return DefaultRows.TV
        if (matches(key, musicHints)) return DefaultRows.MUSIC
        if (matches(key, gameHints)) return DefaultRows.GAMES
        if (matches(key, streamingHints)) return DefaultRows.STREAMING
        if (matches(key, utilityHints)) return DefaultRows.UTILITIES

        return when (androidCategory) {
            CATEGORY_GAME -> DefaultRows.GAMES
            CATEGORY_AUDIO -> DefaultRows.MUSIC
            CATEGORY_VIDEO -> DefaultRows.STREAMING
            CATEGORY_PRODUCTIVITY,
            CATEGORY_MAPS,
            CATEGORY_ACCESSIBILITY,
            -> DefaultRows.UTILITIES
            CATEGORY_NEWS,
            CATEGORY_SOCIAL,
            CATEGORY_IMAGE,
            -> DefaultRows.OTHER
            else -> DefaultRows.OTHER
        }
    }

    private fun matches(haystack: String, needles: List<String>): Boolean {
        return needles.any { haystack.contains(it) }
    }
}
