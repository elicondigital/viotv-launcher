package dev.tvhome.launcher.data

import java.net.HttpURLConnection
import java.net.URL

object PlexAuthClient {
    fun createPin(clientId: String): PlexPin? {
        // plex.tv/link expects the 4-character PIN, which the API returns when strong is omitted.
        val body = request(
            method = "POST",
            url = "https://plex.tv/api/v2/pins",
            clientId = clientId,
        ) ?: return null
        return PlexAuthParser.parsePin(body)
    }

    fun pollPin(clientId: String, pin: PlexPin): PlexPin? {
        val body = request(
            method = "GET",
            url = "https://plex.tv/api/v2/pins/${pin.id}?code=${pin.code}",
            clientId = clientId,
        ) ?: return null
        return PlexAuthParser.parsePin(body)
    }

    fun servers(clientId: String, authToken: String): List<PlexServer> {
        val body = request(
            method = "GET",
            url = "https://plex.tv/api/v2/resources?includeHttps=1&includeRelay=1",
            clientId = clientId,
            token = authToken,
        ) ?: return emptyList()
        return PlexAuthParser.parseServers(body, authToken)
    }

    fun resolve(server: PlexServer): PlexResolveResult {
        val connections = server.connections.ifEmpty {
            listOf(PlexConnection(uri = server.uri, local = false, relay = false, protocol = ""))
        }
        val ordered = PlexAuthParser.orderedConnections(server.owned, connections)
        for (connection in ordered) {
            if (probe(connection.uri, server.accessToken)) {
                return PlexResolveResult(
                    server = server.copy(uri = connection.uri.trimEnd('/')),
                    reachable = true,
                )
            }
        }
        val fallback = ordered.firstOrNull()?.uri ?: server.uri
        return PlexResolveResult(
            server = server.copy(uri = fallback.trimEnd('/')),
            reachable = false,
        )
    }

    fun resolveAll(servers: List<PlexServer>): List<PlexResolveResult> = servers.map { resolve(it) }

    fun probe(uri: String, token: String): Boolean {
        val base = uri.trim().trimEnd('/')
        if (base.isBlank() || token.isBlank()) return false
        return probePath(base, "/identity", token) || probePath(base, "/library/sections", token)
    }

    private fun probePath(base: String, path: String, token: String): Boolean {
        val connection = (URL("$base$path").openConnection() as HttpURLConnection).apply {
            connectTimeout = 3_000
            readTimeout = 3_000
            requestMethod = "GET"
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("X-Plex-Token", token)
        }
        return try {
            connection.responseCode in 200..299
        } catch (_: Exception) {
            false
        } finally {
            connection.disconnect()
        }
    }

    private fun request(
        method: String,
        url: String,
        clientId: String,
        token: String? = null,
    ): String? {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            requestMethod = method
            doInput = true
            if (method == "POST") {
                doOutput = true
                setFixedLengthStreamingMode(0)
            }
            setRequestProperty("Accept", "application/json")
            setRequestProperty("X-Plex-Product", "TV Home")
            setRequestProperty("X-Plex-Client-Identifier", clientId)
            if (!token.isNullOrBlank()) {
                setRequestProperty("X-Plex-Token", token)
            }
        }
        return try {
            if (method == "POST") {
                connection.outputStream.close()
            }
            val stream = if (connection.responseCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            } ?: return null
            val body = stream.bufferedReader().use { it.readText() }
            if (connection.responseCode !in 200..299) null else body
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }
}
