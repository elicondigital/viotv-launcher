package dev.tvhome.launcher.data

import org.json.JSONArray
import org.json.JSONObject
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import javax.xml.parsers.DocumentBuilderFactory

object PlexParser {
    fun parse(body: String, serverUrl: String, token: String): List<DiscoverTitle> {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return emptyList()
        return if (trimmed.startsWith("{")) {
            parseJson(trimmed, serverUrl, token)
        } else {
            parseXml(trimmed, serverUrl, token)
        }
    }

    fun parseJson(body: String, serverUrl: String, token: String): List<DiscoverTitle> {
        val container = JSONObject(body).optJSONObject("MediaContainer") ?: return emptyList()
        val items = mutableListOf<DiscoverTitle>()
        val hubs = container.optJSONArray("Hub")
        if (hubs != null) {
            for (i in 0 until hubs.length()) {
                val hub = hubs.optJSONObject(i) ?: continue
                collectJsonMetadata(hub.optJSONArray("Metadata"), serverUrl, token, items)
                collectJsonMetadata(hub.optJSONArray("Video"), serverUrl, token, items)
            }
        }
        collectJsonMetadata(container.optJSONArray("Metadata"), serverUrl, token, items)
        collectJsonMetadata(container.optJSONArray("Video"), serverUrl, token, items)
        collectJsonMetadata(container.optJSONArray("Directory"), serverUrl, token, items)
        return items.distinctBy { it.key }
    }

