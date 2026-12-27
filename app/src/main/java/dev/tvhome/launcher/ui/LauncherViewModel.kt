package dev.tvhome.launcher.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.tvhome.launcher.BuildConfig
import dev.tvhome.launcher.LauncherApplication
import dev.tvhome.launcher.data.AppArtwork
import dev.tvhome.launcher.data.AppRecord
import dev.tvhome.launcher.data.AppRepository
import dev.tvhome.launcher.data.CyprusCities
import dev.tvhome.launcher.data.ContinueItem
import dev.tvhome.launcher.data.ContinueWatchingLogic
import dev.tvhome.launcher.data.CachedDiscoverCatalog
import dev.tvhome.launcher.data.DiscoverCatalogCache
import dev.tvhome.launcher.data.DiscoverCatalogCodec
import dev.tvhome.launcher.data.DiscoverFilter
import dev.tvhome.launcher.data.DiscoverFilterLogic
import dev.tvhome.launcher.data.DiscoverPills
import dev.tvhome.launcher.data.DiscoverPrefs
import dev.tvhome.launcher.data.DiscoverRow
import dev.tvhome.launcher.data.DiscoverStore
import dev.tvhome.launcher.data.DiscoverTitle
import dev.tvhome.launcher.data.BtcClient
import dev.tvhome.launcher.data.BtcFormat
import dev.tvhome.launcher.data.F1Client
import dev.tvhome.launcher.data.F1Parser
import dev.tvhome.launcher.data.HeaderPrefs
import dev.tvhome.launcher.data.HeaderStore
import dev.tvhome.launcher.data.HomeTab
import dev.tvhome.launcher.data.LauncherBackup
import dev.tvhome.launcher.data.LauncherBackupCodec
import dev.tvhome.launcher.data.LauncherBackupFiles
import dev.tvhome.launcher.data.PlexAuthClient
import dev.tvhome.launcher.data.PlexAuthParser
import dev.tvhome.launcher.data.PlexClient
import dev.tvhome.launcher.data.PlexServer
import dev.tvhome.launcher.data.SearchHit
import dev.tvhome.launcher.data.SearchMerge
import dev.tvhome.launcher.data.LayoutEngine
import dev.tvhome.launcher.data.LayoutState
import dev.tvhome.launcher.data.LayoutStore
import dev.tvhome.launcher.data.LiveTvApps
import dev.tvhome.launcher.data.MediaKind
import dev.tvhome.launcher.data.ShuffleLogic
import dev.tvhome.launcher.data.StreamService
import dev.tvhome.launcher.data.StreamingLauncher
import dev.tvhome.launcher.data.TitleDetail
import dev.tvhome.launcher.data.TmdbClient
import dev.tvhome.launcher.data.TmdbUnavailableException
import dev.tvhome.launcher.data.VisibleRow
import dev.tvhome.launcher.data.WatchNextItem
import dev.tvhome.launcher.data.WatchNextRepository
import dev.tvhome.launcher.data.WatchNextStore
import dev.tvhome.launcher.data.WeatherClient
import dev.tvhome.launcher.data.WeatherPrefs
import dev.tvhome.launcher.data.WeatherSnapshot
import dev.tvhome.launcher.data.WeatherStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@androidx.compose.runtime.Immutable
data class LauncherUiState(
    val loading: Boolean = true,
    val apps: List<AppRecord> = emptyList(),
    val layout: LayoutState = LayoutEngine.defaults(),
    val rows: List<VisibleRow> = emptyList(),
    val menuApp: AppRecord? = null,
    val menuPage: MenuPage = MenuPage.Root,
    val settingsOpen: Boolean = false,
    val settingsPage: SettingsPage = SettingsPage.Root,
    val renameRowId: String? = null,
    val creatingRow: Boolean = false,
    val draftTitle: String = "",
    val weather: WeatherSnapshot? = null,
    val weatherPrefs: WeatherPrefs = WeatherPrefs(),
    val weatherDialogOpen: Boolean = false,
    val reorderPackage: String? = null,
    val watchNext: List<WatchNextItem> = emptyList(),
    val watchPosters: Map<Long, ImageBitmap> = emptyMap(),
    val watchNextMenu: WatchNextItem? = null,
    val editMode: Boolean = false,
    val selectedTab: HomeTab = HomeTab.Apps,
    val discoverFilter: DiscoverFilter = DiscoverFilter.All,
    val discoverRows: List<DiscoverRow> = emptyList(),
    val discoverLoading: Boolean = false,
    val discoverError: String? = null,
    val discoverPrefs: DiscoverPrefs = DiscoverPrefs(),
    val watchlist: List<DiscoverTitle> = emptyList(),
    val seenCount: Int = 0,
    val dismissedCount: Int = 0,
    val titleDetail: TitleDetail? = null,
    val continueItems: List<ContinueItem> = emptyList(),
    val continueMenu: ContinueItem? = null,
    val plexConnectOpen: Boolean = false,
    val plexPinCode: String? = null,
    val plexPinMessage: String? = null,
    val plexLinking: Boolean = false,
    val plexStatus: String? = null,
    val plexReachable: Boolean = true,
    val headerPrefs: HeaderPrefs = HeaderPrefs(),
    val btcLabel: String? = null,
    val f1Label: String? = null,
    val previewTitle: DiscoverTitle? = null,
    val previewProviders: List<StreamService> = emptyList(),
    val searchOpen: Boolean = false,
    val searchQuery: String = "",
    val searchHits: List<SearchHit> = emptyList(),
    val searchLoading: Boolean = false,
    val searchSubmitted: Boolean = false,
    val backupMessage: String? = null,
)

enum class MenuPage { Root, MoveTo }

enum class SettingsPage { Root, Hidden, Rows, Rename, Create, Discover, EditTmdb, EditPlexUrl, EditPlexToken, Backup }

sealed interface MenuAction {
    data object MoveLeft : MenuAction
    data object MoveRight : MenuAction
    data object StartReorder : MenuAction
    data object OpenMoveTo : MenuAction
    data class MoveTo(val rowId: String) : MenuAction
    data object Hide : MenuAction
    data object AppInfo : MenuAction
    data object Back : MenuAction
}

sealed interface WatchNextAction {
    data object Resume : WatchNextAction
    data object Dismiss : WatchNextAction
    data object Back : WatchNextAction
}

sealed interface ContinueAction {
    data object Resume : ContinueAction
    data object Dismiss : ContinueAction
    data object MarkSeen : ContinueAction
    data object Back : ContinueAction
}

