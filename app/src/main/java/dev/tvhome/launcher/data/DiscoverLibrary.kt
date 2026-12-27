package dev.tvhome.launcher.data

import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

object DiscoverFilterLogic {
    fun visibleTitles(
        titles: List<DiscoverTitle>,
        seen: Set<String>,
        dismissed: Set<String>,
        alreadyShown: Set<String> = emptySet(),
    ): List<DiscoverTitle> {
        return titles.filter { title ->
            title.key !in seen && title.key !in dismissed && title.key !in alreadyShown
        }.distinctBy { it.key }
    }

    fun visibleRows(
        rows: List<DiscoverRow>,
        seen: Set<String>,
        dismissed: Set<String>,
    ): List<DiscoverRow> {
        val shown = mutableSetOf<String>()
        return rows.map { row ->
            val titles = visibleTitles(row.titles, seen, dismissed, shown)
            shown += titles.map { it.key }
            row.copy(titles = titles)
        }.filter { it.titles.isNotEmpty() || it.liveApps.isNotEmpty() }
    }

    fun watchlistVisible(items: List<DiscoverTitle>, seen: Set<String>): List<DiscoverTitle> {
        return items.filter { it.key !in seen }.distinctBy { it.key }
    }
}

object ShuffleLogic {
    const val MAX_PAGE = 8
    val ROW_IDS = listOf("hidden_gems", "fresh", "top_movies", "top_series", "scifi", "crime", "comedy")

    fun nextPages(
        current: Map<String, Int>,
        random: Random = Random.Default,
    ): Map<String, Int> {
        return ROW_IDS.associateWith { id ->
            val page = current[id] ?: 1
            nextPage(page, random)
        }
    }

    fun nextPage(current: Int, random: Random = Random.Default): Int {
        val safe = current.coerceIn(1, MAX_PAGE)
        val candidate = random.nextInt(1, MAX_PAGE + 1)
        return if (candidate == safe) (safe % MAX_PAGE) + 1 else candidate
    }
}

object LibraryCodec {
    fun encodeKeys(keys: Set<String>): String {
        val array = JSONArray()
        keys.sorted().forEach { array.put(it) }
        return array.toString()
    }

    fun decodeKeys(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return runCatching {
            val array = JSONArray(raw)
            buildSet {
                for (i in 0 until array.length()) {
                    val key = array.optString(i)
                    if (key.isNotBlank()) add(key)
                }
            }
        }.getOrDefault(emptySet())
    }

    fun encodeTitles(titles: List<DiscoverTitle>): String {
        val array = JSONArray()
        titles.forEach { array.put(encodeTitle(it)) }
        return array.toString()
    }

    fun decodeTitles(raw: String?): List<DiscoverTitle> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    decodeTitle(array.optJSONObject(i) ?: continue)?.let(::add)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeTitle(title: DiscoverTitle): JSONObject {
        return JSONObject()
            .put("key", title.key)
            .put("tmdbId", title.tmdbId ?: JSONObject.NULL)
            .put("plexRatingKey", title.plexRatingKey ?: JSONObject.NULL)
            .put("kind", title.kind.name)
            .put("title", title.title)
            .put("year", title.year ?: JSONObject.NULL)
            .put("overview", title.overview)
            .put("posterPath", title.posterPath ?: JSONObject.NULL)
            .put("backdropPath", title.backdropPath ?: JSONObject.NULL)
            .put("voteAverage", title.voteAverage ?: JSONObject.NULL)
            .put("runtimeMinutes", title.runtimeMinutes ?: JSONObject.NULL)
            .put("genres", JSONArray(title.genres))
            .put("posterUrl", title.posterUrl ?: JSONObject.NULL)
            .put("backdropUrl", title.backdropUrl ?: JSONObject.NULL)
            .put("progress", title.progress ?: JSONObject.NULL)
            .put("subtitle", title.subtitle ?: JSONObject.NULL)
    }

    fun decodeTitle(obj: JSONObject): DiscoverTitle? {
        val key = obj.optString("key")
        val title = obj.optString("title")
        if (key.isBlank() || title.isBlank()) return null
        val kind = runCatching { MediaKind.valueOf(obj.optString("kind")) }.getOrDefault(MediaKind.Movie)
        val genres = obj.optJSONArray("genres")
        return DiscoverTitle(
            key = key,
            tmdbId = obj.optInt("tmdbId").takeIf { obj.has("tmdbId") && !obj.isNull("tmdbId") && it > 0 },
            plexRatingKey = obj.optString("plexRatingKey").takeIf { it.isNotBlank() && it != "null" },
            kind = kind,
            title = title,
            year = obj.optString("year").takeIf { it.isNotBlank() && it != "null" },
            overview = obj.optString("overview"),
            posterPath = obj.optString("posterPath").takeIf { it.isNotBlank() && it != "null" },
            backdropPath = obj.optString("backdropPath").takeIf { it.isNotBlank() && it != "null" },
            voteAverage = obj.optDouble("voteAverage").takeIf { obj.has("voteAverage") && !obj.isNull("voteAverage") },
            runtimeMinutes = obj.optInt("runtimeMinutes").takeIf { obj.has("runtimeMinutes") && !obj.isNull("runtimeMinutes") && it > 0 },
            genres = buildList {
                if (genres != null) {
                    for (i in 0 until genres.length()) {
                        val name = genres.optString(i)
                        if (name.isNotBlank()) add(name)
                    }
                }
            },
            posterUrl = obj.optString("posterUrl").takeIf { it.isNotBlank() && it != "null" },
            backdropUrl = obj.optString("backdropUrl").takeIf { it.isNotBlank() && it != "null" },
            progress = obj.optDouble("progress").takeIf { obj.has("progress") && !obj.isNull("progress") }?.toFloat(),
            subtitle = obj.optString("subtitle").takeIf { it.isNotBlank() && it != "null" },
        )
    }
}

object LiveTvApps {
    fun pick(apps: List<AppRecord>): List<AppRecord> {
        val preferred = apps.filter { app ->
            val haystack = "${app.packageName} ${app.label}".lowercase()
            haystack.contains("cytavision") ||
                haystack.contains("greek tv") ||
                haystack.contains("greektv") ||
                haystack.contains("greek.tv") ||
                haystack.contains("greek radio") ||
                haystack.contains("greekradio")
        }
        if (preferred.isNotEmpty()) return preferred.distinctBy { it.packageName }
        return apps.filter { it.autoRowId == DefaultRows.TV }.take(8)
    }
}
