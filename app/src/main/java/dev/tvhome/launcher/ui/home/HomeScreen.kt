package dev.tvhome.launcher.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.tvhome.launcher.R
import dev.tvhome.launcher.data.AppArtwork
import dev.tvhome.launcher.data.AppRecord
import dev.tvhome.launcher.data.ContinueItem
import dev.tvhome.launcher.data.DiscoverFilter
import dev.tvhome.launcher.data.DiscoverTitle
import dev.tvhome.launcher.data.HoldDecision
import dev.tvhome.launcher.data.HomeTab
import dev.tvhome.launcher.data.SelectHoldController
import dev.tvhome.launcher.data.WatchNextItem
import dev.tvhome.launcher.ui.LauncherUiState
import dev.tvhome.launcher.ui.discover.DiscoverPane
import dev.tvhome.launcher.ui.discover.HeaderTab
import dev.tvhome.launcher.ui.discover.WatchlistPane
import dev.tvhome.launcher.ui.search.MediaPreviewStrip
import dev.tvhome.launcher.ui.theme.Accent
import dev.tvhome.launcher.ui.theme.Elevated
import dev.tvhome.launcher.ui.theme.tvFocusScale
import dev.tvhome.launcher.ui.theme.Ink
import dev.tvhome.launcher.ui.theme.Muted
import dev.tvhome.launcher.ui.weather.WeatherPill
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val BannerWidth = 136.dp
private val TileHeight = 78.dp
private val IconCardWidth = 136.dp
private val RowPad = PaddingValues(horizontal = 48.dp, vertical = 14.dp)
private val FocusCyan = Color(0xFF38BDF8)
private val FocusSlate = Color(0xFF1A2639)

