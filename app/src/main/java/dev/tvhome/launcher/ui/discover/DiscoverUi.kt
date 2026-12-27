package dev.tvhome.launcher.ui.discover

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import dev.tvhome.launcher.data.AppArtwork
import dev.tvhome.launcher.data.AppRecord
import dev.tvhome.launcher.data.ContinueItem
import dev.tvhome.launcher.data.DiscoverFilter
import dev.tvhome.launcher.data.DiscoverPills
import dev.tvhome.launcher.data.DiscoverRow
import dev.tvhome.launcher.data.DiscoverTitle
import dev.tvhome.launcher.ui.home.UnifiedContinueWatchingRow
import dev.tvhome.launcher.data.MediaKind
import dev.tvhome.launcher.data.StreamService
import dev.tvhome.launcher.data.TitleDetail
import dev.tvhome.launcher.ui.LauncherUiState
import dev.tvhome.launcher.ui.theme.Elevated
import dev.tvhome.launcher.ui.theme.Ink
import dev.tvhome.launcher.ui.theme.Muted
import dev.tvhome.launcher.ui.theme.tvFocusScale

private val PosterWidth = 118.dp
private val PosterHeight = 176.dp
private val RowPad = PaddingValues(horizontal = 48.dp, vertical = 14.dp)
private val FocusCyan = Color(0xFF38BDF8)
private val FocusSlate = Color(0xFF1A2639)

