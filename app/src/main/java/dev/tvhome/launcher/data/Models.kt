package dev.tvhome.launcher.data

@androidx.compose.runtime.Immutable
data class AppRecord(
    val packageName: String,
    val activityName: String,
    val label: String,
    val isLeanback: Boolean,
    val hasBanner: Boolean,
    val autoRowId: String,
)

@androidx.compose.runtime.Immutable
data class RowDef(
    val id: String,
    val title: String,
    val builtIn: Boolean,
)

@androidx.compose.runtime.Immutable
data class LayoutState(
    val rows: List<RowDef>,
    val assignments: Map<String, String>,
    val order: Map<String, List<String>>,
    val hidden: Set<String>,
    val use24HourClock: Boolean,
)

@androidx.compose.runtime.Immutable
data class VisibleRow(
    val row: RowDef,
    val apps: List<AppRecord>,
)

object DefaultRows {
    const val TV = "tv"
    const val STREAMING = "streaming"
    const val MUSIC = "music"
    const val GAMES = "games"
    const val UTILITIES = "utilities"
    const val OTHER = "other"

    val builtIn: List<RowDef> = listOf(
        RowDef(TV, "TV", builtIn = true),
        RowDef(STREAMING, "Streaming", builtIn = true),
        RowDef(MUSIC, "Music", builtIn = true),
        RowDef(GAMES, "Games", builtIn = true),
        RowDef(UTILITIES, "Utilities", builtIn = true),
        RowDef(OTHER, "Other", builtIn = true),
    )

    val builtInIds: Set<String> = builtIn.map { it.id }.toSet()
}
