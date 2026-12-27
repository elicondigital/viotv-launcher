package dev.tvhome.launcher.data

import org.json.JSONArray
import org.json.JSONObject

object TmdbParser {
    fun parseDiscover(body: String, kind: MediaKind): List<DiscoverTitle> {
        val results = JSONObject(body).optJSONArray("results") ?: return emptyList()
        return buildList {
            for (i in 0 until results.length()) {
                val item = results.optJSONObject(i) ?: continue
                parseListItem(item, kind)?.let(::add)
            }
        }
    }

    fun parseSearchMulti(body: String): List<DiscoverTitle> {
        val results = JSONObject(body).optJSONArray("results") ?: return emptyList()
        return buildList {
            for (i in 0 until results.length()) {
                val item = results.optJSONObject(i) ?: continue
                val kind = when (item.optString("media_type")) {
                    "movie" -> MediaKind.Movie
                    "tv" -> MediaKind.Series
                    else -> continue
                }
                parseListItem(item, kind)?.let(::add)
            }
        }
    }

    fun parseListItem(item: JSONObject, kind: MediaKind): DiscoverTitle? {
        val id = item.optInt("id", 0)
        if (id <= 0) return null
        val title = when (kind) {
            MediaKind.Movie -> item.optString("title").ifBlank { item.optString("original_title") }
            MediaKind.Series -> item.optString("name").ifBlank { item.optString("original_name") }
            MediaKind.Plex -> item.optString("title")
        }.trim()
        if (title.isBlank()) return null
        val date = when (kind) {
            MediaKind.Movie -> item.optString("release_date")
            MediaKind.Series -> item.optString("first_air_date")
            MediaKind.Plex -> item.optString("year")
        }
        val posterPath = item.optString("poster_path").takeIf { it.isNotBlank() && it != "null" }
        val backdropPath = item.optString("backdrop_path").takeIf { it.isNotBlank() && it != "null" }
        val vote = item.optDouble("vote_average", Double.NaN).takeIf { !it.isNaN() && it > 0.0 }
        return DiscoverTitle(
            key = titleKey(kind, id.toString()),
            tmdbId = id,
            kind = kind,
            title = title,
            year = date.take(4).takeIf { it.length == 4 },
            overview = item.optString("overview"),
            posterPath = posterPath,
            backdropPath = backdropPath,
            voteAverage = vote,
            posterUrl = DiscoverConfig.posterUrl(posterPath),
            backdropUrl = DiscoverConfig.backdropUrl(backdropPath),
        )
    }

    fun parseDetails(body: String, kind: MediaKind): DiscoverTitle? {
        val item = JSONObject(body)
        val base = parseListItem(item, kind) ?: return null
        val runtime = when (kind) {
            MediaKind.Movie -> item.optInt("runtime", 0)
            MediaKind.Series -> item.optJSONArray("episode_run_time")?.optInt(0, 0) ?: 0
            MediaKind.Plex -> 0
        }.takeIf { it > 0 }
        val genres = item.optJSONArray("genres").toNames()
        return base.copy(runtimeMinutes = runtime, genres = genres)
    }

    fun parseCyprusProviders(body: String): List<StreamService> {
        val cy = JSONObject(body).optJSONObject("results")?.optJSONObject(DiscoverConfig.WATCH_REGION)
            ?: return emptyList()
        val ids = linkedSetOf<Int>()
        listOf("flatrate", "ads", "free").forEach { bucket ->
            val array = cy.optJSONArray(bucket) ?: return@forEach
            for (i in 0 until array.length()) {
                val id = array.optJSONObject(i)?.optInt("provider_id", 0) ?: 0
                if (id > 0) ids += id
            }
        }
        return cyprusServices(ids)
    }

    fun cyprusServices(providerIds: Collection<Int>): List<StreamService> {
        val ids = providerIds.toSet()
        return StreamService.entries.filter { service ->
            service != StreamService.Plex && service.providerIds.any { it in ids }
        }
    }

    fun titleKey(kind: MediaKind, id: String): String {
        val prefix = when (kind) {
            MediaKind.Movie -> "movie"
            MediaKind.Series -> "tv"
            MediaKind.Plex -> "plex"
        }
        return "$prefix:$id"
    }

    private fun JSONArray?.toNames(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val name = optJSONObject(i)?.optString("name").orEmpty().trim()
                if (name.isNotBlank()) add(name)
            }
        }
    }
}
