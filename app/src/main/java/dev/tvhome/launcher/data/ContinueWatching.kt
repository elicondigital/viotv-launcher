package dev.tvhome.launcher.data

import org.json.JSONArray
import org.json.JSONObject

enum class ContinueSource { Plex, Streaming, WatchNext }

@androidx.compose.runtime.Immutable
data class ContinueItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val posterUrl: String? = null,
    val progress: Float? = null,
    val source: ContinueSource,
    val service: StreamService? = null,
    val discoverTitle: DiscoverTitle? = null,
    val watchNextId: Long? = null,
    val intentUri: String? = null,
    val timestampMs: Long = 0L,
)

object ContinueWatchingLogic {
    const val CAP = 20

    fun merge(
        plex: List<ContinueItem>,
        launched: List<ContinueItem>,
        watchNext: List<ContinueItem>,
        dismissed: Set<String>,
        seen: Set<String>,
    ): List<ContinueItem> {
        val out = ArrayList<ContinueItem>()
        val ids = HashSet<String>()
        fun addAll(items: List<ContinueItem>) {
            for (item in items) {
                if (out.size >= CAP) return
                if (item.id in dismissed) continue
                val seenKey = item.discoverTitle?.key
                if (seenKey != null && seenKey in seen) continue
                if (!ids.add(item.id)) continue
                out += item
            }
        }
        addAll(plex)
        addAll(launched.sortedByDescending { it.timestampMs })
        addAll(watchNext)
        return out
    }

    fun recordLaunch(
        current: List<ContinueItem>,
        item: ContinueItem,
        cap: Int = CAP,
    ): List<ContinueItem> {
        val next = listOf(item) + current.filterNot { it.id == item.id }
        return next.take(cap)
    }

    fun plexItem(title: DiscoverTitle): ContinueItem {
        return ContinueItem(
            id = title.key,
            title = title.title,
            subtitle = title.subtitle ?: "Plex",
            posterUrl = title.posterUrl,
            progress = title.progress,
            source = ContinueSource.Plex,
            service = StreamService.Plex,
            discoverTitle = title,
        )
    }

    fun streamingItem(title: DiscoverTitle, service: StreamService, nowMs: Long): ContinueItem {
        return ContinueItem(
            id = "stream:${service.name}:${title.key}",
            title = title.title,
            subtitle = service.label,
            posterUrl = title.posterUrl,
            source = ContinueSource.Streaming,
            service = service,
            discoverTitle = title,
            timestampMs = nowMs,
        )
    }

    fun watchNextItem(item: WatchNextItem): ContinueItem {
        return ContinueItem(
            id = "watchnext:${item.id}",
            title = item.title,
            subtitle = item.sourceLabel,
            progress = item.progress,
            source = ContinueSource.WatchNext,
            watchNextId = item.id,
            intentUri = item.intentUri,
            timestampMs = item.engagementMs,
        )
    }
}

object ContinueCodec {
    fun encode(items: List<ContinueItem>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("title", item.title)
                    .put("subtitle", item.subtitle)
                    .put("posterUrl", item.posterUrl ?: JSONObject.NULL)
                    .put("progress", item.progress ?: JSONObject.NULL)
                    .put("source", item.source.name)
                    .put("service", item.service?.name ?: JSONObject.NULL)
                    .put("timestampMs", item.timestampMs)
                    .put("intentUri", item.intentUri ?: JSONObject.NULL)
                    .put("watchNextId", item.watchNextId ?: JSONObject.NULL)
                    .put("discoverTitle", item.discoverTitle?.let { LibraryCodec.encodeTitle(it) } ?: JSONObject.NULL),
            )
        }
        return array.toString()
    }

    fun decode(raw: String?): List<ContinueItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    decodeItem(array.optJSONObject(i) ?: continue)?.let(::add)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun decodeItem(obj: JSONObject): ContinueItem? {
        val id = obj.optString("id")
        val title = obj.optString("title")
        if (id.isBlank() || title.isBlank()) return null
        val source = runCatching { ContinueSource.valueOf(obj.optString("source")) }.getOrDefault(ContinueSource.Streaming)
        val service = obj.optString("service").takeIf { it.isNotBlank() && it != "null" }?.let {
            runCatching { StreamService.valueOf(it) }.getOrNull()
        }
        val discover = obj.optJSONObject("discoverTitle")?.let { LibraryCodec.decodeTitle(it) }
        return ContinueItem(
            id = id,
            title = title,
            subtitle = obj.optString("subtitle"),
            posterUrl = obj.optString("posterUrl").takeIf { it.isNotBlank() && it != "null" },
            progress = obj.optDouble("progress").toFloat().takeIf { obj.has("progress") && !obj.isNull("progress") },
            source = source,
            service = service,
            discoverTitle = discover,
            watchNextId = obj.optLong("watchNextId").takeIf { obj.has("watchNextId") && !obj.isNull("watchNextId") },
            intentUri = obj.optString("intentUri").takeIf { it.isNotBlank() && it != "null" },
            timestampMs = obj.optLong("timestampMs", 0L),
        )
    }
}
