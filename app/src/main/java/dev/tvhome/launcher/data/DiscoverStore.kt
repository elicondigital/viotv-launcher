package dev.tvhome.launcher.data

import android.content.Context

class DiscoverStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadPrefs(): DiscoverPrefs {
        return DiscoverPrefs(
            tmdbApiKey = prefs.getString(KEY_TMDB, "").orEmpty(),
            tmdbReadToken = prefs.getString(KEY_TMDB_TOKEN, "").orEmpty(),
            plexUrl = prefs.getString(KEY_PLEX_URL, "").orEmpty(),
            plexToken = prefs.getString(KEY_PLEX_TOKEN, "").orEmpty(),
            plexServerName = prefs.getString(KEY_PLEX_NAME, "").orEmpty(),
            plexServers = PlexAuthParser.decodeServers(prefs.getString(KEY_PLEX_SERVERS, null)),
            plexAccountToken = prefs.getString(KEY_PLEX_ACCOUNT, "").orEmpty(),
        )
    }

    fun savePrefs(value: DiscoverPrefs) {
        prefs.edit()
            .putString(KEY_TMDB, value.tmdbApiKey.trim())
            .putString(KEY_TMDB_TOKEN, value.tmdbReadToken.trim())
            .putString(KEY_PLEX_URL, value.plexUrl.trim())
            .putString(KEY_PLEX_TOKEN, value.plexToken.trim())
            .putString(KEY_PLEX_NAME, value.plexServerName.trim())
            .putString(KEY_PLEX_SERVERS, PlexAuthParser.encodeServers(value.plexServers))
            .putString(KEY_PLEX_ACCOUNT, value.plexAccountToken.trim())
            .apply()
    }

    fun clientIdentifier(): String {
        val existing = prefs.getString(KEY_PLEX_CLIENT, null)
        if (!existing.isNullOrBlank()) return existing
        val created = java.util.UUID.randomUUID().toString()
        prefs.edit().putString(KEY_PLEX_CLIENT, created).apply()
        return created
    }

    fun connectPlex(server: PlexServer, servers: List<PlexServer>, accountToken: String = loadPrefs().plexAccountToken) {
        val current = loadPrefs()
        savePrefs(
            current.copy(
                plexUrl = server.uri,
                plexToken = server.accessToken,
                plexServerName = server.name,
                plexServers = servers,
                plexAccountToken = accountToken.ifBlank { current.plexAccountToken },
            ),
        )
    }

    fun selectPlexServer(server: PlexServer) {
        val current = loadPrefs()
        savePrefs(
            current.copy(
                plexUrl = server.uri,
                plexToken = server.accessToken,
                plexServerName = server.name,
            ),
        )
    }

    fun disconnectPlex() {
        val current = loadPrefs()
        savePrefs(
            current.copy(
                plexUrl = "",
                plexToken = "",
                plexServerName = "",
                plexServers = emptyList(),
                plexAccountToken = "",
            ),
        )
    }

    fun launchedContinue(): List<ContinueItem> = ContinueCodec.decode(prefs.getString(KEY_CONTINUE, null))

    fun saveLaunchedContinue(items: List<ContinueItem>) {
        prefs.edit().putString(KEY_CONTINUE, ContinueCodec.encode(items)).apply()
    }

    fun continueDismissed(): Set<String> = LibraryCodec.decodeKeys(prefs.getString(KEY_CONTINUE_DISMISSED, null))

    fun dismissContinue(id: String) {
        prefs.edit()
            .putString(KEY_CONTINUE_DISMISSED, LibraryCodec.encodeKeys(continueDismissed() + id))
            .putString(KEY_CONTINUE, ContinueCodec.encode(launchedContinue().filterNot { it.id == id }))
            .apply()
    }

    fun watchlist(): List<DiscoverTitle> = LibraryCodec.decodeTitles(prefs.getString(KEY_WATCHLIST, null))

    fun saveWatchlist(items: List<DiscoverTitle>) {
        prefs.edit().putString(KEY_WATCHLIST, LibraryCodec.encodeTitles(items)).apply()
    }

    fun seen(): Set<String> = LibraryCodec.decodeKeys(prefs.getString(KEY_SEEN, null))

    fun dismissed(): Set<String> = LibraryCodec.decodeKeys(prefs.getString(KEY_DISMISSED, null))

    fun markSeen(key: String) {
        prefs.edit()
            .putString(KEY_SEEN, LibraryCodec.encodeKeys(seen() + key))
            .putString(KEY_WATCHLIST, LibraryCodec.encodeTitles(watchlist().filterNot { it.key == key }))
            .apply()
    }

    fun markDismissed(key: String) {
        prefs.edit().putString(KEY_DISMISSED, LibraryCodec.encodeKeys(dismissed() + key)).apply()
    }

    fun toggleWatchlist(title: DiscoverTitle): Boolean {
        val current = watchlist().toMutableList()
        val exists = current.any { it.key == title.key }
        if (exists) {
            current.removeAll { it.key == title.key }
        } else {
            current.add(0, title)
        }
        saveWatchlist(current)
        return !exists
    }

    fun resetSeenAndDismissed() {
        prefs.edit().remove(KEY_SEEN).remove(KEY_DISMISSED).apply()
    }

    fun replaceSeen(keys: Set<String>) {
        prefs.edit().putString(KEY_SEEN, LibraryCodec.encodeKeys(keys)).apply()
    }

    fun replaceDismissed(keys: Set<String>) {
        prefs.edit().putString(KEY_DISMISSED, LibraryCodec.encodeKeys(keys)).apply()
    }

    fun replaceContinueDismissed(keys: Set<String>) {
        prefs.edit().putString(KEY_CONTINUE_DISMISSED, LibraryCodec.encodeKeys(keys)).apply()
    }

    companion object {
        private const val PREFS = "tv_home_discover"
        private const val KEY_TMDB = "tmdb_api_key"
        private const val KEY_TMDB_TOKEN = "tmdb_read_token"
        private const val KEY_PLEX_URL = "plex_url"
        private const val KEY_PLEX_TOKEN = "plex_token"
        private const val KEY_PLEX_NAME = "plex_server_name"
        private const val KEY_PLEX_SERVERS = "plex_servers"
        private const val KEY_PLEX_ACCOUNT = "plex_account_token"
        private const val KEY_PLEX_CLIENT = "plex_client_id"
        private const val KEY_WATCHLIST = "watchlist"
        private const val KEY_SEEN = "seen"
        private const val KEY_DISMISSED = "dismissed"
        private const val KEY_CONTINUE = "continue_launched"
        private const val KEY_CONTINUE_DISMISSED = "continue_dismissed"
    }
}