@Composable
fun HomeScreen(
    state: LauncherUiState,
    artwork: (AppRecord) -> AppArtwork,
    onLaunch: (AppRecord) -> Unit,
    onOpenMenu: (AppRecord) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWeatherSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onLaunchWatchNext: (WatchNextItem) -> Unit,
    onOpenWatchNextMenu: (WatchNextItem) -> Unit,
    onReorderLeft: () -> Unit,
    onReorderRight: () -> Unit,
    onExitReorder: () -> Unit,
    onToggleEditMode: () -> Unit,
    onSelectTab: (HomeTab) -> Unit,
    onDiscoverFilter: (DiscoverFilter) -> Unit,
    onShuffleDiscover: () -> Unit,
    onRetryDiscover: () -> Unit,
    onOpenTitle: (DiscoverTitle) -> Unit,
    onOpenContinue: (ContinueItem) -> Unit,
    onOpenSearch: () -> Unit,
    onMediaFocused: (DiscoverTitle?) -> Unit,
) {
    val firstTileFocus = remember { FocusRequester() }
    val reorderFocus = remember { FocusRequester() }
    val settingsFocus = remember { FocusRequester() }
    var didInitialFocus by remember { mutableStateOf(false) }

    LaunchedEffect(state.loading, state.rows.isNotEmpty(), state.watchNext.isNotEmpty()) {
        if (!state.loading && !didInitialFocus) {
            runCatching {
                if (state.continueItems.isNotEmpty() || state.watchNext.isNotEmpty() || state.rows.isNotEmpty()) {
                    firstTileFocus.requestFocus()
                } else {
                    settingsFocus.requestFocus()
                }
            }
            didInitialFocus = true
        }
    }

    LaunchedEffect(state.reorderPackage, state.rows) {
        if (state.reorderPackage != null) {
            runCatching { reorderFocus.requestFocus() }
        }
    }

    LaunchedEffect(state.selectedTab) {
        if (state.selectedTab != HomeTab.Apps) {
            runCatching { firstTileFocus.requestFocus() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (state.reorderPackage == null) {
                    false
                } else {
                    when (event.key) {
                        Key.DirectionLeft -> {
                            if (event.type == KeyEventType.KeyDown) onReorderLeft()
                            true
                        }
                        Key.DirectionRight -> {
                            if (event.type == KeyEventType.KeyDown) onReorderRight()
                            true
                        }
                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter, Key.Back -> {
                            if (event.type == KeyEventType.KeyDown) onExitReorder()
                            true
                        }
                        else -> false
                    }
                }
            },
    ) {
        TopBar(
            state = state,
            settingsFocus = settingsFocus,
            onOpenSettings = onOpenSettings,
            onOpenWeatherSettings = onOpenWeatherSettings,
            onOpenSystemSettings = onOpenSystemSettings,
            onToggleEditMode = onToggleEditMode,
            onSelectTab = onSelectTab,
            onOpenSearch = onOpenSearch,
        )
        if (state.headerPrefs.dynamicBackdrops &&
            (state.selectedTab != HomeTab.Apps || state.previewTitle != null)
        ) {
            MediaPreviewStrip(
                title = state.previewTitle,
                providers = state.previewProviders,
            )
        }
        Text(
            text = when {
                state.reorderPackage != null ->
                    "Reorder mode: Left/Right to move, OK or Back to finish"
                state.editMode ->
                    "Edit mode is on. Press OK on any app to arrange it."
                state.selectedTab == HomeTab.Discover ->
                    "OK opens a title. Shuffle for fresh picks."
                state.selectedTab == HomeTab.Watchlist ->
                    "OK opens a saved title."
                else ->
                    "Hold OK, press Menu, or toggle Edit to arrange apps"
            },
            color = Muted,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 48.dp, vertical = 6.dp),
        )
        if (state.editMode && state.reorderPackage == null && state.selectedTab == HomeTab.Apps) {
            Text(
                text = "Edit mode: press OK on any app to reorder, move, or hide  •  Press Back to exit",
                color = Ink,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .padding(horizontal = 48.dp, vertical = 2.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0x3338BDF8))
                    .border(1.dp, Color(0x6638BDF8), RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }

        when {
            state.selectedTab == HomeTab.Discover -> {
                DiscoverPane(
                    state = state,
                    artwork = artwork,
                    firstFocus = firstTileFocus,
                    onFilter = onDiscoverFilter,
                    onShuffle = onShuffleDiscover,
                    onRetry = onRetryDiscover,
                    onOpenTitle = onOpenTitle,
                    onLaunchApp = onLaunch,
                    onOpenContinue = onOpenContinue,
                    onMediaFocused = onMediaFocused,
                )
            }
            state.selectedTab == HomeTab.Watchlist -> {
                WatchlistPane(
                    state = state,
                    firstFocus = firstTileFocus,
                    onOpenTitle = onOpenTitle,
                    onMediaFocused = onMediaFocused,
                )
            }
            state.loading -> {
                Text(
                    "Loading apps…",
                    color = Muted,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 48.dp),
                )
            }
            state.rows.isEmpty() && state.continueItems.isEmpty() && state.watchNext.isEmpty() -> {
                Text(
                    "No apps to show. Open Settings to unhide apps, or install a TV app.",
                    color = Muted,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 48.dp),
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 28.dp),
                ) {
                    if (state.continueItems.isNotEmpty()) {
                        item(key = "continue_watching", contentType = "continue") {
                            UnifiedContinueWatchingRow(
                                items = state.continueItems,
                                posters = state.watchPosters,
                                firstTileFocus = firstTileFocus,
                                onOpen = onOpenContinue,
                                onFocused = onMediaFocused,
                            )
                        }
                    }
                    items(state.rows, key = { it.row.id }, contentType = { "apps" }) { visible ->
                        val isFirstAppRow = state.continueItems.isEmpty() &&
                            visible.row.id == state.rows.first().row.id
                        AppRow(
                            title = visible.row.title,
                            apps = visible.apps,
                            artwork = artwork,
                            reorderPackage = state.reorderPackage,
                            editMode = state.editMode,
                            firstTileFocus = if (isFirstAppRow) firstTileFocus else null,
                            reorderFocus = reorderFocus,
                            onLaunch = onLaunch,
                            onOpenMenu = onOpenMenu,
                            onAppFocused = { onMediaFocused(null) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBar(
    state: LauncherUiState,
    settingsFocus: FocusRequester,
    onOpenSettings: () -> Unit,
    onOpenWeatherSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onToggleEditMode: () -> Unit,
    onSelectTab: (HomeTab) -> Unit,
    onOpenSearch: () -> Unit,
) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1_000)
        }
    }

    val timePattern = if (state.layout.use24HourClock) "HH:mm" else "h:mm a"
    val timeText = now.format(DateTimeFormatter.ofPattern(timePattern, Locale.getDefault()))
    val dateText = now.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault()))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 40.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column {
            Text(text = timeText, style = MaterialTheme.typography.displayLarge, color = Ink)
            Text(text = dateText, style = MaterialTheme.typography.bodyLarge, color = Muted)
        }
        HeaderTab("Apps", selected = state.selectedTab == HomeTab.Apps) { onSelectTab(HomeTab.Apps) }
        HeaderTab("Discover", selected = state.selectedTab == HomeTab.Discover) { onSelectTab(HomeTab.Discover) }
        HeaderTab("Watchlist", selected = state.selectedTab == HomeTab.Watchlist) { onSelectTab(HomeTab.Watchlist) }
        HeaderIconButton(
            onClick = onOpenSearch,
            modifier = Modifier.size(44.dp),
            icon = R.drawable.ic_search,
            contentDescription = "Search",
        )
        Spacer(modifier = Modifier.weight(1f))
        if (state.headerPrefs.showF1Widget && !state.f1Label.isNullOrBlank()) {
            HeaderInfoPill(state.f1Label.orEmpty())
        }
        if (state.headerPrefs.showBtcWidget && !state.btcLabel.isNullOrBlank()) {
            HeaderInfoPill(state.btcLabel.orEmpty())
        }
        WeatherPill(
            snapshot = state.weather,
            prefs = state.weatherPrefs,
            onClick = onOpenWeatherSettings,
        )
        HeaderIconButton(
            onClick = onToggleEditMode,
            modifier = Modifier
                .size(44.dp)
                .then(
                    if (state.editMode) {
                        Modifier.border(2.dp, FocusCyan, RoundedCornerShape(22.dp))
                    } else {
                        Modifier
                    },
                ),
            icon = R.drawable.ic_edit,
            contentDescription = if (state.editMode) "Exit edit mode" else "Edit apps",
        )
        HeaderIconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .focusRequester(settingsFocus)
                .size(44.dp),
            icon = R.drawable.ic_settings,
            contentDescription = "Launcher settings",
        )
        HeaderIconButton(
            onClick = onOpenSystemSettings,
            modifier = Modifier.size(44.dp),
            icon = R.drawable.ic_system,
            contentDescription = "Android TV settings",
        )
    }
}

