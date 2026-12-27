package dev.tvhome.launcher.data

import org.json.JSONArray
import org.json.JSONObject

data class PlexPin(
    val id: Long,
    val code: String,
    val authToken: String? = null,
    val expiresIn: Int = 900,
)

@androidx.compose.runtime.Immutable
data class PlexConnection(
    val uri: String,
    val local: Boolean,
    val relay: Boolean,
    val protocol: String,
)

@androidx.compose.runtime.Immutable
data class PlexServer(
    val name: String,
    val clientIdentifier: String,
    val owned: Boolean,
    val accessToken: String,
    val uri: String,
    val connections: List<PlexConnection> = emptyList(),
) {
    val displayName: String
        get() = if (owned) name else "$name (Shared)"
}

data class PlexResolveResult(
    val server: PlexServer,
    val reachable: Boolean,
)

object PlexAuthParser {
    fun parsePin(body: String): PlexPin? {
        return runCatching {
            val obj = JSONObject(body)
            val id = obj.optLong("id", 0L)
            val code = obj.optString("code").trim()
            if (id <= 0L || code.isBlank()) return null
            val token = obj.optString("authToken").takeIf { it.isNotBlank() && it != "null" }
            PlexPin(
                id = id,
                code = code,
                authToken = token,
                expiresIn = obj.optInt("expiresIn", 900),
            )
        }.getOrNull()
    }

    fun parseServers(body: String, accountToken: String): List<PlexServer> {
        val array = runCatching { JSONArray(body) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val device = array.optJSONObject(i) ?: continue
                val provides = device.optString("provides")
                if (!provides.split(',').any { it.trim().equals("server", ignoreCase = true) }) continue
                val connections = parseConnections(device.optJSONArray("connections"))
                val owned = parseOwned(device)
                val uri = pickConnection(connections, owned) ?: continue
                val resourceToken = device.optString("accessToken").trim()
                val token = resourceToken.ifBlank { accountToken }
                if (token.isBlank()) continue
                val name = device.optString("name").ifBlank { "Plex Server" }
                val id = device.optString("clientIdentifier").ifBlank { name }
                add(
                    PlexServer(
                        name = name,
                        clientIdentifier = id,
                        owned = owned,
                        accessToken = token,
                        uri = uri.trimEnd('/'),
                        connections = connections,
                    ),
                )
            }
        }
    }

    fun pickServer(servers: List<PlexServer>): PlexServer? {
        return servers.firstOrNull { it.owned } ?: servers.firstOrNull()
    }

    fun pickReachable(results: List<PlexResolveResult>): PlexServer? {
        return results.firstOrNull { it.reachable && it.server.owned }?.server
            ?: results.firstOrNull { it.reachable }?.server
            ?: results.firstOrNull()?.server
    }

    fun orderedConnections(owned: Boolean, connections: List<PlexConnection>): List<PlexConnection> {
        val usable = connections.filter { it.uri.isNotBlank() }
        val local = usable.filter { it.local }
        val remoteHttps = usable.filter { !it.local && !it.relay && it.uri.startsWith("https://") }
        val remoteOther = usable.filter { !it.local && !it.relay && !it.uri.startsWith("https://") }
        val relay = usable.filter { it.relay }
        val ordered = if (owned) {
            local + remoteHttps + remoteOther + relay
        } else {
            remoteHttps + remoteOther + relay + local
        }
        return ordered.distinctBy { it.uri.trimEnd('/') }
    }

    fun pickConnection(connections: List<PlexConnection>, owned: Boolean = true): String? {
        return orderedConnections(owned, connections).firstOrNull()?.uri
    }

    fun encodeServers(servers: List<PlexServer>): String {
        val array = JSONArray()
        servers.forEach { server ->
            val connections = JSONArray()
            server.connections.forEach { connection ->
                connections.put(
                    JSONObject()
                        .put("uri", connection.uri)
                        .put("local", connection.local)
                        .put("relay", connection.relay)
                        .put("protocol", connection.protocol),
                )
            }
            array.put(
                JSONObject()
                    .put("name", server.name)
                    .put("clientIdentifier", server.clientIdentifier)
                    .put("owned", server.owned)
                    .put("accessToken", server.accessToken)
                    .put("uri", server.uri)
                    .put("connections", connections),
            )
        }
        return array.toString()
    }

    fun decodeServers(raw: String?): List<PlexServer> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val uri = obj.optString("uri")
                    val token = obj.optString("accessToken")
                    if (uri.isBlank() || token.isBlank()) continue
                    add(
                        PlexServer(
                            name = obj.optString("name").ifBlank { "Plex Server" },
                            clientIdentifier = obj.optString("clientIdentifier"),
                            owned = obj.optBoolean("owned", false),
                            accessToken = token,
                            uri = uri,
                            connections = parseConnections(obj.optJSONArray("connections")),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun parseOwned(device: JSONObject): Boolean {
        return when (val value = device.opt("owned")) {
            is Boolean -> value
            is Number -> value.toInt() != 0
            is String -> value.equals("true", ignoreCase = true) || value == "1"
            else -> device.optBoolean("owned", false)
        }
    }

    private fun parseConnections(array: JSONArray?): List<PlexConnection> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val uri = obj.optString("uri")
                if (uri.isBlank()) continue
                add(
                    PlexConnection(
                        uri = uri,
                        local = obj.optBoolean("local", false),
                        relay = obj.optBoolean("relay", false),
                        protocol = obj.optString("protocol"),
                    ),
                )
            }
        }
    }
}

object DiscoverPills {
    fun filters(): List<DiscoverFilter> = listOf(
        DiscoverFilter.All,
        DiscoverFilter.Netflix,
        DiscoverFilter.Prime,
        DiscoverFilter.AppleTv,
        DiscoverFilter.Plex,
    )

    fun plexPillAlwaysVisible(): Boolean = filters().contains(DiscoverFilter.Plex)
}
