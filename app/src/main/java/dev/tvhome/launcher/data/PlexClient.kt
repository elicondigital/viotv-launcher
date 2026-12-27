package dev.tvhome.launcher.data

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class PlexCatalog(
    val rows: List<DiscoverRow>,
    val continueWatching: List<DiscoverTitle>,
    val status: String?,
    val reachable: Boolean,
)

data class PlexSection(
    val key: String,
    val title: String,
    val type: String,
)

object PlexClient {
    fun continueWatching(prefs: DiscoverPrefs): List<DiscoverTitle> {
        if (!prefs.plexConfigured) return emptyList()
        return fetchTitles(prefs, "/hubs/continueWatching").ifEmpty { fetchTitles(prefs, "/library/onDeck") }
    }

    fun recentlyAdded(prefs: DiscoverPrefs): List<DiscoverTitle> {
        if (!prefs.plexConfigured) return emptyList()
        return fetchTitles(prefs, "/library/recentlyAdded?X-Plex-Container-Size=25")
    }

    fun loadRows(prefs: DiscoverPrefs): List<DiscoverTitle> {
        if (!prefs.plexConfigured) return emptyList()
        return (continueWatching(prefs) + recentlyAdded(prefs)).distinctBy { it.key }
    }

    fun searchAll(prefs: DiscoverPrefs, query: String): List<DiscoverTitle> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        val servers = prefs.plexServers.ifEmpty {
            if (prefs.plexConfigured) {
                listOf(
                    PlexServer(
                        name = prefs.plexServerName.ifBlank { "Plex" },
                        clientIdentifier = "current",
                        owned = true,
                        accessToken = prefs.plexToken,
                        uri = prefs.plexUrl,
                    ),
                )
            } else {
                emptyList()
            }
        }
        return servers.flatMap { server -> search(server, trimmed) }.distinctBy { it.key }
    }

    fun search(server: PlexServer, query: String): List<DiscoverTitle> {
        if (server.uri.isBlank() || server.accessToken.isBlank()) return emptyList()
        val encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8.name())
        val prefs = DiscoverPrefs(plexUrl = server.uri, plexToken = server.accessToken)
        val hubs = fetchTitles(prefs, "/hubs/search?query=$encoded&limit=8")
        if (hubs.isNotEmpty()) return hubs
        return fetchTitles(prefs, "/search?query=$encoded")
    }

    fun loadCatalog(prefs: DiscoverPrefs): PlexCatalog {
        if (!prefs.plexConfigured) {
            return PlexCatalog(emptyList(), emptyList(), null, reachable = true)
        }
        val serverName = prefs.plexServerName.ifBlank { "Plex" }
        val reachable = PlexAuthClient.probe(prefs.plexUrl, prefs.plexToken)
        if (!reachable) {
            return PlexCatalog(
                rows = emptyList(),
                continueWatching = emptyList(),
                status = "Could not reach $serverName",
                reachable = false,
            )
        }
        val continueTitles = continueWatching(prefs)
        val recent = recentlyAdded(prefs)
        val sections = PlexParser.parseSections(fetchBody(prefs, "/library/sections").orEmpty())
            .filter { it.type.equals("movie", ignoreCase = true) || it.type.equals("show", ignoreCase = true) }
            .take(4)
        val rows = mutableListOf<DiscoverRow>()
        if (continueTitles.isNotEmpty()) {
            rows += DiscoverRow(id = "plex_continue", title = "Continue Watching", titles = continueTitles)
        }
        if (recent.isNotEmpty()) {
            rows += DiscoverRow(id = "plex_recent", title = "Recently Added", titles = recent)
        }
        sections.forEach { section ->
            val titles = fetchTitles(
                prefs,
                "/library/sections/${section.key}/recentlyAdded?X-Plex-Container-Size=20",
            ).ifEmpty {
                fetchTitles(
                    prefs,
                    "/library/sections/${section.key}/all?sort=addedAt:desc&X-Plex-Container-Size=20",
                )
            }
            if (titles.isNotEmpty()) {
                rows += DiscoverRow(
                    id = "plex_section_${section.key}",
                    title = section.title,
                    titles = titles,
                )
            }
        }
        return PlexCatalog(
            rows = rows,
            continueWatching = continueTitles,
            status = "Connected to $serverName",
            reachable = true,
        )
    }

    private fun fetchTitles(prefs: DiscoverPrefs, pathAndQuery: String): List<DiscoverTitle> {
        val body = fetchBody(prefs, pathAndQuery) ?: return emptyList()
        val base = prefs.plexUrl.trim().trimEnd('/')
        return PlexParser.parse(body, base, prefs.plexToken.trim())
    }

    private fun fetchBody(prefs: DiscoverPrefs, pathAndQuery: String): String? {
        val base = prefs.plexUrl.trim().trimEnd('/')
        val path = if (pathAndQuery.startsWith("/")) pathAndQuery else "/$pathAndQuery"
        val connection = (URL("$base$path").openConnection() as HttpURLConnection).apply {
            connectTimeout = 6_000
            readTimeout = 6_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            setRequestProperty("X-Plex-Token", prefs.plexToken.trim())
        }
        return try {
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }
}
