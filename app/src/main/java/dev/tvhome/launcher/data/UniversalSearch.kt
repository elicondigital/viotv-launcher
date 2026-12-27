package dev.tvhome.launcher.data

@androidx.compose.runtime.Immutable
data class SearchHit(
    val title: DiscoverTitle,
    val providers: List<StreamService> = emptyList(),
)

object SearchMerge {
    fun merge(plex: List<SearchHit>, streaming: List<SearchHit>): List<SearchHit> {
        val plexHits = plex.map { hit ->
            if (hit.providers.isEmpty()) hit.copy(providers = listOf(StreamService.Plex)) else hit
        }
        val streamingHits = streaming.filter { hit ->
            plexHits.none { plexHit -> sameTitle(plexHit.title, hit.title) }
        }
        return (plexHits + streamingHits).distinctBy { it.title.key }
    }

    fun sameTitle(left: DiscoverTitle, right: DiscoverTitle): Boolean {
        if (left.key == right.key) return true
        val leftYear = left.year.orEmpty()
        val rightYear = right.year.orEmpty()
        return left.title.equals(right.title, ignoreCase = true) &&
            (leftYear.isBlank() || rightYear.isBlank() || leftYear == rightYear)
    }
}
