package dev.tvhome.launcher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tvhome.launcher.ui.LauncherViewModel
import dev.tvhome.launcher.ui.TvHomeRoot
import dev.tvhome.launcher.ui.theme.TvHomeTheme

class MainActivity : ComponentActivity() {
    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TvHomeTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                TvHomeRoot(
                    state = state,
                    artwork = viewModel::artwork,
                    onLaunch = viewModel::launch,
                    onOpenMenu = viewModel::openMenu,
                    onCloseMenu = viewModel::closeMenu,
                    onMenuAction = viewModel::onMenuAction,
                    onOpenSettings = viewModel::openSettings,
                    onCloseSettings = viewModel::closeSettings,
                    onSettingsAction = viewModel::onSettingsAction,
                    onOpenWeatherSettings = viewModel::openWeatherDialog,
                    onCloseWeatherSettings = viewModel::closeWeatherDialog,
                    onSelectWeatherCity = viewModel::selectWeatherCity,
                    onToggleWeatherUnit = viewModel::toggleWeatherUnit,
                    onOpenSystemSettings = viewModel::openSystemSettings,
                    onLaunchWatchNext = viewModel::launchWatchNext,
                    onOpenWatchNextMenu = viewModel::openWatchNextMenu,
                    onWatchNextAction = viewModel::onWatchNextAction,
                    onReorderLeft = viewModel::reorderLeft,
                    onReorderRight = viewModel::reorderRight,
                    onExitReorder = viewModel::exitReorder,
                    onToggleEditMode = viewModel::toggleEditMode,
                    onExitEditMode = viewModel::exitEditMode,
                    onSelectTab = viewModel::selectTab,
                    onDiscoverFilter = viewModel::setDiscoverFilter,
                    onShuffleDiscover = viewModel::shuffleDiscover,
                    onRetryDiscover = viewModel::retryDiscover,
                    onOpenTitle = viewModel::openTitle,
                    onCloseTitle = viewModel::closeTitleDetail,
                    onWatchTitle = viewModel::watchOn,
                    onToggleWatchlist = viewModel::toggleWatchlist,
                    onRemoveWatchlist = viewModel::removeFromWatchlist,
                    onMarkSeen = viewModel::markTitleSeen,
                    onMarkNotInterested = viewModel::markTitleNotInterested,
                    onOpenContinue = viewModel::openContinueMenu,
                    onContinueAction = viewModel::onContinueAction,
                    onStartPlexPin = viewModel::startPlexPinLink,
                    onCancelPlexPin = viewModel::cancelPlexPinLink,
                    onManualPlex = viewModel::openManualPlexSetup,
                    onClosePlexConnect = viewModel::closePlexConnect,
                    onOpenSearch = viewModel::openSearch,
                    onCloseSearch = viewModel::closeSearch,
                    onSearchQuery = viewModel::onSearchQuery,
                    onSubmitSearch = viewModel::submitSearch,
                    onOpenSearchHit = viewModel::openSearchHit,
                    onMediaFocused = viewModel::onMediaFocused,
                    onHomePressed = viewModel::goHome,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        viewModel.goHome()
    }
}
