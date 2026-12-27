package dev.tvhome.launcher.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.tvhome.launcher.data.DiscoverTitle
import dev.tvhome.launcher.data.SearchHit
import dev.tvhome.launcher.ui.LauncherUiState
import dev.tvhome.launcher.ui.discover.PosterCard
import dev.tvhome.launcher.ui.settings.TvKeyboard
import dev.tvhome.launcher.ui.theme.Ink
import dev.tvhome.launcher.ui.theme.Muted

@Composable
fun SearchOverlay(
    state: LauncherUiState,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onOpenHit: (SearchHit) -> Unit,
    onClose: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF2070B14))
            .padding(horizontal = 40.dp, vertical = 24.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Search", style = MaterialTheme.typography.displayLarge, color = Ink)
            Text(
                "Find movies and shows on Netflix, Prime Video, Apple TV+, and Plex.",
                color = Muted,
                style = MaterialTheme.typography.bodyLarge,
            )
            TvKeyboard(
                value = state.searchQuery,
                onValueChange = onQueryChange,
                onDone = onSubmit,
                allowSymbols = true,
            )
            when {
                state.searchLoading -> Text("Searching…", color = Muted, style = MaterialTheme.typography.bodyLarge)
                state.searchQuery.isBlank() -> Text(
                    "Type a title, then wait a moment or press Done.",
                    color = Muted,
                    style = MaterialTheme.typography.bodyLarge,
                )
                state.searchHits.isEmpty() && state.searchSubmitted -> Text(
                    "No matches for “${state.searchQuery}”.",
                    color = Muted,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            if (state.searchHits.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    items(state.searchHits, key = { it.title.key }, contentType = { "search" }) { hit ->
                        SearchHitCard(
                            hit = hit,
                            onClick = { onOpenHit(hit) },
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Back closes search.", color = Muted, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun SearchHitCard(
    hit: SearchHit,
    onClick: () -> Unit,
) {
    Column(modifier = Modifier.width(118.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PosterCard(title = hit.title, onClick = onClick)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            hit.providers.take(3).forEach { service ->
                Text(
                    text = service.label.replace(" Video", "").replace("Apple TV+", "TV+"),
                    color = Ink,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x3338BDF8))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
        if (hit.providers.isEmpty() && hit.title.kind != dev.tvhome.launcher.data.MediaKind.Plex) {
            Text("No local stream", color = Muted, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun MediaPreviewStrip(
    title: DiscoverTitle?,
    providers: List<dev.tvhome.launcher.data.StreamService>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .padding(horizontal = 48.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (title == null) {
            Text("Focus a title to preview it.", color = Muted, style = MaterialTheme.typography.bodyMedium)
        } else {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = buildString {
                        append(title.title)
                        title.year?.let { append("  ·  $it") }
                        title.voteAverage?.let { append("  ·  ★ ${"%.1f".format(it)}") }
                        title.runtimeMinutes?.let { append("  ·  ${it}m") }
                        if (title.runtimeMinutes == null && title.kind == dev.tvhome.launcher.data.MediaKind.Series) {
                            append("  ·  Series")
                        }
                        title.subtitle?.takeIf { it.isNotBlank() && it != title.title }?.let { append("  ·  $it") }
                    },
                    color = Ink,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                )
                Text(
                    text = title.overview.ifBlank { "No overview available." },
                    color = Muted,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                )
            }
            providers.take(3).forEach { service ->
                Text(
                    text = service.label,
                    color = Ink,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x3338BDF8))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}