sealed interface SettingsAction {
    data object ToggleClock : SettingsAction
    data object OpenHidden : SettingsAction
    data object OpenRows : SettingsAction
    data class Unhide(val packageName: String) : SettingsAction
    data class MoveRowUp(val rowId: String) : SettingsAction
    data class MoveRowDown(val rowId: String) : SettingsAction
    data class StartRename(val rowId: String) : SettingsAction
    data object StartCreate : SettingsAction
    data class DeleteRow(val rowId: String) : SettingsAction
    data class DraftChanged(val value: String) : SettingsAction
    data object ConfirmTitle : SettingsAction
    data object ResetLayout : SettingsAction
    data object OpenWeather : SettingsAction
    data object OpenDiscoverSettings : SettingsAction
    data object EditTmdbKey : SettingsAction
    data object EditPlexUrl : SettingsAction
    data object EditPlexToken : SettingsAction
    data object ConnectPlex : SettingsAction
    data object DisconnectPlex : SettingsAction
    data object NextPlexServer : SettingsAction
    data class SelectPlexServer(val clientIdentifier: String) : SettingsAction
    data object ResetSeen : SettingsAction
    data object ToggleDynamicBackdrops : SettingsAction
    data object ToggleBtcWidget : SettingsAction
    data object ToggleF1Widget : SettingsAction
    data object BackupSetup : SettingsAction
    data object RestoreSetup : SettingsAction
    data object Back : SettingsAction
}

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val store = LayoutStore(application)
    private val weatherStore = WeatherStore(application)
    private val watchNextStore = WatchNextStore(application)
    private val watchNextRepository = WatchNextRepository(application, watchNextStore)
    private val discoverStore = DiscoverStore(application)
    private val headerStore = HeaderStore(application)
    private val catalogCache = DiscoverCatalogCache(application.cacheDir)
    private val memoryCatalog = java.util.concurrent.ConcurrentHashMap<DiscoverFilter, CachedDiscoverCatalog>()
    private val repository = AppRepository(application.packageManager, application.packageName)
    private val posterCache = mutableMapOf<Long, ImageBitmap?>()
    private var catalogRows: List<DiscoverRow> = emptyList()
    private var plexContinue: List<ContinueItem> = emptyList()
    private var shufflePages: Map<String, Int> = ShuffleLogic.ROW_IDS.associateWith { 1 }
    private var plexPinJob: Job? = null
    private var prefetchJob: Job? = null
    private var discoverGeneration = 0
    private var searchJob: Job? = null
    private var previewJob: Job? = null
    private var searchGeneration = 0

    private val _uiState = MutableStateFlow(
        LauncherUiState(
            layout = store.load(),
            weather = weatherStore.loadCache(),
            weatherPrefs = weatherStore.loadPrefs(),
            discoverPrefs = discoverStore.loadPrefs(),
            watchlist = DiscoverFilterLogic.watchlistVisible(discoverStore.watchlist(), discoverStore.seen()),
            seenCount = discoverStore.seen().size,
            dismissedCount = discoverStore.dismissed().size,
            headerPrefs = headerStore.loadPrefs(),
            btcLabel = headerStore.loadBtc()?.let(BtcFormat::pill),
        ),
    )
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    init {
        refresh()
        refreshWeather()
        refreshDiscover()
        refreshHeaderWidgets()
        viewModelScope.launch {
            (application as LauncherApplication).packageChanges.collect {
                repository.invalidateArtwork()
                refresh()
            }
        }
        viewModelScope.launch {
            while (isActive) {
                delay(WEATHER_REFRESH_MS)
                refreshWeather()
            }
        }
        viewModelScope.launch {
            while (isActive) {
                delay(HeaderStore.BTC_TTL_MS)
                refreshHeaderWidgets()
            }
        }
    }

    fun artwork(app: AppRecord): AppArtwork = repository.artwork(app)

    fun refresh() {
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) { repository.loadApps() }
            val watchNext = withContext(Dispatchers.IO) { watchNextRepository.load() }
            val posters = withContext(Dispatchers.IO) {
                watchNext.mapNotNull { item ->
                    val cached = posterCache[item.id]
                    val bitmap = cached ?: watchNextRepository.poster(item).also { posterCache[item.id] = it }
                    bitmap?.let { item.id to it }
                }.toMap()
            }
            _uiState.update { current ->
                val migrated = LayoutEngine.ensureBuiltInRows(current.layout)
                val pruned = LayoutEngine.prune(migrated, apps.map { it.packageName }.toSet())
                if (pruned != current.layout) {
                    store.save(pruned)
                }
                current.copy(
                    loading = false,
                    apps = apps,
                    layout = pruned,
                    rows = LayoutEngine.visibleRows(pruned, apps),
                    watchNext = watchNext,
                    watchPosters = posters,
                )
            }
            publishDiscover()
            publishContinue()
        }
        refreshWeather()
        refreshPlexContinue()
    }

    fun refreshWeather() {
        viewModelScope.launch {
            val prefs = _uiState.value.weatherPrefs
            val city = CyprusCities.byId(prefs.cityId)
            val snapshot = withContext(Dispatchers.IO) { WeatherClient.fetch(city) }
            if (snapshot != null) {
                weatherStore.saveCache(snapshot)
                _uiState.update { it.copy(weather = snapshot) }
            }
        }
    }

    fun launch(app: AppRecord) {
        if (_uiState.value.reorderPackage != null) {
            exitReorder()
            return
        }
        if (_uiState.value.editMode) {
            openMenu(app)
            return
        }
        val context = getApplication<Application>()
        val intent = repository.launchIntent(app.packageName)
        if (intent == null) {
            Toast.makeText(context, "Unable to open ${app.label}", Toast.LENGTH_SHORT).show()
            return
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
            .onFailure {
                Toast.makeText(context, "Unable to open ${app.label}", Toast.LENGTH_SHORT).show()
            }
    }

    fun launchWatchNext(item: WatchNextItem) {
        if (_uiState.value.editMode) {
            openWatchNextMenu(item)
            return
        }
        val context = getApplication<Application>()
        val uri = item.intentUri
        if (uri.isNullOrBlank()) {
            Toast.makeText(context, "Unable to resume ${item.title}", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = runCatching { Intent.parseUri(uri, Intent.URI_INTENT_SCHEME) }.getOrNull()
            ?: Intent(Intent.ACTION_VIEW, Uri.parse(uri))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
            .onFailure {
                Toast.makeText(context, "Unable to resume ${item.title}", Toast.LENGTH_SHORT).show()
            }
    }

    fun openSystemSettings() {
        val context = getApplication<Application>()
        val intent = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openMenu(app: AppRecord) {
        if (_uiState.value.reorderPackage != null) return
        _uiState.update {
            it.copy(menuApp = app, menuPage = MenuPage.Root, weatherDialogOpen = false, watchNextMenu = null)
        }
    }

    fun closeMenu() {
        _uiState.update { it.copy(menuApp = null, menuPage = MenuPage.Root) }
    }

    fun openWatchNextMenu(item: WatchNextItem) {
        _uiState.update { it.copy(watchNextMenu = item, menuApp = null, weatherDialogOpen = false) }
    }

    fun closeWatchNextMenu() {
        _uiState.update { it.copy(watchNextMenu = null) }
    }

    fun onWatchNextAction(action: WatchNextAction) {
        val item = _uiState.value.watchNextMenu ?: return
        when (action) {
            WatchNextAction.Resume -> {
                closeWatchNextMenu()
                launchWatchNext(item)
            }
            WatchNextAction.Dismiss -> {
                watchNextRepository.dismiss(item)
                posterCache.remove(item.id)
                _uiState.update {
                    it.copy(
                        watchNext = it.watchNext.filterNot { program -> program.id == item.id },
                        watchNextMenu = null,
                    )
                }
            }
            WatchNextAction.Back -> closeWatchNextMenu()
        }
    }

    fun openSettings() {
        _uiState.update {
            it.copy(
                settingsOpen = true,
                settingsPage = SettingsPage.Root,
                menuApp = null,
                weatherDialogOpen = false,
                watchNextMenu = null,
                reorderPackage = null,
                editMode = false,
                titleDetail = null,
                renameRowId = null,
                creatingRow = false,
                draftTitle = "",
            )
        }
    }

    fun closeSettings() {
        _uiState.update {
            it.copy(
                settingsOpen = false,
                settingsPage = SettingsPage.Root,
                renameRowId = null,
                creatingRow = false,
                draftTitle = "",
            )
        }
    }

    fun openWeatherDialog() {
        _uiState.update { it.copy(weatherDialogOpen = true, menuApp = null, watchNextMenu = null) }
    }

    fun closeWeatherDialog() {
        _uiState.update { it.copy(weatherDialogOpen = false) }
    }

    fun selectWeatherCity(cityId: String) {
        val prefs = _uiState.value.weatherPrefs.copy(cityId = cityId)
        weatherStore.savePrefs(prefs)
        _uiState.update { it.copy(weatherPrefs = prefs) }
        refreshWeather()
    }

    fun toggleWeatherUnit() {
        val prefs = _uiState.value.weatherPrefs.copy(useFahrenheit = !_uiState.value.weatherPrefs.useFahrenheit)
        weatherStore.savePrefs(prefs)
        _uiState.update { it.copy(weatherPrefs = prefs) }
    }

    fun reorderLeft() {
        val pkg = _uiState.value.reorderPackage ?: return
        updateLayout { LayoutEngine.moveLeft(it, _uiState.value.apps, pkg) }
    }

    fun reorderRight() {
        val pkg = _uiState.value.reorderPackage ?: return
        updateLayout { LayoutEngine.moveRight(it, _uiState.value.apps, pkg) }
    }

    fun exitReorder() {
        _uiState.update { it.copy(reorderPackage = null) }
    }

    fun toggleEditMode() {
        _uiState.update { it.copy(editMode = !it.editMode, menuApp = null, watchNextMenu = null) }
    }

    fun exitEditMode() {
        _uiState.update { it.copy(editMode = false) }
    }

    fun goHome() {
        closeMenu()
        closeSettings()
        closeWeatherDialog()
        closeWatchNextMenu()
        closeTitleDetail()
        closeContinueMenu()
        closePlexConnect()
        closeSearch()
        exitReorder()
        exitEditMode()
        onMediaFocused(null)
        _uiState.update { it.copy(selectedTab = HomeTab.Apps) }
    }

    fun selectTab(tab: HomeTab) {
        _uiState.update { it.copy(selectedTab = tab, editMode = if (tab == HomeTab.Apps) it.editMode else false) }
        if (tab == HomeTab.Discover && _uiState.value.discoverRows.isEmpty() && !_uiState.value.discoverLoading) {
            refreshDiscover()
        } else if (tab == HomeTab.Discover) {
            prefetchOtherProviders(_uiState.value.discoverFilter)
        }
        if (tab == HomeTab.Watchlist) {
            publishLibrary()
        }
    }

    fun setDiscoverFilter(filter: DiscoverFilter) {
        _uiState.update { it.copy(discoverFilter = filter) }
        if (filter == DiscoverFilter.Plex && !_uiState.value.discoverPrefs.plexConfigured) {
            openPlexConnect()
            return
        }
        val cached = cachedCatalog(filter)
        if (cached != null && DiscoverCatalogCodec.isFresh(cached.savedAtMs)) {
            applyCachedCatalog(filter, cached)
            prefetchOtherProviders(filter)
            return
        }
        refreshDiscover()
    }

    fun openPlexConnect() {
        _uiState.update {
            it.copy(
                plexConnectOpen = true,
                plexPinCode = null,
                plexPinMessage = null,
                plexLinking = false,
                discoverFilter = DiscoverFilter.Plex,
            )
        }
    }

    fun closePlexConnect() {
        plexPinJob?.cancel()
        plexPinJob = null
        _uiState.update {
            it.copy(plexConnectOpen = false, plexPinCode = null, plexPinMessage = null, plexLinking = false)
        }
    }

    fun openSearch() {
        _uiState.update {
            it.copy(
                searchOpen = true,
                searchQuery = "",
                searchHits = emptyList(),
                searchLoading = false,
                searchSubmitted = false,
                titleDetail = null,
            )
        }
    }

    fun closeSearch() {
        searchJob?.cancel()
        searchJob = null
        _uiState.update {
            it.copy(
                searchOpen = false,
                searchLoading = false,
            )
        }
    }

    fun onSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query, searchSubmitted = false) }
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update { it.copy(searchHits = emptyList(), searchLoading = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(450)
            runSearch(query)
        }
    }

    fun submitSearch() {
        searchJob?.cancel()
        searchJob = viewModelScope.launch { runSearch(_uiState.value.searchQuery) }
    }

    fun openSearchHit(hit: SearchHit) {
        closeSearch()
        openTitle(hit.title)
        if (hit.providers.isNotEmpty()) {
            _uiState.update { current ->
                val detail = current.titleDetail ?: return@update current
                current.copy(titleDetail = detail.copy(providers = hit.providers, loading = hit.title.kind != MediaKind.Plex))
            }
        }
    }

    fun onMediaFocused(title: DiscoverTitle?) {
        previewJob?.cancel()
        if (!_uiState.value.headerPrefs.dynamicBackdrops || title == null) {
            _uiState.update { it.copy(previewTitle = null, previewProviders = emptyList()) }
            return
        }
        previewJob = viewModelScope.launch {
            delay(450)
            val providers = if (title.kind == MediaKind.Plex) {
                listOf(StreamService.Plex)
            } else {
                emptyList()
            }
            _uiState.update { it.copy(previewTitle = title, previewProviders = providers) }
            if (title.kind != MediaKind.Plex) {
                val prefs = resolvedDiscoverPrefs()
                val resolved = withContext(Dispatchers.IO) {
                    runCatching { TmdbClient(prefs.tmdbApiKey, prefs.tmdbReadToken).cyprusProviders(title) }
                        .getOrDefault(emptyList())
                }
                if (_uiState.value.previewTitle?.key == title.key) {
                    _uiState.update { it.copy(previewProviders = resolved) }
                }
            }
        }
    }

    private suspend fun runSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _uiState.update { it.copy(searchHits = emptyList(), searchLoading = false, searchSubmitted = true) }
            return
        }
        val generation = ++searchGeneration
        _uiState.update { it.copy(searchLoading = true, searchSubmitted = true) }
        val prefs = resolvedDiscoverPrefs()
        val hits = withContext(Dispatchers.IO) {
            coroutineScope {
                val plex = async {
                    runCatching { PlexClient.searchAll(prefs, trimmed) }.getOrDefault(emptyList())
                        .map { SearchHit(title = it, providers = listOf(StreamService.Plex)) }
                }
                val tmdb = async {
                    val client = TmdbClient(prefs.tmdbApiKey, prefs.tmdbReadToken)
                    val titles = runCatching { client.searchMulti(trimmed) }.getOrDefault(emptyList()).take(8)
                    coroutineScope {
                        titles.map { title ->
                            async {
                                val providers = runCatching { client.cyprusProviders(title) }.getOrDefault(emptyList())
                                SearchHit(title = title, providers = providers)
                            }
                        }.map { it.await() }
                    }
                }
                SearchMerge.merge(plex.await(), tmdb.await())
            }
        }
        if (generation != searchGeneration) return
        _uiState.update { it.copy(searchHits = hits, searchLoading = false, searchSubmitted = true) }
    }

    private fun refreshHeaderWidgets() {
        viewModelScope.launch {
            val prefs = headerStore.loadPrefs()
            if (prefs.showBtcWidget) {
                val cached = headerStore.loadBtc()
                val fresh = cached != null && System.currentTimeMillis() - cached.fetchedAtMs < HeaderStore.BTC_TTL_MS
                val quote = if (fresh) cached else withContext(Dispatchers.IO) { BtcClient.fetch() } ?: cached
                if (quote != null) {
                    headerStore.saveBtc(quote)
                    _uiState.update { it.copy(btcLabel = BtcFormat.pill(quote)) }
                }
            } else {
                _uiState.update { it.copy(btcLabel = null) }
            }
            if (prefs.showF1Widget) {
                val label = withContext(Dispatchers.IO) { resolveF1Label() }
                _uiState.update { it.copy(f1Label = label) }
            } else {
                _uiState.update { it.copy(f1Label = null) }
            }
        }
    }

    private fun resolveF1Label(): String? {
        val now = Instant.now()
        val year = LocalDate.now().year
        val cached = headerStore.loadF1Cache()
        var races = if (cached != null && System.currentTimeMillis() - cached.second < HeaderStore.F1_TTL_MS) {
            F1Parser.parseRaces(cached.first)
        } else {
            emptyList()
        }
        if (F1Parser.nextRace(races, now) == null) {
            val currentRaw = F1Client.fetchRaw("current.json")
            val current = currentRaw?.let(F1Parser::parseRaces).orEmpty()
            val upcoming = F1Parser.nextRace(current, now)
            val nextYearRaw = if (upcoming == null) F1Client.fetchRaw("${year + 1}.json") else null
            val nextYearRaces = nextYearRaw?.let(F1Parser::parseRaces).orEmpty()
            val chosenRaw = when {
                upcoming != null -> currentRaw
                F1Parser.nextRace(nextYearRaces, now) != null -> nextYearRaw
                else -> currentRaw ?: F1Client.fetchRaw("$year.json")
            }
            if (!chosenRaw.isNullOrBlank()) {
                headerStore.saveF1Cache(chosenRaw, System.currentTimeMillis())
            }
            races = chosenRaw?.let(F1Parser::parseRaces).orEmpty()
        }
        val next = F1Parser.nextRace(races, now) ?: return null
        return F1Parser.countdownLabel(next, now)
    }

    private fun backupSetup() {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val backup = LauncherBackup(
                    layout = store.load(),
                    watchlist = discoverStore.watchlist(),
                    continueWatching = discoverStore.launchedContinue(),
                    seen = discoverStore.seen(),
                    dismissed = discoverStore.dismissed(),
                    continueDismissed = discoverStore.continueDismissed(),
                    weatherCityId = weatherStore.loadPrefs().cityId,
                    weatherFahrenheit = weatherStore.loadPrefs().useFahrenheit,
                    header = headerStore.loadPrefs(),
                )
                LauncherBackupFiles.write(getApplication(), LauncherBackupCodec.encode(backup))
            }
            _uiState.update { it.copy(settingsPage = SettingsPage.Backup, backupMessage = result.message) }
        }
    }

    private fun restoreSetup() {
        viewModelScope.launch {
            val found = withContext(Dispatchers.IO) { LauncherBackupFiles.read(getApplication()) }
            if (found == null) {
                _uiState.update {
                    it.copy(
                        settingsPage = SettingsPage.Backup,
                        backupMessage = "No backup file found. Copy tvhome-backup.json to Download or the app files folder.",
                    )
                }
                return@launch
            }
            val backup = LauncherBackupCodec.decode(found.second)
            if (backup == null) {
                _uiState.update {
                    it.copy(settingsPage = SettingsPage.Backup, backupMessage = "Could not read ${found.first}")
                }
                return@launch
            }
            store.save(backup.layout)
            discoverStore.saveWatchlist(backup.watchlist)
            discoverStore.saveLaunchedContinue(backup.continueWatching)
            discoverStore.replaceSeen(backup.seen)
            discoverStore.replaceDismissed(backup.dismissed)
            discoverStore.replaceContinueDismissed(backup.continueDismissed)
            weatherStore.savePrefs(
                _uiState.value.weatherPrefs.copy(
                    cityId = backup.weatherCityId,
                    useFahrenheit = backup.weatherFahrenheit,
                ),
            )
            headerStore.savePrefs(backup.header)
            _uiState.update {
                it.copy(
                    layout = backup.layout,
                    rows = LayoutEngine.visibleRows(backup.layout, it.apps),
                    weatherPrefs = weatherStore.loadPrefs(),
                    headerPrefs = backup.header,
                    settingsPage = SettingsPage.Backup,
                    backupMessage = "Restored setup from ${found.first}",
                )
            }
            publishLibrary()
            publishContinue()
            refreshWeather()
            refreshHeaderWidgets()
        }
    }

    fun startPlexPinLink() {
        plexPinJob?.cancel()
        plexPinJob = viewModelScope.launch {
            _uiState.update { it.copy(plexLinking = true, plexPinMessage = "Requesting a Plex code…", plexPinCode = null) }
            val clientId = discoverStore.clientIdentifier()
            val pin = withContext(Dispatchers.IO) { PlexAuthClient.createPin(clientId) }
            if (pin == null) {
                _uiState.update { it.copy(plexLinking = false, plexPinMessage = "Could not start Plex sign-in. Retry or use manual setup.") }
                return@launch
            }
            _uiState.update {
                it.copy(
                    plexLinking = true,
                    plexPinCode = pin.code.uppercase(),
                    plexPinMessage = "Waiting for Plex sign-in…",
                )
            }
            val deadline = System.currentTimeMillis() + pin.expiresIn.coerceAtLeast(60) * 1000L
            while (isActive && System.currentTimeMillis() < deadline) {
                delay(2_500)
                val polled = withContext(Dispatchers.IO) { PlexAuthClient.pollPin(clientId, pin) }
                val token = polled?.authToken
                if (!token.isNullOrBlank()) {
                    finishPlexLink(clientId, token)
                    return@launch
                }
            }
            _uiState.update {
                it.copy(plexLinking = false, plexPinMessage = "Plex sign-in timed out. Start again or use manual setup.")
            }
        }
    }

    fun cancelPlexPinLink() {
        plexPinJob?.cancel()
        plexPinJob = null
        _uiState.update { it.copy(plexLinking = false, plexPinCode = null, plexPinMessage = null) }
    }

    fun openManualPlexSetup() {
        closePlexConnect()
        openSettings()
        _uiState.update { it.copy(settingsPage = SettingsPage.Discover) }
    }

    fun openContinueMenu(item: ContinueItem) {
        _uiState.update { it.copy(continueMenu = item, titleDetail = null, watchNextMenu = null, menuApp = null) }
    }

    fun closeContinueMenu() {
        _uiState.update { it.copy(continueMenu = null) }
    }

    fun onContinueAction(action: ContinueAction) {
        val item = _uiState.value.continueMenu ?: return
        when (action) {
            ContinueAction.Resume -> {
                closeContinueMenu()
                resumeContinue(item)
            }
            ContinueAction.Dismiss -> {
                discoverStore.dismissContinue(item.id)
                item.watchNextId?.let { id ->
                    _uiState.value.watchNext.find { it.id == id }?.let { watchNextRepository.dismiss(it) }
                }
                closeContinueMenu()
                publishContinue()
            }
            ContinueAction.MarkSeen -> {
                discoverStore.dismissContinue(item.id)
                item.discoverTitle?.key?.let { discoverStore.markSeen(it) }
                item.watchNextId?.let { id ->
                    _uiState.value.watchNext.find { it.id == id }?.let { watchNextRepository.dismiss(it) }
                }
                closeContinueMenu()
                publishLibrary()
                publishDiscover()
                publishContinue()
            }
            ContinueAction.Back -> closeContinueMenu()
        }
    }

    private suspend fun finishPlexLink(clientId: String, token: String) {
        val resolved = withContext(Dispatchers.IO) {
            PlexAuthClient.resolveAll(PlexAuthClient.servers(clientId, token))
        }
        val servers = resolved.map { it.server }
        val picked = PlexAuthParser.pickReachable(resolved)
        if (picked == null) {
            _uiState.update {
                it.copy(
                    plexLinking = false,
                    plexPinCode = null,
                    plexPinMessage = "Signed in, but no Plex Media Server was found.",
                )
            }
            return
        }
        discoverStore.connectPlex(picked, servers, token)
        catalogCache.clear()
        memoryCatalog.clear()
        publishLibrary()
        closePlexConnect()
        refreshDiscover(force = true)
        refreshPlexContinue()
    }

    private fun resumeContinue(item: ContinueItem) {
        when (item.source) {
            dev.tvhome.launcher.data.ContinueSource.WatchNext -> {
                val watch = _uiState.value.watchNext.find { it.id == item.watchNextId }
                if (watch != null) launchWatchNext(watch)
            }
            else -> {
                val title = item.discoverTitle
                val service = item.service
                if (title != null && service != null) {
                    StreamingLauncher.watch(getApplication(), service, title, repository)
                }
            }
        }
    }

    private fun refreshPlexContinue() {
        viewModelScope.launch {
            val prefs = resolvedDiscoverPrefs()
            val titles = withContext(Dispatchers.IO) {
                val ready = ensurePlexReachable(prefs)
                PlexClient.continueWatching(ready)
            }
            plexContinue = titles.map { ContinueWatchingLogic.plexItem(it) }
            publishContinue()
        }
    }

    private fun publishContinue() {
        val watchNext = _uiState.value.watchNext.map { ContinueWatchingLogic.watchNextItem(it) }
        val merged = ContinueWatchingLogic.merge(
            plex = plexContinue,
            launched = discoverStore.launchedContinue(),
            watchNext = watchNext,
            dismissed = discoverStore.continueDismissed(),
            seen = discoverStore.seen(),
        )
        _uiState.update { it.copy(continueItems = merged) }
    }

    fun shuffleDiscover() {
        shufflePages = ShuffleLogic.nextPages(shufflePages)
        refreshDiscover(force = true)
    }

    fun retryDiscover() {
        refreshDiscover(force = true)
    }

    fun refreshDiscover(force: Boolean = false) {
        val filter = _uiState.value.discoverFilter
        val generation = ++discoverGeneration
        viewModelScope.launch {
            if (!force) {
                val cached = cachedCatalog(filter)
                if (cached != null && DiscoverCatalogCodec.isFresh(cached.savedAtMs)) {
                    applyCachedCatalog(filter, cached)
                    prefetchOtherProviders(filter)
                    refreshPlexContinue()
                    return@launch
                }
            } else {
                memoryCatalog.remove(filter)
                catalogCache.clear(filter)
            }
            val showSpinner = catalogRows.isEmpty() && _uiState.value.discoverRows.isEmpty()
            _uiState.update { it.copy(discoverLoading = showSpinner, discoverError = null) }
            val prefs = resolvedDiscoverPrefs()
            val result = withContext(Dispatchers.IO) {
                runCatching { loadFilterCatalog(filter, prefs, resolvePlex = force || filter == DiscoverFilter.Plex) }
            }
            if (generation != discoverGeneration) return@launch
            result.onSuccess { loaded ->
                catalogRows = loaded.rows
                plexContinue = loaded.continueWatching.map { ContinueWatchingLogic.plexItem(it) }
                if (filter != DiscoverFilter.Plex || loaded.plexReachable) {
                    rememberCatalog(filter, loaded.rows)
                }
                publishDiscover()
                publishContinue()
                _uiState.update {
                    it.copy(
                        discoverLoading = false,
                        discoverError = loaded.error,
                        plexStatus = loaded.plexStatus,
                        plexReachable = loaded.plexReachable,
                        discoverPrefs = discoverStore.loadPrefs(),
                    )
                }
                prefetchOtherProviders(filter)
            }.onFailure { error ->
                val message = (error as? TmdbUnavailableException)?.message
                    ?: "Discover could not reach TMDB. Check the network and retry."
                _uiState.update {
                    it.copy(
                        discoverLoading = false,
                        discoverError = message,
                    )
                }
                publishDiscover()
            }
        }
    }

    fun openTitle(title: DiscoverTitle) {
        if (_uiState.value.searchOpen) closeSearch()
        val inWatchlist = discoverStore.watchlist().any { it.key == title.key }
        _uiState.update {
            it.copy(
                titleDetail = TitleDetail(
                    title = title,
                    providers = if (title.kind == MediaKind.Plex) listOf(StreamService.Plex) else emptyList(),
                    inWatchlist = inWatchlist,
                    loading = title.kind != MediaKind.Plex,
                ),
            )
        }
        if (title.kind == MediaKind.Plex) return
        viewModelScope.launch {
            val prefs = resolvedDiscoverPrefs()
            val detailed = withContext(Dispatchers.IO) {
                val client = TmdbClient(prefs.tmdbApiKey, prefs.tmdbReadToken)
                val full = runCatching { client.details(title) }.getOrDefault(title)
                val providers = runCatching { client.cyprusProviders(full) }.getOrDefault(emptyList())
                full to providers
            }
            _uiState.update { current ->
                val open = current.titleDetail ?: return@update current
                if (open.title.key != title.key) return@update current
                current.copy(
                    titleDetail = open.copy(
                        title = detailed.first,
                        providers = detailed.second,
                        loading = false,
                    ),
                )
            }
        }
    }

    fun closeTitleDetail() {
        _uiState.update { it.copy(titleDetail = null) }
    }

    fun watchOn(service: StreamService) {
        val title = _uiState.value.titleDetail?.title ?: return
        if (service != StreamService.Plex) {
            val recorded = ContinueWatchingLogic.recordLaunch(
                discoverStore.launchedContinue(),
                ContinueWatchingLogic.streamingItem(title, service, System.currentTimeMillis()),
            )
            discoverStore.saveLaunchedContinue(recorded)
            publishContinue()
        }
        StreamingLauncher.watch(getApplication(), service, title, repository)
    }

    fun toggleWatchlist() {
        val detail = _uiState.value.titleDetail ?: return
        val added = discoverStore.toggleWatchlist(detail.title)
        publishLibrary()
        _uiState.update { it.copy(titleDetail = detail.copy(inWatchlist = added, title = detail.title)) }
    }

    fun removeFromWatchlist() {
        val detail = _uiState.value.titleDetail ?: return
        if (detail.inWatchlist) {
            discoverStore.toggleWatchlist(detail.title)
        }
        publishLibrary()
        closeTitleDetail()
    }

    fun markTitleSeen() {
        val key = _uiState.value.titleDetail?.title?.key ?: return
        discoverStore.markSeen(key)
        publishLibrary()
        publishDiscover()
        publishContinue()
        closeTitleDetail()
    }

    fun markTitleNotInterested() {
        val key = _uiState.value.titleDetail?.title?.key ?: return
        discoverStore.markDismissed(key)
        publishLibrary()
        publishDiscover()
        closeTitleDetail()
    }

    private data class LoadedCatalog(
        val rows: List<DiscoverRow>,
        val continueWatching: List<DiscoverTitle>,
        val plexStatus: String?,
        val plexReachable: Boolean,
        val error: String?,
    )

    private fun applyCachedCatalog(filter: DiscoverFilter, cached: CachedDiscoverCatalog) {
        catalogRows = cached.rows
        publishDiscover()
        val prefs = discoverStore.loadPrefs()
        val plexStatus = if (filter == DiscoverFilter.Plex && prefs.plexConfigured) {
            "Connected to ${prefs.plexServerName.ifBlank { "Plex" }}"
        } else {
            _uiState.value.plexStatus
        }
        _uiState.update {
            it.copy(
                discoverLoading = false,
                discoverError = null,
                plexStatus = plexStatus,
                plexReachable = true,
            )
        }
    }

    private fun cachedCatalog(filter: DiscoverFilter): CachedDiscoverCatalog? {
        memoryCatalog[filter]?.let { return it }
        val disk = catalogCache.load(filter) ?: return null
        memoryCatalog[filter] = disk
        return disk
    }

    private fun rememberCatalog(filter: DiscoverFilter, rows: List<DiscoverRow>) {
        val cached = CachedDiscoverCatalog(rows = rows, savedAtMs = System.currentTimeMillis())
        memoryCatalog[filter] = cached
        catalogCache.save(filter, cached)
    }

    private suspend fun loadFilterCatalog(
        filter: DiscoverFilter,
        prefs: DiscoverPrefs,
        resolvePlex: Boolean,
    ): LoadedCatalog {
        val ready = if (resolvePlex) ensurePlexReachable(prefs) else prefs
        val plexCatalog = if (ready.plexConfigured) PlexClient.loadCatalog(ready) else null
        val continueWatching = plexCatalog?.continueWatching ?: emptyList()
        if (filter == DiscoverFilter.Plex) {
            return LoadedCatalog(
                rows = plexCatalog?.rows.orEmpty(),
                continueWatching = continueWatching,
                plexStatus = plexCatalog?.status ?: if (ready.plexConfigured) null else "Connect Plex to browse this server.",
                plexReachable = plexCatalog?.reachable ?: false,
                error = if (plexCatalog?.reachable == false) plexCatalog.status else null,
            )
        }
        val tmdbRows = TmdbClient(ready.tmdbApiKey, ready.tmdbReadToken).discoverRows(filter, shufflePages)
        val rows = tmdbRows.toMutableList()
        if (ready.plexConfigured && filter == DiscoverFilter.All) {
            val recent = plexCatalog?.rows?.find { it.id == "plex_recent" }
            if (recent != null && recent.titles.isNotEmpty()) {
                rows += recent.copy(title = "Recently Added on Plex")
            }
        }
        return LoadedCatalog(
            rows = rows,
            continueWatching = continueWatching,
            plexStatus = plexCatalog?.status,
            plexReachable = plexCatalog?.reachable ?: true,
            error = null,
        )
    }

    private fun ensurePlexReachable(prefs: DiscoverPrefs): DiscoverPrefs {
        if (!prefs.plexConfigured && prefs.plexAccountToken.isBlank() && prefs.plexServers.isEmpty()) {
            return prefs
        }
        val lookupToken = prefs.plexAccountToken.ifBlank { prefs.plexToken }
        val discovered = if (lookupToken.isNotBlank()) {
            PlexAuthClient.servers(discoverStore.clientIdentifier(), lookupToken).ifEmpty { prefs.plexServers }
        } else {
            prefs.plexServers
        }
        if (discovered.isEmpty()) {
            if (prefs.plexConfigured && PlexAuthClient.probe(prefs.plexUrl, prefs.plexToken)) return prefs
            return prefs
        }
        val resolved = PlexAuthClient.resolveAll(discovered)
        val current = resolved.find { result ->
            result.server.uri == prefs.plexUrl || result.server.name == prefs.plexServerName
        }
        val picked = when {
            current?.reachable == true -> current.server
            else -> PlexAuthParser.pickReachable(resolved)
        } ?: return prefs
        discoverStore.connectPlex(picked, resolved.map { it.server }, prefs.plexAccountToken)
        return resolvedDiscoverPrefs()
    }

    private fun prefetchOtherProviders(current: DiscoverFilter) {
        prefetchJob?.cancel()
        prefetchJob = viewModelScope.launch(Dispatchers.IO) {
            val prefs = resolvedDiscoverPrefs()
            DiscoverPills.filters().filter { it != current }.forEach { filter ->
                val cached = cachedCatalog(filter)
                if (cached != null && DiscoverCatalogCodec.isFresh(cached.savedAtMs)) return@forEach
                if (filter == DiscoverFilter.Plex && !prefs.plexConfigured) return@forEach
                runCatching {
                    val loaded = loadFilterCatalog(filter, prefs, resolvePlex = false)
                    rememberCatalog(filter, loaded.rows)
                }
            }
        }
    }

    private fun selectPlexServer(server: PlexServer) {
        viewModelScope.launch {
            val resolved = withContext(Dispatchers.IO) { PlexAuthClient.resolve(server).server }
            discoverStore.selectPlexServer(resolved)
            memoryCatalog.remove(DiscoverFilter.Plex)
            catalogCache.clear(DiscoverFilter.Plex)
            publishLibrary()
            refreshDiscover(force = true)
            refreshPlexContinue()
        }
    }

    private fun resolvedDiscoverPrefs(): DiscoverPrefs {
        val stored = discoverStore.loadPrefs()
        return stored.copy(
            tmdbApiKey = stored.tmdbApiKey.ifBlank { BuildConfig.TMDB_API_KEY },
            tmdbReadToken = stored.tmdbReadToken.ifBlank { BuildConfig.TMDB_READ_ACCESS_TOKEN },
        )
    }

    private fun publishLibrary() {
        val seen = discoverStore.seen()
        _uiState.update {
            it.copy(
                watchlist = DiscoverFilterLogic.watchlistVisible(discoverStore.watchlist(), seen),
                seenCount = seen.size,
                dismissedCount = discoverStore.dismissed().size,
                discoverPrefs = discoverStore.loadPrefs(),
            )
        }
    }

    private fun publishDiscover() {
        val live = LiveTvApps.pick(_uiState.value.apps.filter { it.packageName !in _uiState.value.layout.hidden })
        val visible = DiscoverFilterLogic.visibleRows(
            catalogRows,
            seen = discoverStore.seen(),
            dismissed = discoverStore.dismissed(),
        ).toMutableList()
        if (live.isNotEmpty() && _uiState.value.discoverFilter != DiscoverFilter.Plex) {
            visible += DiscoverRow(id = "live_tv", title = "Live TV Quick Launch", liveApps = live)
        } else if (live.isNotEmpty() && visible.none { it.id == "live_tv" } && _uiState.value.discoverFilter == DiscoverFilter.All) {
            visible += DiscoverRow(id = "live_tv", title = "Live TV Quick Launch", liveApps = live)
        }
        _uiState.update { it.copy(discoverRows = visible) }
    }

    fun onMenuAction(action: MenuAction) {
        val app = _uiState.value.menuApp ?: return
        when (action) {
            MenuAction.MoveLeft -> updateLayout { LayoutEngine.moveLeft(it, _uiState.value.apps, app.packageName) }
            MenuAction.MoveRight -> updateLayout { LayoutEngine.moveRight(it, _uiState.value.apps, app.packageName) }
            MenuAction.StartReorder -> {
                closeMenu()
                _uiState.update { it.copy(reorderPackage = app.packageName) }
            }
            MenuAction.OpenMoveTo -> _uiState.update { it.copy(menuPage = MenuPage.MoveTo) }
            is MenuAction.MoveTo -> {
                updateLayout { LayoutEngine.moveToRow(it, app.packageName, action.rowId) }
                closeMenu()
            }
            MenuAction.Hide -> {
                updateLayout { LayoutEngine.hide(it, app.packageName) }
                closeMenu()
            }
            MenuAction.AppInfo -> {
                val context = getApplication<Application>()
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", app.packageName, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(intent) }
                closeMenu()
            }
            MenuAction.Back -> {
                if (_uiState.value.menuPage == MenuPage.MoveTo) {
                    _uiState.update { it.copy(menuPage = MenuPage.Root) }
                } else {
                    closeMenu()
                }
            }
        }
    }

    fun onSettingsAction(action: SettingsAction) {
        when (action) {
            SettingsAction.ToggleClock -> updateLayout {
                LayoutEngine.setUse24HourClock(it, !it.use24HourClock)
            }
            SettingsAction.OpenHidden -> _uiState.update { it.copy(settingsPage = SettingsPage.Hidden) }
            SettingsAction.OpenRows -> _uiState.update { it.copy(settingsPage = SettingsPage.Rows) }
            is SettingsAction.Unhide -> updateLayout { LayoutEngine.unhide(it, action.packageName) }
            is SettingsAction.MoveRowUp -> updateLayout { LayoutEngine.moveRow(it, action.rowId, -1) }
            is SettingsAction.MoveRowDown -> updateLayout { LayoutEngine.moveRow(it, action.rowId, 1) }
            is SettingsAction.StartRename -> {
                val title = _uiState.value.layout.rows.find { it.id == action.rowId }?.title.orEmpty()
                _uiState.update {
                    it.copy(
                        settingsPage = SettingsPage.Rename,
                        renameRowId = action.rowId,
                        creatingRow = false,
                        draftTitle = title,
                    )
                }
            }
            SettingsAction.StartCreate -> _uiState.update {
                it.copy(
                    settingsPage = SettingsPage.Create,
                    creatingRow = true,
                    renameRowId = null,
                    draftTitle = "",
                )
            }
            is SettingsAction.DeleteRow -> updateLayout { LayoutEngine.deleteRow(it, action.rowId) }
            is SettingsAction.DraftChanged -> _uiState.update { it.copy(draftTitle = action.value) }
            SettingsAction.ConfirmTitle -> {
                val state = _uiState.value
                when (state.settingsPage) {
                    SettingsPage.EditTmdb, SettingsPage.EditPlexUrl, SettingsPage.EditPlexToken -> {
                        val current = discoverStore.loadPrefs()
                        val next = when (state.settingsPage) {
                            SettingsPage.EditTmdb -> current.copy(tmdbApiKey = state.draftTitle.trim())
                            SettingsPage.EditPlexUrl -> current.copy(plexUrl = state.draftTitle.trim())
                            else -> current.copy(plexToken = state.draftTitle.trim())
                        }
                        discoverStore.savePrefs(next)
                        memoryCatalog.clear()
                        catalogCache.clear()
                        publishLibrary()
                        refreshDiscover(force = true)
                        refreshPlexContinue()
                        _uiState.update { it.copy(settingsPage = SettingsPage.Discover, draftTitle = "") }
                    }
                    else -> {
                        if (state.creatingRow) {
                            val id = "custom_" + UUID.randomUUID().toString().take(8)
                            updateLayout { LayoutEngine.createRow(it, state.draftTitle, id) }
                        } else {
                            val rowId = state.renameRowId
                            if (rowId != null) {
                                updateLayout { LayoutEngine.renameRow(it, rowId, state.draftTitle) }
                            }
                        }
                        _uiState.update {
                            it.copy(
                                settingsPage = SettingsPage.Rows,
                                creatingRow = false,
                                renameRowId = null,
                                draftTitle = "",
                            )
                        }
                    }
                }
            }
            SettingsAction.ResetLayout -> updateLayout { LayoutEngine.resetLayout(it) }
            SettingsAction.OpenWeather -> {
                closeSettings()
                openWeatherDialog()
            }
            SettingsAction.OpenDiscoverSettings -> _uiState.update {
                it.copy(settingsPage = SettingsPage.Discover, draftTitle = "")
            }
            SettingsAction.EditTmdbKey -> _uiState.update {
                it.copy(settingsPage = SettingsPage.EditTmdb, draftTitle = it.discoverPrefs.tmdbApiKey)
            }
            SettingsAction.EditPlexUrl -> _uiState.update {
                it.copy(settingsPage = SettingsPage.EditPlexUrl, draftTitle = it.discoverPrefs.plexUrl)
            }
            SettingsAction.EditPlexToken -> _uiState.update {
                it.copy(settingsPage = SettingsPage.EditPlexToken, draftTitle = it.discoverPrefs.plexToken)
            }
            SettingsAction.ConnectPlex -> {
                closeSettings()
                _uiState.update { it.copy(selectedTab = HomeTab.Discover) }
                openPlexConnect()
            }
            SettingsAction.DisconnectPlex -> {
                discoverStore.disconnectPlex()
                plexContinue = emptyList()
                memoryCatalog.remove(DiscoverFilter.Plex)
                catalogCache.clear(DiscoverFilter.Plex)
                publishLibrary()
                publishContinue()
                refreshDiscover(force = true)
            }
            SettingsAction.NextPlexServer -> {
                val prefs = discoverStore.loadPrefs()
                val servers = prefs.plexServers
                if (servers.size > 1) {
                    val index = servers.indexOfFirst { it.uri == prefs.plexUrl }.let { if (it < 0) 0 else it }
                    selectPlexServer(servers[(index + 1) % servers.size])
                }
            }
            is SettingsAction.SelectPlexServer -> {
                val server = discoverStore.loadPrefs().plexServers.find { it.clientIdentifier == action.clientIdentifier }
                if (server != null) selectPlexServer(server)
            }
            SettingsAction.ResetSeen -> {
                discoverStore.resetSeenAndDismissed()
                publishLibrary()
                publishDiscover()
            }
            SettingsAction.ToggleDynamicBackdrops -> {
                val next = headerStore.loadPrefs().copy(dynamicBackdrops = !headerStore.loadPrefs().dynamicBackdrops)
                headerStore.savePrefs(next)
                _uiState.update { it.copy(headerPrefs = next, previewTitle = if (next.dynamicBackdrops) it.previewTitle else null) }
            }
            SettingsAction.ToggleBtcWidget -> {
                val next = headerStore.loadPrefs().copy(showBtcWidget = !headerStore.loadPrefs().showBtcWidget)
                headerStore.savePrefs(next)
                _uiState.update { it.copy(headerPrefs = next) }
                refreshHeaderWidgets()
            }
            SettingsAction.ToggleF1Widget -> {
                val next = headerStore.loadPrefs().copy(showF1Widget = !headerStore.loadPrefs().showF1Widget)
                headerStore.savePrefs(next)
                _uiState.update { it.copy(headerPrefs = next) }
                refreshHeaderWidgets()
            }
            SettingsAction.BackupSetup -> backupSetup()
            SettingsAction.RestoreSetup -> restoreSetup()
            SettingsAction.Back -> {
                when (_uiState.value.settingsPage) {
                    SettingsPage.Root -> closeSettings()
                    SettingsPage.Rename, SettingsPage.Create -> _uiState.update {
                        it.copy(
                            settingsPage = SettingsPage.Rows,
                            creatingRow = false,
                            renameRowId = null,
                            draftTitle = "",
                        )
                    }
                    SettingsPage.EditTmdb, SettingsPage.EditPlexUrl, SettingsPage.EditPlexToken -> _uiState.update {
                        it.copy(settingsPage = SettingsPage.Discover, draftTitle = "")
                    }
                    SettingsPage.Backup -> _uiState.update { it.copy(settingsPage = SettingsPage.Root, backupMessage = null) }
                    else -> _uiState.update { it.copy(settingsPage = SettingsPage.Root) }
                }
            }
        }
    }

    private fun updateLayout(transform: (LayoutState) -> LayoutState) {
        _uiState.update { current ->
            val next = transform(current.layout)
            store.save(next)
            current.copy(
                layout = next,
                rows = LayoutEngine.visibleRows(next, current.apps),
            )
        }
    }

    companion object {
        private const val WEATHER_REFRESH_MS = 30 * 60 * 1000L
    }
}
