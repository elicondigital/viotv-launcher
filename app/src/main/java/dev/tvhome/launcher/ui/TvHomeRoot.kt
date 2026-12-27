package dev.tvhome.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.tvhome.launcher.data.AppArtwork
import dev.tvhome.launcher.data.AppRecord
import dev.tvhome.launcher.data.ContinueItem
import dev.tvhome.launcher.data.DiscoverFilter
import dev.tvhome.launcher.data.DiscoverTitle
import dev.tvhome.launcher.data.HomeTab
import dev.tvhome.launcher.data.StreamService
import dev.tvhome.launcher.data.WatchNextItem
import dev.tvhome.launcher.ui.ContinueAction
import dev.tvhome.launcher.ui.discover.PlexConnectPanel
import dev.tvhome.launcher.ui.discover.TitleDetailOverlay
import dev.tvhome.launcher.ui.home.HomeScreen
import dev.tvhome.launcher.ui.search.SearchOverlay
import dev.tvhome.launcher.data.SearchHit
import dev.tvhome.launcher.ui.menu.AppContextMenu
import dev.tvhome.launcher.ui.menu.ContinueActionMenu
import dev.tvhome.launcher.ui.menu.WatchNextContextMenu
import dev.tvhome.launcher.ui.settings.SettingsScreen
import dev.tvhome.launcher.ui.theme.AmbientBackground
import dev.tvhome.launcher.ui.weather.WeatherSettingsDialog