    fun parseXml(body: String, serverUrl: String, token: String): List<DiscoverTitle> {
        return runCatching {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = false
                isExpandEntityReferences = false
            }
            val document = factory.newDocumentBuilder()
                .parse(ByteArrayInputStream(body.toByteArray(Charsets.UTF_8)))
            val items = mutableListOf<DiscoverTitle>()
            collectXml(document.documentElement, serverUrl, token, items)
            items.distinctBy { it.key }
        }.getOrDefault(emptyList())
    }

    private fun collectJsonMetadata(
        array: JSONArray?,
        serverUrl: String,
        token: String,
        out: MutableList<DiscoverTitle>,
    ) {
        if (array == null) return
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            fromJson(item, serverUrl, token)?.let(out::add)
        }
    }

    private fun fromJson(item: JSONObject, serverUrl: String, token: String): DiscoverTitle? {
        val ratingKey = item.optString("ratingKey").ifBlank { item.opt("ratingKey")?.toString().orEmpty() }
        val rawTitle = item.optString("title").ifBlank { item.optString("grandparentTitle") }.trim()
        if (ratingKey.isBlank() || rawTitle.isBlank()) return null
        if (!isBrowsableType(item.optString("type"))) return null
        val thumb = item.optString("thumb").ifBlank { item.optString("parentThumb") }.ifBlank { item.optString("grandparentThumb") }
            .ifBlank { item.optString("grandparentThumb") }
        val art = item.optString("art").ifBlank { item.optString("parentArt") }.ifBlank { item.optString("grandparentArt") }
        val year = item.opt("year")?.toString()?.takeIf { it.isNotBlank() && it != "null" }
        val durationMs = item.optLong("duration", 0L)
        val viewOffset = item.optLong("viewOffset", 0L)
        val display = displayTitle(
            type = item.optString("type"),
            title = rawTitle,
            grandparentTitle = item.optString("grandparentTitle"),
            parentIndex = item.optInt("parentIndex", 0),
            index = item.optInt("index", 0),
        )
        return plexTitle(
            ratingKey = ratingKey,
            title = display,
            year = year,
            overview = item.optString("summary"),
            thumb = thumb,
            art = art,
            durationMs = durationMs,
            viewOffset = viewOffset,
            subtitle = display,
            serverUrl = serverUrl,
            token = token,
        )
    }

    private fun collectXml(node: Node, serverUrl: String, token: String, out: MutableList<DiscoverTitle>) {
        if (node.nodeType == Node.ELEMENT_NODE) {
            val element = node as Element
            if (element.tagName == "Video" || element.tagName == "Directory") {
                fromXml(element, serverUrl, token)?.let(out::add)
            }
        }
        val children = node.childNodes
        for (i in 0 until children.length) {
            collectXml(children.item(i), serverUrl, token, out)
        }
    }

    private fun fromXml(element: Element, serverUrl: String, token: String): DiscoverTitle? {
        val ratingKey = element.getAttribute("ratingKey")
        val rawTitle = element.getAttribute("title").ifBlank { element.getAttribute("grandparentTitle") }.trim()
        if (ratingKey.isBlank() || rawTitle.isBlank()) return null
        if (!isBrowsableType(element.getAttribute("type"))) return null
        val thumb = element.getAttribute("thumb")
            .ifBlank { element.getAttribute("parentThumb") }
            .ifBlank { element.getAttribute("grandparentThumb") }
        val art = element.getAttribute("art")
            .ifBlank { element.getAttribute("parentArt") }
            .ifBlank { element.getAttribute("grandparentArt") }
        val year = element.getAttribute("year").takeIf { it.isNotBlank() }
        val durationMs = element.getAttribute("duration").toLongOrNull() ?: 0L
        val viewOffset = element.getAttribute("viewOffset").toLongOrNull() ?: 0L
        val display = displayTitle(
            type = element.getAttribute("type"),
            title = rawTitle,
            grandparentTitle = element.getAttribute("grandparentTitle"),
            parentIndex = element.getAttribute("parentIndex").toIntOrNull() ?: 0,
            index = element.getAttribute("index").toIntOrNull() ?: 0,
        )
        return plexTitle(
            ratingKey = ratingKey,
            title = display,
            year = year,
            overview = element.getAttribute("summary"),
            thumb = thumb,
            art = art,
            durationMs = durationMs,
            viewOffset = viewOffset,
            subtitle = display,
            serverUrl = serverUrl,
            token = token,
        )
    }

    private fun plexTitle(
        ratingKey: String,
        title: String,
        year: String?,
        overview: String,
        thumb: String,
        art: String,
        durationMs: Long,
        viewOffset: Long,
        subtitle: String,
        serverUrl: String,
        token: String,
    ): DiscoverTitle {
        val progress = if (durationMs > 0L && viewOffset > 0L) {
            (viewOffset.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            null
        }
        return DiscoverTitle(
            key = TmdbParser.titleKey(MediaKind.Plex, ratingKey),
            plexRatingKey = ratingKey,
            kind = MediaKind.Plex,
            title = title,
            year = year,
            overview = overview,
            runtimeMinutes = (durationMs / 60_000L).toInt().takeIf { it > 0 },
            posterUrl = plexImage(serverUrl, thumb, token),
            backdropUrl = plexImage(serverUrl, art.ifBlank { thumb }, token, width = 1280, height = 720),
            progress = progress,
            subtitle = subtitle,
        )
    }

    fun displayTitle(
        type: String,
        title: String,
        grandparentTitle: String,
        parentIndex: Int,
        index: Int,
    ): String {
        if (type.equals("episode", ignoreCase = true) && grandparentTitle.isNotBlank() && parentIndex > 0 && index > 0) {
            return "$grandparentTitle • S${parentIndex.toString().padStart(2, '0')}E${index.toString().padStart(2, '0')}"
        }
        return title
    }

    fun parseSections(body: String): List<PlexSection> {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return emptyList()
        return if (trimmed.startsWith("{")) parseSectionsJson(trimmed) else parseSectionsXml(trimmed)
    }

    fun plexImage(
        serverUrl: String,
        path: String,
        token: String,
        width: Int = 220,
        height: Int = 330,
    ): String? {
        if (path.isBlank() || token.isBlank()) return null
        val base = serverUrl.trimEnd('/')
        val thumb = if (path.startsWith("http")) path else path
        val encodedThumb = URLEncoder.encode(thumb, StandardCharsets.UTF_8.name())
        val encodedToken = URLEncoder.encode(token, StandardCharsets.UTF_8.name())
        return "$base/photo/:/transcode?width=$width&height=$height&minSize=1&upscale=1&url=$encodedThumb&X-Plex-Token=$encodedToken"
    }

    private fun isBrowsableType(type: String): Boolean {
        if (type.isBlank()) return true
        return type.equals("movie", ignoreCase = true) ||
            type.equals("show", ignoreCase = true) ||
            type.equals("season", ignoreCase = true) ||
            type.equals("episode", ignoreCase = true)
    }

    private fun parseSectionsJson(body: String): List<PlexSection> {
        val container = runCatching { JSONObject(body).optJSONObject("MediaContainer") }.getOrNull() ?: return emptyList()
        val directories = container.optJSONArray("Directory") ?: return emptyList()
        return buildList {
            for (i in 0 until directories.length()) {
                val item = directories.optJSONObject(i) ?: continue
                val key = item.opt("key")?.toString()?.trim().orEmpty()
                val title = item.optString("title").trim()
                val type = item.optString("type").trim()
                if (key.isBlank() || title.isBlank()) continue
                add(PlexSection(key = key, title = title, type = type))
            }
        }
    }

    private fun parseSectionsXml(body: String): List<PlexSection> {
        return runCatching {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = false
                isExpandEntityReferences = false
            }
            val document = factory.newDocumentBuilder()
                .parse(ByteArrayInputStream(body.toByteArray(Charsets.UTF_8)))
            val nodes = document.getElementsByTagName("Directory")
            buildList {
                for (i in 0 until nodes.length) {
                    val element = nodes.item(i) as? Element ?: continue
                    val key = element.getAttribute("key").trim()
                    val title = element.getAttribute("title").trim()
                    val type = element.getAttribute("type").trim()
                    if (key.isBlank() || title.isBlank()) continue
                    add(PlexSection(key = key, title = title, type = type))
                }
            }
        }.getOrDefault(emptyList())
    }
}
