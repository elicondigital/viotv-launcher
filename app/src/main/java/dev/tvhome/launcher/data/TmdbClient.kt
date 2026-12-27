package dev.tvhome.launcher.data

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicReference

class TmdbUnavailableException(message: String) : Exception(message)

class TmdbClient(
    private val apiKey: String,
    private val readToken: String,
) {
    private val lastError = AtomicReference<String?>(null)

    suspend fun discoverRows(filter: DiscoverFilter, pages: Map<String, Int>): List<DiscoverRow> = coroutineScope {
        val providers = DiscoverConfig.providerQuery(filter)
        val today = LocalDate.now().toString()
        lastError.set(null)
        if (!hasCredentials()) {
            throw TmdbUnavailableException("Add a TMDB API key in Settings to load Discover.")
        }
        val hiddenPage = pages["hidden_gems"] ?: 1
        val freshPage = pages["fresh"] ?: 1
        val moviesPage = pages["top_movies"] ?: 1
        val seriesPage = pages["top_series"] ?: 1
        val scifiPage = pages["scifi"] ?: 1
        val crimePage = pages["crime"] ?: 1
        val comedyPage = pages["comedy"] ?: 1

        val hiddenMovies = async {
            discoverMovie(
                providers,
                hiddenPage,
                extra = "&vote_average.gte=7.3&vote_count.gte=150&vote_count.lte=3500&sort_by=vote_average.desc",
            )
        }
        val hiddenTv = async {
            discoverTv(
                providers,
                hiddenPage,
                extra = "&vote_average.gte=7.3&vote_count.gte=80&vote_count.lte=3500&sort_by=vote_average.desc",
            )
        }
        val freshMovies = async {
            discoverMovie(
                providers,
                freshPage,
                extra = "&sort_by=primary_release_date.desc&primary_release_date.lte=$today&vote_count.gte=20",
            )
        }
        val freshTv = async {
            discoverTv(
                providers,
                freshPage,
                extra = "&sort_by=first_air_date.desc&first_air_date.lte=$today&vote_count.gte=10",
            )
        }
        val topMovies = async {
            discoverMovie(
                providers,
                moviesPage,
                extra = "&sort_by=vote_average.desc&vote_count.gte=300",
            )
        }
        val topSeries = async {
            discoverTv(
                providers,
                seriesPage,
                extra = "&sort_by=vote_average.desc&vote_count.gte=150",
            )
        }
        val scifiMovies = async {
            discoverMovie(providers, scifiPage, extra = "&with_genres=878|53&sort_by=popularity.desc")
        }
        val scifiTv = async {
            discoverTv(providers, scifiPage, extra = "&with_genres=10765|9648&sort_by=popularity.desc")
        }
        val crimeMovies = async {
            discoverMovie(providers, crimePage, extra = "&with_genres=80|9648&sort_by=popularity.desc")
        }
        val crimeTv = async {
            discoverTv(providers, crimePage, extra = "&with_genres=80|9648&sort_by=popularity.desc")
        }
        val comedyMovies = async {
            discoverMovie(providers, comedyPage, extra = "&with_genres=35&sort_by=popularity.desc")
        }
        val comedyTv = async {
            discoverTv(providers, comedyPage, extra = "&with_genres=35&sort_by=popularity.desc")
        }

        listOf(
            DiscoverRow(
                id = "hidden_gems",
                title = "Hidden Gems",
                titles = merge(hiddenMovies.await(), hiddenTv.await()),
            ),
            DiscoverRow(
                id = "fresh",
                title = "New & Fresh",
                titles = merge(freshMovies.await(), freshTv.await()),
            ),
            DiscoverRow(
                id = "top_movies",
                title = "Top Rated Movies",
                titles = topMovies.await(),
            ),
            DiscoverRow(
                id = "top_series",
                title = "Top Rated Series",
                titles = topSeries.await(),
            ),
            DiscoverRow(
                id = "scifi",
                title = "Sci-Fi & Thriller",
                titles = merge(scifiMovies.await(), scifiTv.await()),
            ),
            DiscoverRow(
                id = "crime",
                title = "Crime & Mystery",
                titles = merge(crimeMovies.await(), crimeTv.await()),
            ),
            DiscoverRow(
                id = "comedy",
                title = "Comedy",
                titles = merge(comedyMovies.await(), comedyTv.await()),
            ),
        ).also { rows ->
            val error = lastError.get()
            if (error != null && rows.all { row -> row.titles.isEmpty() }) {
                throw TmdbUnavailableException(error)
            }
        }
    }

    fun searchMulti(query: String): List<DiscoverTitle> {
        val trimmed = query.trim()
        if (trimmed.isEmpty() || !hasCredentials()) return emptyList()
        val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name())
        val body = get("/search/multi?query=$encoded&include_adult=false&page=1") ?: return emptyList()
        return TmdbParser.parseSearchMulti(body).take(12)
    }

    fun details(title: DiscoverTitle): DiscoverTitle {
        val id = title.tmdbId ?: return title
        val path = if (title.kind == MediaKind.Series) "/tv/$id" else "/movie/$id"
        val body = get(path) ?: return title
        return TmdbParser.parseDetails(body, title.kind) ?: title
    }

    fun cyprusProviders(title: DiscoverTitle): List<StreamService> {
        val id = title.tmdbId ?: return emptyList()
        val path = if (title.kind == MediaKind.Series) "/tv/$id/watch/providers" else "/movie/$id/watch/providers"
        val body = get(path) ?: return emptyList()
        return TmdbParser.parseCyprusProviders(body)
    }

    private fun discoverMovie(providers: String, page: Int, extra: String): List<DiscoverTitle> {
        val body = get(
            "/discover/movie?watch_region=${DiscoverConfig.WATCH_REGION}" +
                "&with_watch_providers=$providers" +
                "&with_watch_monetization_types=flatrate" +
                "&include_adult=false&page=$page$extra",
        ) ?: return emptyList()
        return TmdbParser.parseDiscover(body, MediaKind.Movie)
    }

    private fun discoverTv(providers: String, page: Int, extra: String): List<DiscoverTitle> {
        val body = get(
            "/discover/tv?watch_region=${DiscoverConfig.WATCH_REGION}" +
                "&with_watch_providers=$providers" +
                "&with_watch_monetization_types=flatrate" +
                "&include_adult=false&page=$page$extra",
        ) ?: return emptyList()
        return TmdbParser.parseDiscover(body, MediaKind.Series)
    }

    private fun merge(movies: List<DiscoverTitle>, series: List<DiscoverTitle>): List<DiscoverTitle> {
        val out = ArrayList<DiscoverTitle>(movies.size + series.size)
        val max = maxOf(movies.size, series.size)
        for (i in 0 until max) {
            movies.getOrNull(i)?.let(out::add)
            series.getOrNull(i)?.let(out::add)
        }
        return out.distinctBy { it.key }
    }

    fun hasCredentials(): Boolean = apiKey.isNotBlank() || readToken.isNotBlank()

    private fun get(pathAndQuery: String): String? {
        if (!hasCredentials()) {
            lastError.compareAndSet(null, "TMDB credentials are not configured")
            return null
        }
        val separator = if (pathAndQuery.contains("?")) "&" else "?"
        val encodedKey = URLEncoder.encode(apiKey, StandardCharsets.UTF_8.name())
        val url = URL("https://api.themoviedb.org/3$pathAndQuery${separator}api_key=$encodedKey")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            if (readToken.isNotBlank()) {
                setRequestProperty("Authorization", "Bearer $readToken")
            }
        }
        return try {
            if (connection.responseCode !in 200..299) {
                lastError.compareAndSet(null, "TMDB returned ${connection.responseCode}")
                return null
            }
            connection.inputStream.bufferedReader().use { it.readText() }
        } catch (error: Exception) {
            lastError.compareAndSet(null, error.message ?: "TMDB is unreachable")
            null
        } finally {
            connection.disconnect()
        }
    }
}