@Composable
fun TvHomeRoot(
    state: LauncherUiState,
    artwork: (AppRecord) -> AppArtwork,
    onLaunch: (AppRecord) -> Unit,
    onOpenMenu: (AppRecord) -> Unit,
    onCloseMenu: () -> Unit,
    onMenuAction: (MenuAction) -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    onSettingsAction: (SettingsAction) -> Unit,
    onOpenWeatherSettings: () -> Unit,
    onCloseWeatherSettings: () -> Unit,
    onSelectWeatherCity: (String) -> Unit,
    onToggleWeatherUnit: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onLaunchWatchNext: (WatchNextItem) -> Unit,
    onOpenWatchNextMenu: (WatchNextItem) -> Unit,
    onWatchNextAction: (WatchNextAction) -> Unit,
    onReorderLeft: () -> Unit,
    onReorderRight: () -> Unit,
    onExitReorder: () -> Unit,
    onToggleEditMode: () -> Unit,
    onExitEditMode: () -> Unit,
    onSelectTab: (HomeTab) -> Unit,
    onDiscoverFilter: (DiscoverFilter) -> Unit,
    onShuffleDiscover: () -> Unit,
    onRetryDiscover: () -> Unit,
    onOpenTitle: (DiscoverTitle) -> Unit,
    onCloseTitle: () -> Unit,
    onWatchTitle: (StreamService) -> Unit,
    onToggleWatchlist: () -> Unit,
    onRemoveWatchlist: () -> Unit,
    onMarkSeen: () -> Unit,
    onMarkNotInterested: () -> Unit,
    onOpenContinue: (ContinueItem) -> Unit,
    onContinueAction: (ContinueAction) -> Unit,
    onStartPlexPin: () -> Unit,
    onCancelPlexPin: () -> Unit,
    onManualPlex: () -> Unit,
    onClosePlexConnect: () -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSearchQuery: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onOpenSearchHit: (SearchHit) -> Unit,
    onMediaFocused: (dev.tvhome.launcher.data.DiscoverTitle?) -> Unit,
    onHomePressed: () -> Unit,
) {
    BackHandler(
        enabled = state.menuApp != null ||
            state.settingsOpen ||
            state.weatherDialogOpen ||
            state.watchNextMenu != null ||
            state.reorderPackage != null ||
            state.editMode ||
            state.titleDetail != null ||
            state.continueMenu != null ||
            state.plexConnectOpen ||
            state.searchOpen ||
            state.selectedTab != HomeTab.Apps,
    ) {
        when {
            state.continueMenu != null -> onContinueAction(ContinueAction.Back)
            state.searchOpen -> onCloseSearch()
            state.plexConnectOpen -> onClosePlexConnect()
            state.titleDetail != null -> onCloseTitle()
            state.menuApp != null -> onMenuAction(MenuAction.Back)
            state.watchNextMenu != null -> onWatchNextAction(WatchNextAction.Back)
            state.weatherDialogOpen -> onCloseWeatherSettings()
            state.reorderPackage != null -> onExitReorder()
            state.settingsOpen -> onSettingsAction(SettingsAction.Back)
            state.editMode -> onExitEditMode()
            state.selectedTab != HomeTab.Apps -> onSelectTab(HomeTab.Apps)
            else -> onHomePressed()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBackground(
            backdropUrl = if (state.headerPrefs.dynamicBackdrops) state.previewTitle?.backdropUrl else null,
        )

        if (state.settingsOpen) {
            SettingsScreen(
                state = state,
                onAction = onSettingsAction,
            )
        } else {
            HomeScreen(
                state = state,
                artwork = artwork,
                onLaunch = onLaunch,
                onOpenMenu = onOpenMenu,
                onOpenSettings = onOpenSettings,
                onOpenWeatherSettings = onOpenWeatherSettings,
                onOpenSystemSettings = onOpenSystemSettings,
                onLaunchWatchNext = onLaunchWatchNext,
                onOpenWatchNextMenu = onOpenWatchNextMenu,
                onReorderLeft = onReorderLeft,
                onReorderRight = onReorderRight,
                onExitReorder = onExitReorder,
                onToggleEditMode = onToggleEditMode,
                onSelectTab = onSelectTab,
                onDiscoverFilter = onDiscoverFilter,
                onShuffleDiscover = onShuffleDiscover,
                onRetryDiscover = onRetryDiscover,
                onOpenTitle = onOpenTitle,
                onOpenContinue = onOpenContinue,
                onOpenSearch = onOpenSearch,
                onMediaFocused = onMediaFocused,
            )
        }

        val menuApp = state.menuApp
        if (menuApp != null) {
            AppContextMenu(
                app = menuApp,
                page = state.menuPage,
                rows = state.layout.rows,
                onAction = onMenuAction,
                onDismiss = onCloseMenu,
            )
        }

        val watchItem = state.watchNextMenu
        if (watchItem != null) {
            WatchNextContextMenu(
                item = watchItem,
                onAction = onWatchNextAction,
            )
        }

        if (state.weatherDialogOpen) {
            WeatherSettingsDialog(
                prefs = state.weatherPrefs,
                onSelectCity = onSelectWeatherCity,
                onToggleUnit = onToggleWeatherUnit,
                onDismiss = onCloseWeatherSettings,
            )
        }

        val continueItem = state.continueMenu
        if (continueItem != null) {
            ContinueActionMenu(item = continueItem, onAction = onContinueAction)
        }

        if (state.searchOpen) {
            SearchOverlay(
                state = state,
                onQueryChange = onSearchQuery,
                onSubmit = onSubmitSearch,
                onOpenHit = onOpenSearchHit,
                onClose = onCloseSearch,
            )
        }

        if (state.plexConnectOpen) {
            PlexConnectPanel(
                state = state,
                onStartPin = onStartPlexPin,
                onCancelPin = onCancelPlexPin,
                onManual = onManualPlex,
                onDismiss = onClosePlexConnect,
            )
        }

        val detail = state.titleDetail
        if (detail != null) {
            TitleDetailOverlay(
                detail = detail,
                onWatch = onWatchTitle,
                onToggleWatchlist = onToggleWatchlist,
                onSeen = onMarkSeen,
                onDismissed = onMarkNotInterested,
                onRemoveWatchlist = onRemoveWatchlist,
                showRemoveWatchlist = state.selectedTab == HomeTab.Watchlist,
            )
        }
    }
}