@Composable
private fun HeaderIconButton(
    onClick: () -> Unit,
    modifier: Modifier,
    icon: Int,
    contentDescription: String,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier,
        colors = IconButtonDefaults.colors(
            containerColor = Color(0x66141A22),
            contentColor = Ink,
            focusedContainerColor = FocusSlate,
            focusedContentColor = Color.White,
        ),
        border = IconButtonDefaults.border(
            focusedBorder = Border(
                border = androidx.compose.foundation.BorderStroke(2.dp, FocusCyan),
                shape = RoundedCornerShape(22.dp),
            ),
        ),
        scale = IconButtonDefaults.scale(focusedScale = 1.04f),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun ContinueWatchingRow(
    items: List<WatchNextItem>,
    posters: Map<Long, ImageBitmap>,
    firstTileFocus: FocusRequester,
    editMode: Boolean,
    onLaunch: (WatchNextItem) -> Unit,
    onOpenMenu: (WatchNextItem) -> Unit,
) {
    Column {
        Text(
            text = "Continue Watching",
            style = MaterialTheme.typography.headlineMedium,
            color = Ink,
            modifier = Modifier.padding(start = 48.dp, bottom = 2.dp),
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = RowPad,
        ) {
            items(items, key = { it.id }, contentType = { "watch_next" }) { item ->
                val isFirst = item.id == items.first().id
                WatchNextTile(
                    item = item,
                    poster = posters[item.id],
                    editMode = editMode,
                    modifier = if (isFirst) Modifier.focusRequester(firstTileFocus) else Modifier,
                    onLaunch = { onLaunch(item) },
                    onOpenMenu = { onOpenMenu(item) },
                )
            }
        }
    }
}

@Composable
private fun AppRow(
    title: String,
    apps: List<AppRecord>,
    artwork: (AppRecord) -> AppArtwork,
    reorderPackage: String?,
    editMode: Boolean,
    firstTileFocus: FocusRequester?,
    reorderFocus: FocusRequester,
    onLaunch: (AppRecord) -> Unit,
    onOpenMenu: (AppRecord) -> Unit,
    onAppFocused: () -> Unit = {},
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = Ink,
            modifier = Modifier.padding(start = 48.dp, bottom = 2.dp),
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = RowPad,
        ) {
            items(apps, key = { it.packageName }, contentType = { "app" }) { app ->
                val isFirst = firstTileFocus != null && app.packageName == apps.first().packageName
                val isReorderTarget = reorderPackage == app.packageName
                AppTile(
                    app = app,
                    art = artwork(app),
                    reordering = isReorderTarget,
                    editMode = editMode,
                    modifier = when {
                        isReorderTarget -> Modifier.focusRequester(reorderFocus)
                        isFirst -> Modifier.focusRequester(firstTileFocus!!)
                        else -> Modifier
                    },
                    onLaunch = { onLaunch(app) },
                    onOpenMenu = { onOpenMenu(app) },
                    onFocused = onAppFocused,
                )
            }
        }
    }
}

