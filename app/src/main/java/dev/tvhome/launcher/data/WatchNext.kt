package dev.tvhome.launcher.data

data class WatchNextItem(
    val id: Long,
    val title: String,
    val packageName: String,
    val sourceLabel: String,
    val intentUri: String?,
    val posterUri: String?,
    val durationMs: Long,
    val positionMs: Long,
    val engagementMs: Long,
) {
    val progress: Float?
        get() = if (durationMs > 0L && positionMs >= 0L) {
            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            null
        }
}

object WatchNextParser {
    const val COL_ID = "_id"
    const val COL_TITLE = "title"
    const val COL_PACKAGE = "package_name"
    const val COL_INTENT = "intent_uri"
    const val COL_POSTER = "poster_art_uri"
    const val COL_DURATION = "duration_millis"
    const val COL_POSITION = "last_playback_position_millis"
    const val COL_ENGAGEMENT = "last_engagement_time_utc_millis"

    fun fromMap(values: Map<String, Any?>, sourceLabel: String): WatchNextItem? {
        val id = values[COL_ID].asLong() ?: return null
        val title = values[COL_TITLE]?.toString()?.trim().orEmpty()
        if (title.isEmpty()) return null
        val packageName = values[COL_PACKAGE]?.toString().orEmpty()
        return WatchNextItem(
            id = id,
            title = title,
            packageName = packageName,
            sourceLabel = sourceLabel.ifBlank { packageName.ifBlank { "TV" } },
            intentUri = values[COL_INTENT]?.toString()?.takeIf { it.isNotBlank() },
            posterUri = values[COL_POSTER]?.toString()?.takeIf { it.isNotBlank() },
            durationMs = values[COL_DURATION].asLong() ?: 0L,
            positionMs = values[COL_POSITION].asLong() ?: 0L,
            engagementMs = values[COL_ENGAGEMENT].asLong() ?: 0L,
        )
    }

    fun visible(items: List<WatchNextItem>, dismissedIds: Set<Long>): List<WatchNextItem> {
        return items
            .filter { it.id !in dismissedIds }
            .sortedByDescending { it.engagementMs }
    }

    private fun Any?.asLong(): Long? = when (this) {
        is Long -> this
        is Int -> toLong()
        is Number -> toLong()
        is String -> toLongOrNull()
        else -> null
    }
}