@Composable
fun DiscoverPane(
    state: LauncherUiState,
    artwork: (AppRecord) -> AppArtwork,
    firstFocus: FocusRequester,
    onFilter: (DiscoverFilter) -> Unit,
    onShuffle: () -> Unit,
    onRetry: () -> Unit,
    onOpenTitle: (DiscoverTitle) -> Unit,
    onLaunchApp: (AppRecord) -> Unit,
    onOpenContinue: (ContinueItem) -> Unit,
    onMediaFocused: (DiscoverTitle?) -> Unit = {},
) {
    Column(modifier = Modifier.fillMaxSize()) {
        FilterBar(
            state = state,
            firstFocus = firstFocus,
            onFilter = onFilter,
            onShuffle = onShuffle,
        )
        when {
            state.discoverLoading && state.discoverRows.isEmpty() -> {
                Text(
                    "Loading Discover…",
                    color = Muted,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 48.dp, vertical = 12.dp),
                )
            }
            state.discoverError != null && state.discoverRows.none { it.titles.isNotEmpty() } -> {
                Column(modifier = Modifier.padding(horizontal = 48.dp, vertical = 12.dp)) {
                    Text(
                        state.discoverError ?: "Discover is unavailable right now.",
                        color = Ink,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.height(12.dp))
                    FocusButton("Retry", onClick = onRetry)
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    contentPadding = PaddingValues(bottom = 28.dp),
                ) {
                    if (state.discoverFilter == DiscoverFilter.Plex && !state.plexStatus.isNullOrBlank()) {
                        item(key = "plex_status", contentType = "status") {
                            Column(modifier = Modifier.padding(horizontal = 48.dp, vertical = 6.dp)) {
                                Text(
                                    state.plexStatus.orEmpty(),
                                    color = if (state.plexReachable) Muted else Ink,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                if (!state.plexReachable) {
                                    Spacer(Modifier.height(8.dp))
                                    FocusButton("Retry", onClick = onRetry)
                                }
                            }
                        }
                    }
                    if (state.continueItems.isNotEmpty() && state.discoverFilter != DiscoverFilter.Plex) {
                        item(key = "continue_watching", contentType = "continue") {
                            UnifiedContinueWatchingRow(
                                items = state.continueItems,
                                posters = state.watchPosters,
                                firstTileFocus = null,
                                onOpen = onOpenContinue,
                                onFocused = onMediaFocused,
                            )
                        }
                    }
                    if (state.discoverRows.isEmpty() && state.plexReachable) {
                        item(key = "empty_discover", contentType = "empty") {
                            Text(
                                "No titles to show for this filter.",
                                color = Muted,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(horizontal = 48.dp, vertical = 12.dp),
                            )
                        }
                    }
                    items(
                        items = state.discoverRows,
                        key = { it.id },
                        contentType = { if (it.liveApps.isNotEmpty()) "live" else "posters" },
                    ) { row ->
                        if (row.liveApps.isNotEmpty()) {
                            LiveTvRow(
                                row = row,
                                artwork = artwork,
                                onLaunchApp = onLaunchApp,
                                onAppFocused = { onMediaFocused(null) },
                            )
                        } else {
                            PosterRow(row = row, onOpenTitle = onOpenTitle, onMediaFocused = onMediaFocused)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WatchlistPane(
    state: LauncherUiState,
    firstFocus: FocusRequester,
    onOpenTitle: (DiscoverTitle) -> Unit,
    onMediaFocused: (DiscoverTitle?) -> Unit = {},
) {
    if (state.watchlist.isEmpty()) {
        Text(
            "Your watchlist is empty. Open a title in Discover and choose Add to Watchlist.",
            color = Muted,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(horizontal = 48.dp, vertical = 16.dp),
        )
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(PosterWidth + 12.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 48.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(state.watchlist, key = { it.key }, contentType = { "poster" }) { title ->
            val modifier = if (title.key == state.watchlist.first().key) {
                Modifier.focusRequester(firstFocus)
            } else {
                Modifier
            }
            PosterCard(
                title = title,
                modifier = modifier,
                onClick = { onOpenTitle(title) },
                onFocused = { onMediaFocused(title) },
            )
        }
    }
}

@Composable
fun TitleDetailOverlay(
    detail: TitleDetail,
    onWatch: (StreamService) -> Unit,
    onToggleWatchlist: () -> Unit,
    onSeen: () -> Unit,
    onDismissed: () -> Unit,
    onRemoveWatchlist: () -> Unit,
    showRemoveWatchlist: Boolean,
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(detail.title.key, detail.providers) {
        runCatching { firstFocus.requestFocus() }
    }
    val title = detail.title
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE607090C)),
    ) {
        if (!title.backdropUrl.isNullOrBlank()) {
            PosterImage(
                url = title.backdropUrl,
                contentDescription = null,
                decodeWidth = 960,
                decodeHeight = 540,
                modifier = Modifier.fillMaxSize(),
            )
            Box(Modifier.fillMaxSize().background(Color(0xCC07090C)))
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 56.dp, vertical = 36.dp),
            horizontalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(180.dp)
                    .height(270.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Elevated),
            ) {
                if (!title.posterUrl.isNullOrBlank()) {
                    PosterImage(
                        url = title.posterUrl,
                        contentDescription = title.title,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title.title, style = MaterialTheme.typography.displayLarge, color = Ink, maxLines = 2)
                Text(
                    text = buildString {
                        append(if (title.kind == MediaKind.Series) "Series" else if (title.kind == MediaKind.Plex) "Plex" else "Movie")
                        title.year?.let { append("  •  $it") }
                        title.voteAverage?.let { append("  •  ★ ${"%.1f".format(it)}") }
                        title.runtimeMinutes?.let { append("  •  ${it}m") }
                    },
                    color = Muted,
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (title.genres.isNotEmpty()) {
                    Text(title.genres.joinToString("  •  "), color = Muted, style = MaterialTheme.typography.bodyMedium)
                }
                if (detail.providers.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        detail.providers.forEach { service ->
                            Text(
                                text = service.label,
                                color = Ink,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x3338BDF8))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                Text(
                    text = title.overview.ifBlank { if (detail.loading) "Loading details…" else "No overview available." },
                    color = Ink,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                val watchButtons = detail.providers.ifEmpty {
                    if (title.kind == MediaKind.Plex) listOf(StreamService.Plex) else emptyList()
                }
                watchButtons.forEachIndexed { index, service ->
                    FocusButton(
                        label = "Watch on ${service.label}",
                        modifier = if (index == 0) Modifier.focusRequester(firstFocus) else Modifier,
                    ) { onWatch(service) }
                }
                FocusButton(
                    label = if (detail.inWatchlist) "In Watchlist" else "Add to Watchlist",
                    modifier = if (watchButtons.isEmpty()) Modifier.focusRequester(firstFocus) else Modifier,
                    onClick = onToggleWatchlist,
                )
                if (showRemoveWatchlist && detail.inWatchlist) {
                    FocusButton("Remove from Watchlist", onClick = onRemoveWatchlist)
                }
                FocusButton("Mark Seen", onClick = onSeen)
                FocusButton("Not Interested", onClick = onDismissed)
            }
        }
    }
}

@Composable
fun HeaderTab(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        colors = ButtonDefaults.colors(
            containerColor = if (selected) FocusSlate else Color(0x66141A22),
            contentColor = Ink,
            focusedContainerColor = FocusSlate,
            focusedContentColor = Color.White,
        ),
        border = ButtonDefaults.border(
            border = if (selected) {
                Border(
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x8838BDF8)),
                    shape = RoundedCornerShape(20.dp),
                )
            } else {
                Border.None
            },
            focusedBorder = Border(
                border = androidx.compose.foundation.BorderStroke(2.dp, FocusCyan),
                shape = RoundedCornerShape(20.dp),
            ),
        ),
        scale = ButtonDefaults.scale(focusedScale = 1.04f),
        shape = ButtonDefaults.shape(shape = RoundedCornerShape(20.dp)),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun FilterBar(
    state: LauncherUiState,
    firstFocus: FocusRequester,
    onFilter: (DiscoverFilter) -> Unit,
    onShuffle: () -> Unit,
) {
    val filters = DiscoverPills.filters().map { filter ->
        filter to when (filter) {
            DiscoverFilter.All -> "All"
            DiscoverFilter.Netflix -> "Netflix"
            DiscoverFilter.Prime -> "Prime"
            DiscoverFilter.AppleTv -> "Apple TV+"
            DiscoverFilter.Plex -> "Plex"
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 48.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        filters.forEachIndexed { index, (filter, label) ->
            HeaderTab(
                label = label,
                selected = state.discoverFilter == filter,
                modifier = if (index == 0) Modifier.focusRequester(firstFocus) else Modifier,
            ) { onFilter(filter) }
        }
        HeaderTab(label = "Shuffle", selected = false, onClick = onShuffle)
    }
}

@Composable
private fun PosterRow(
    row: DiscoverRow,
    onOpenTitle: (DiscoverTitle) -> Unit,
    onMediaFocused: (DiscoverTitle?) -> Unit = {},
) {
    Column {
        Text(
            text = row.title,
            style = MaterialTheme.typography.headlineMedium,
            color = Ink,
            modifier = Modifier.padding(start = 48.dp, bottom = 2.dp),
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = RowPad,
        ) {
            items(row.titles, key = { it.key }, contentType = { "poster" }) { title ->
                PosterCard(
                    title = title,
                    onClick = { onOpenTitle(title) },
                    onFocused = { onMediaFocused(title) },
                )
            }
        }
    }
}

@Composable
private fun LiveTvRow(
    row: DiscoverRow,
    artwork: (AppRecord) -> AppArtwork,
    onLaunchApp: (AppRecord) -> Unit,
    onAppFocused: () -> Unit = {},
) {
    Column {
        Text(
            text = row.title,
            style = MaterialTheme.typography.headlineMedium,
            color = Ink,
            modifier = Modifier.padding(start = 48.dp, bottom = 2.dp),
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = RowPad,
        ) {
            items(row.liveApps, key = { it.packageName }, contentType = { "app" }) { app ->
                val art = artwork(app)
                Card(
                    onClick = { onLaunchApp(app) },
                    modifier = Modifier
                        .width(136.dp)
                        .height(78.dp)
                        .tvFocusScale()
                        .onFocusChanged { if (it.isFocused) onAppFocused() },
                    shape = CardDefaults.shape(shape = RoundedCornerShape(10.dp)),
                    colors = CardDefaults.colors(containerColor = Elevated, focusedContainerColor = FocusSlate),
                    scale = CardDefaults.scale(focusedScale = 1f),
                    border = CardDefaults.border(
                        focusedBorder = Border(
                            border = androidx.compose.foundation.BorderStroke(2.dp, FocusCyan),
                            shape = RoundedCornerShape(10.dp),
                        ),
                    ),
                ) {
                    Box(Modifier.fillMaxSize().padding(10.dp), contentAlignment = Alignment.CenterStart) {
                        Text(app.label, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun PosterCard(
    title: DiscoverTitle,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onFocused: () -> Unit = {},
) {
    Card(
        onClick = onClick,
        modifier = modifier
            .width(PosterWidth)
            .height(PosterHeight)
            .tvFocusScale()
            .onFocusChanged { if (it.isFocused) onFocused() },
        shape = CardDefaults.shape(shape = RoundedCornerShape(10.dp)),
        colors = CardDefaults.colors(containerColor = Elevated, focusedContainerColor = Elevated),
        scale = CardDefaults.scale(focusedScale = 1f),
        border = CardDefaults.border(
            focusedBorder = Border(
                border = androidx.compose.foundation.BorderStroke(2.dp, FocusCyan),
                shape = RoundedCornerShape(10.dp),
            ),
        ),
    ) {
        Box(Modifier.fillMaxSize()) {
            if (!title.posterUrl.isNullOrBlank()) {
                PosterImage(
                    url = title.posterUrl,
                    contentDescription = title.title,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0xFF232A36), Elevated))),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        title.title,
                        color = Ink,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(8.dp),
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = title.title,
                color = Ink,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Color(0xCC070B14))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun FocusButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.colors(
            containerColor = Color(0xFF1C222C),
            focusedContainerColor = FocusSlate,
            contentColor = Ink,
            focusedContentColor = Color.White,
        ),
        border = ButtonDefaults.border(
            focusedBorder = Border(
                border = androidx.compose.foundation.BorderStroke(2.dp, FocusCyan),
                shape = RoundedCornerShape(12.dp),
            ),
        ),
        scale = ButtonDefaults.scale(focusedScale = 1.04f),
        shape = ButtonDefaults.shape(shape = RoundedCornerShape(12.dp)),
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun PosterImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    decodeWidth: Int = 200,
    decodeHeight: Int = 300,
) {
    val context = LocalContext.current
    val request = remember(url, decodeWidth, decodeHeight) {
        ImageRequest.Builder(context)
            .data(url)
            .size(Size(decodeWidth, decodeHeight))
            .crossfade(false)
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}