@Composable
private fun AppTile(
    app: AppRecord,
    art: AppArtwork,
    reordering: Boolean,
    editMode: Boolean,
    modifier: Modifier,
    onLaunch: () -> Unit,
    onOpenMenu: () -> Unit,
    onFocused: () -> Unit = {},
) {
    val banner = art.isBanner && art.image != null
    Card(
        onClick = { if (!reordering) onLaunch() },
        modifier = modifier
            .width(if (banner) BannerWidth else IconCardWidth)
            .height(TileHeight)
            .tvFocusScale()
            .onFocusChanged { if (it.isFocused) onFocused() }
            .tvSelectKeys(
                enabled = !reordering,
                onActivate = onLaunch,
                onOpenActions = onOpenMenu,
            ),
        shape = CardDefaults.shape(shape = RoundedCornerShape(10.dp)),
        colors = CardDefaults.colors(
            containerColor = Elevated,
            focusedContainerColor = if (reordering) FocusSlate else Elevated,
        ),
        scale = CardDefaults.scale(focusedScale = 1f),
        border = CardDefaults.border(
            border = if (editMode && !reordering) {
                Border(
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x8838BDF8)),
                    shape = RoundedCornerShape(10.dp),
                )
            } else {
                Border.None
            },
            focusedBorder = Border(
                border = androidx.compose.foundation.BorderStroke(2.dp, if (reordering) FocusCyan else Accent),
                shape = RoundedCornerShape(10.dp),
            ),
        ),
    ) {
        Box(Modifier.fillMaxSize()) {
            if (banner) {
                Image(
                    bitmap = art.image!!,
                    contentDescription = app.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.horizontalGradient(listOf(Color(0xFF232A36), Elevated)))
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF10141B)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (art.image != null) {
                            Image(
                                bitmap = art.image,
                                contentDescription = app.label,
                                modifier = Modifier.size(36.dp),
                                contentScale = ContentScale.Fit,
                            )
                        }
                    }
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = Ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (reordering) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x99070B14))
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("<", color = FocusCyan, style = MaterialTheme.typography.headlineMedium)
                    Text(">", color = FocusCyan, style = MaterialTheme.typography.headlineMedium)
                }
            }
        }
    }
}

