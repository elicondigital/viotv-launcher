package dev.tvhome.launcher.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class CachedDiscoverCatalog(
    val rows: List<DiscoverRow>,
    val savedAtMs: Long,
)

object DiscoverCatalogCodec {
    const val TTL_MS = 30 * 60 * 1000L

    fun isFresh(savedAtMs: Long, nowMs: Long = System.currentTimeMillis(), ttlMs: Long = TTL_MS): Boolean {
        if (savedAtMs <= 0L) return false
        return nowMs - savedAtMs in 0 until ttlMs
    }

    fun encode(catalog: CachedDiscoverCatalog): String {
        val rows = JSONArray()
        catalog.rows.forEach { row ->
            rows.put(
                JSONObject()
                    .put("id", row.id)
                    .put("title", row.title)
                    .put("titles", JSONArray(LibraryCodec.encodeTitles(row.titles))),
            )
        }
        return JSONObject()
            .put("savedAtMs", catalog.savedAtMs)
            .put("rows", rows)
            .toString()
    }

    fun decode(raw: String?): CachedDiscoverCatalog? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(raw)
            val savedAt = obj.optLong("savedAtMs", 0L)
            val array = obj.optJSONArray("rows") ?: JSONArray()
            val rows = buildList {
                for (i in 0 until array.length()) {
                    val row = array.optJSONObject(i) ?: continue
                    val id = row.optString("id")
                    val title = row.optString("title")
                    if (id.isBlank() || title.isBlank()) continue
                    add(
                        DiscoverRow(
                            id = id,
                            title = title,
                            titles = LibraryCodec.decodeTitles(row.optJSONArray("titles")?.toString()),
                        ),
                    )
                }
            }
            CachedDiscoverCatalog(rows = rows, savedAtMs = savedAt)
        }.getOrNull()
    }
}

class DiscoverCatalogCache(private val directory: File) {
    fun load(filter: DiscoverFilter): CachedDiscoverCatalog? {
        val file = fileFor(filter)
        if (!file.isFile) return null
        return DiscoverCatalogCodec.decode(runCatching { file.readText() }.getOrNull())
    }

    fun save(filter: DiscoverFilter, catalog: CachedDiscoverCatalog) {
        directory.mkdirs()
        fileFor(filter).writeText(DiscoverCatalogCodec.encode(catalog))
    }

    fun clear(filter: DiscoverFilter? = null) {
        if (filter == null) {
            DiscoverFilter.entries.forEach { fileFor(it).delete() }
        } else {
            fileFor(filter).delete()
        }
    }

    private fun fileFor(filter: DiscoverFilter): File {
        return File(directory, "discover_${filter.name.lowercase()}.json")
    }
}
