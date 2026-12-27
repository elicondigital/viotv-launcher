package dev.tvhome.launcher.data

enum class HomeTab { Apps, Discover, Watchlist }

enum class MediaKind { Movie, Series, Plex }

enum class StreamService(
    val label: String,
    val providerIds: Set<Int>,
    val packageName: String,
) {
    Netflix("Netflix", setOf(8), "com.netflix.ninja"),
    Prime("Prime Video", setOf(9, 119), "com.amazon.amazonvideo.livingroom"),
    AppleTv("Apple TV+", setOf(350), "com.apple.atve.androidtv.appletv"),
    Plex("Plex", emptySet(), "com.plexapp.android"),
}

enum class DiscoverFilter { All, Netflix, Prime, AppleTv, Plex }

@androidx.compose.runtime.Immutable
data class DiscoverTitle(
    val key: String,
    val tmdbId: Int? = null,
    val plexRatingKey: String? = null,
    val kind: MediaKind,
    val title: String,
    val year: String? = null,
    val overview: String = "",
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val voteAverage: Double? = null,
    val runtimeMinutes: Int? = null,
    val genres: List<String> = emptyList(),
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val progress: Float? = null,
    val subtitle: String? = null,
)

@androidx.compose.runtime.Immutable
data class DiscoverRow(
    val id: String,
    val title: String,
    val titles: List<DiscoverTitle> = emptyList(),
    val liveApps: List<AppRecord> = emptyList(),
)

@androidx.compose.runtime.Immutable
data class DiscoverPrefs(
    val tmdbApiKey: String = "",
    val tmdbReadToken: String = "",
    val plexUrl: String = "",
    val plexToken: String = "",
    val plexServerName: String = "",
    val plexServers: List<PlexServer> = emptyList(),
    val plexAccountToken: String = "",
) {
    val plexConfigured: Boolean
        get() = plexUrl.isNotBlank() && plexToken.isNotBlank()
}

@androidx.compose.runtime.Immutable
data class TitleDetail(
    val title: DiscoverTitle,
    val providers: List<StreamService> = emptyList(),
    val inWatchlist: Boolean = false,
    val loading: Boolean = false,
)

object DiscoverConfig {
    val WATCH_REGION: String
        get() = dev.tvhome.launcher.BuildConfig.WATCH_REGION.ifBlank { "CY" }
    const val POSTER_BASE = "https://image.tmdb.org/t/p/w185"
    const val BACKDROP_BASE = "https://image.tmdb.org/t/p/w500"
    const val NETFLIX = 8
    const val PRIME = 119
    const val PRIME_ALT = 9
    const val APPLE_TV = 350

    fun posterUrl(path: String?): String? {
        if (path.isNullOrBlank()) return null
        return if (path.startsWith("http")) path else POSTER_BASE + path
    }

    fun backdropUrl(path: String?): String? {
        if (path.isNullOrBlank()) return null
        return if (path.startsWith("http")) path else BACKDROP_BASE + path
    }

    fun providerQuery(filter: DiscoverFilter): String {
        return when (filter) {
            DiscoverFilter.Netflix -> NETFLIX.toString()
            DiscoverFilter.Prime -> "$PRIME|$PRIME_ALT"
            DiscoverFilter.AppleTv -> APPLE_TV.toString()
            DiscoverFilter.All, DiscoverFilter.Plex -> "$NETFLIX|$PRIME|$PRIME_ALT|$APPLE_TV"
        }
    }
}