@Composable
private fun WatchNextTile(
    item: WatchNextItem,
    poster: ImageBitmap?,
    editMode: Boolean,
    modifier: Modifier,
    onLaunch: () -> Unit,
    onOpenMenu: () -> Unit,
) {
    Card(
        onClick = onLaunch,
        modifier = modifier
            .width(BannerWidth)
            .height(TileHeight)
            .tvFocusScale()
            .tvSelectKeys(
                enabled = true,
                onActivate = onLaunch,
                onOpenActions = onOpenMenu,
            ),
        shape = CardDefaults.shape(shape = RoundedCornerShape(10.dp)),
        colors = CardDefaults.colors(
            containerColor = Elevated,
            focusedContainerColor = Elevated,
        ),
        scale = CardDefaults.scale(focusedScale = 1f),
        border = CardDefaults.border(
            border = if (editMode) {
                Border(
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x8838BDF8)),
                    shape = RoundedCornerShape(10.dp),
                )
            } else {
                Border.None
            },
            focusedBorder = Border(
                border = androidx.compose.foundation.BorderStroke(2.dp, Accent),
                shape = RoundedCornerShape(10.dp),
            ),
        ),
    ) {
        Box(Modifier.fillMaxSize()) {
            if (poster != null) {
                Image(
                    bitmap = poster,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF1A2433)),
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Color(0xCC070B14))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.sourceLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val progress = item.progress
                if (progress != null) {
                    Box(
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0x33FFFFFF)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(3.dp)
                                .background(FocusCyan),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Modifier.tvSelectKeys(
    enabled: Boolean,
    onActivate: () -> Unit,
    onOpenActions: () -> Unit,
): Modifier {
    val hold = remember { SelectHoldController() }
    val scope = rememberCoroutineScope()
    var timerJob by remember { mutableStateOf<Job?>(null) }
    val activate = rememberUpdatedState(onActivate)
    val openActions = rememberUpdatedState(onOpenActions)
    val keysEnabled = rememberUpdatedState(enabled)

    DisposableEffect(Unit) {
        onDispose {
            timerJob?.cancel()
            hold.reset()
        }
    }

    return onPreviewKeyEvent { event ->
        if (!keysEnabled.value) return@onPreviewKeyEvent false
        val native = event.nativeKeyEvent
        val select = event.key == Key.DirectionCenter ||
            event.key == Key.Enter ||
            event.key == Key.NumPadEnter
        val menuOrInfo = event.key == Key.Menu || event.key == Key.Info

        when {
            menuOrInfo && event.type == KeyEventType.KeyDown && native.repeatCount == 0 -> {
                timerJob?.cancel()
                hold.reset()
                if (hold.onMenuOrInfo() == HoldDecision.OpenActions) {
                    openActions.value()
                }
                true
            }
            menuOrInfo -> true
            select && event.type == KeyEventType.KeyDown -> {
                when (hold.onSelectDown(native.repeatCount, native.isLongPress)) {
                    HoldDecision.StartTimer -> {
                        timerJob?.cancel()
                        timerJob = scope.launch {
                            delay(hold.holdMs)
                            if (hold.onTimerFired() == HoldDecision.OpenActions) {
                                openActions.value()
                            }
                        }
                        true
                    }
                    HoldDecision.OpenActions -> {
                        timerJob?.cancel()
                        timerJob = null
                        openActions.value()
                        true
                    }
                    HoldDecision.Consume, HoldDecision.Ignore, HoldDecision.AllowClick -> true
                }
            }
            select && event.type == KeyEventType.KeyUp -> {
                timerJob?.cancel()
                timerJob = null
                when (hold.onSelectUp()) {
                    HoldDecision.Consume -> true
                    HoldDecision.AllowClick -> {
                        activate.value()
                        true
                    }
                    else -> true
                }
            }
            else -> false
        }
    }
}
