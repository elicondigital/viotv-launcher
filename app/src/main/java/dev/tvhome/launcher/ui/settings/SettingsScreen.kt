package dev.tvhome.launcher.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.tvhome.launcher.data.AppRecord
import dev.tvhome.launcher.ui.LauncherUiState
import dev.tvhome.launcher.ui.SettingsAction
import dev.tvhome.launcher.ui.SettingsPage
import dev.tvhome.launcher.ui.theme.Ink
import dev.tvhome.launcher.ui.theme.Muted

@Composable
fun SettingsScreen(
    state: LauncherUiState,
    onAction: (SettingsAction) -> Unit,
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(state.settingsPage) {
        if (state.settingsPage != SettingsPage.Rename && state.settingsPage != SettingsPage.Create) {
            runCatching { firstFocus.requestFocus() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 56.dp, vertical = 36.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.displayLarge, color = Ink)
        Spacer(Modifier.height(8.dp))
        Text(
            text = when (state.settingsPage) {
                SettingsPage.Root -> "Manage the home layout with the remote."
                SettingsPage.Hidden -> "Hidden apps stay installed and can be restored here."
                SettingsPage.Rows -> "Reorder, rename, or create rows."
                SettingsPage.Rename -> "Rename row"
                SettingsPage.Create -> "Create a custom row"
                SettingsPage.Discover -> "Add a free TMDB API key for Discover and Search. Plex is optional."
                SettingsPage.EditTmdb -> "TMDB API key"
                SettingsPage.EditPlexUrl -> "Plex server URL"
                SettingsPage.EditPlexToken -> "Plex token"
                SettingsPage.Backup -> "Backup files stay on this TV and omit Plex tokens."
            },
            style = MaterialTheme.typography.bodyLarge,
            color = Muted,
        )
        Spacer(Modifier.height(24.dp))

        when (state.settingsPage) {
            SettingsPage.Root -> RootSettings(state, firstFocus, onAction)
            SettingsPage.Hidden -> HiddenSettings(state, firstFocus, onAction)
            SettingsPage.Rows -> RowsSettings(state, firstFocus, onAction)
            SettingsPage.Discover -> DiscoverSettings(state, firstFocus, onAction)
            SettingsPage.Backup -> BackupSettings(state, firstFocus, onAction)
            SettingsPage.Rename, SettingsPage.Create, SettingsPage.EditTmdb, SettingsPage.EditPlexUrl, SettingsPage.EditPlexToken -> {
                TvKeyboard(
                    value = state.draftTitle,
                    onValueChange = { onAction(SettingsAction.DraftChanged(it)) },
                    onDone = { onAction(SettingsAction.ConfirmTitle) },
                    allowSymbols = state.settingsPage != SettingsPage.Rename && state.settingsPage != SettingsPage.Create,
                )
                Spacer(Modifier.height(16.dp))
                SettingsButton("Cancel") { onAction(SettingsAction.Back) }
            }
        }
    }
}

@Composable
private fun RootSettings(
    state: LauncherUiState,
    firstFocus: FocusRequester,
    onAction: (SettingsAction) -> Unit,
) {
    val hiddenCount = state.layout.hidden.size
    val clockLabel = if (state.layout.use24HourClock) "Clock: 24-hour" else "Clock: 12-hour"
    val weatherLabel = if (state.weatherPrefs.useFahrenheit) "Weather: °F" else "Weather: °C"
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.width(560.dp),
    ) {
        item {
            SettingsButton(clockLabel, Modifier.focusRequester(firstFocus)) {
                onAction(SettingsAction.ToggleClock)
            }
        }
        item { SettingsButton(weatherLabel) { onAction(SettingsAction.OpenWeather) } }
        item {
            SettingsButton(if (state.headerPrefs.dynamicBackdrops) "Dynamic Backdrops: On" else "Dynamic Backdrops: Off") {
                onAction(SettingsAction.ToggleDynamicBackdrops)
            }
        }
        item {
            SettingsButton(if (state.headerPrefs.showBtcWidget) "BTC widget: On" else "BTC widget: Off") {
                onAction(SettingsAction.ToggleBtcWidget)
            }
        }
        item {
            SettingsButton(if (state.headerPrefs.showF1Widget) "F1 widget: On" else "F1 widget: Off") {
                onAction(SettingsAction.ToggleF1Widget)
            }
        }
        item { SettingsButton("Hidden apps ($hiddenCount)") { onAction(SettingsAction.OpenHidden) } }
        item { SettingsButton("Manage rows") { onAction(SettingsAction.OpenRows) } }
        item { SettingsButton("Discover, Plex & Seen titles") { onAction(SettingsAction.OpenDiscoverSettings) } }
        item { SettingsButton("Backup Setup") { onAction(SettingsAction.BackupSetup) } }
        item { SettingsButton("Restore Setup") { onAction(SettingsAction.RestoreSetup) } }
        item { SettingsButton("Reset layout to defaults") { onAction(SettingsAction.ResetLayout) } }
        item { SettingsButton("Back to home") { onAction(SettingsAction.Back) } }
    }
}

@Composable
private fun BackupSettings(
    state: LauncherUiState,
    firstFocus: FocusRequester,
    onAction: (SettingsAction) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.width(720.dp)) {
        Text(
            text = state.backupMessage ?: "Backup or restore this launcher setup.",
            color = Ink,
            style = MaterialTheme.typography.bodyLarge,
        )
        SettingsButton("Backup Setup", Modifier.focusRequester(firstFocus)) { onAction(SettingsAction.BackupSetup) }
        SettingsButton("Restore Setup") { onAction(SettingsAction.RestoreSetup) }
        SettingsButton("Back") { onAction(SettingsAction.Back) }
    }
}

@Composable
private fun HiddenSettings(
    state: LauncherUiState,
    firstFocus: FocusRequester,
    onAction: (SettingsAction) -> Unit,
) {
    val hiddenApps = state.apps.filter { it.packageName in state.layout.hidden }
        .sortedBy { it.label.lowercase() }
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.width(560.dp),
    ) {
        if (hiddenApps.isEmpty()) {
            item {
                Text("No hidden apps.", color = Muted, style = MaterialTheme.typography.bodyLarge)
            }
            item {
                SettingsButton("Back", Modifier.focusRequester(firstFocus)) {
                    onAction(SettingsAction.Back)
                }
            }
        } else {
            items(hiddenApps, key = { it.packageName }, contentType = { "hidden" }) { app ->
                val modifier = if (app.packageName == hiddenApps.first().packageName) {
                    Modifier.focusRequester(firstFocus)
                } else {
                    Modifier
                }
                HiddenAppRow(app, modifier) { onAction(SettingsAction.Unhide(app.packageName)) }
            }
            item {
                SettingsButton("Back") { onAction(SettingsAction.Back) }
            }
        }
    }
}

@Composable
private fun HiddenAppRow(
    app: AppRecord,
    modifier: Modifier,
    onUnhide: () -> Unit,
) {
    SettingsButton("Unhide ${app.label}", modifier, onUnhide)
}

@Composable
private fun RowsSettings(
    state: LauncherUiState,
    firstFocus: FocusRequester,
    onAction: (SettingsAction) -> Unit,
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        items(state.layout.rows, key = { it.id }, contentType = { "row" }) { row ->
            val isFirst = row.id == state.layout.rows.first().id
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(row.title, style = MaterialTheme.typography.headlineMedium, color = Ink)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsButton(
                        "Move up",
                        if (isFirst) Modifier.focusRequester(firstFocus) else Modifier,
                    ) { onAction(SettingsAction.MoveRowUp(row.id)) }
                    SettingsButton("Move down") { onAction(SettingsAction.MoveRowDown(row.id)) }
                    SettingsButton("Rename") { onAction(SettingsAction.StartRename(row.id)) }
                    if (!row.builtIn) {
                        SettingsButton("Delete") { onAction(SettingsAction.DeleteRow(row.id)) }
                    }
                }
            }
        }
        item {
            SettingsButton("Create custom row") { onAction(SettingsAction.StartCreate) }
        }
        item {
            SettingsButton("Back") { onAction(SettingsAction.Back) }
        }
    }
}

@Composable
private fun DiscoverSettings(
    state: LauncherUiState,
    firstFocus: FocusRequester,
    onAction: (SettingsAction) -> Unit,
) {
    val tmdbLabel = if (state.discoverPrefs.tmdbApiKey.isBlank()) {
        "TMDB API key: not set"
    } else {
        "TMDB API key: custom"
    }
    val plexUrl = state.discoverPrefs.plexUrl.ifBlank { "not set" }
    val plexToken = if (state.discoverPrefs.plexToken.isBlank()) "not set" else "saved"
    val selectedServer = state.discoverPrefs.plexServers.find {
        it.uri == state.discoverPrefs.plexUrl || it.name == state.discoverPrefs.plexServerName
    }
    val plexServer = selectedServer?.displayName ?: state.discoverPrefs.plexServerName.ifBlank { plexUrl }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.width(620.dp)) {
        SettingsButton(tmdbLabel, Modifier.focusRequester(firstFocus)) { onAction(SettingsAction.EditTmdbKey) }
        SettingsButton(if (state.discoverPrefs.plexConfigured) "Plex connected: $plexServer" else "Connect Plex") {
            onAction(SettingsAction.ConnectPlex)
        }
        state.discoverPrefs.plexServers.forEach { server ->
            val selected = server.uri == state.discoverPrefs.plexUrl || server.name == state.discoverPrefs.plexServerName
            val prefix = if (selected) "Plex server: " else "Use Plex server: "
            SettingsButton("$prefix${server.displayName}") {
                onAction(SettingsAction.SelectPlexServer(server.clientIdentifier))
            }
        }
        if (state.discoverPrefs.plexConfigured) {
            SettingsButton("Disconnect Plex") { onAction(SettingsAction.DisconnectPlex) }
        }
        SettingsButton("Plex server URL: $plexUrl") { onAction(SettingsAction.EditPlexUrl) }
        SettingsButton("Plex token: $plexToken") { onAction(SettingsAction.EditPlexToken) }
        SettingsButton("Seen titles: ${state.seenCount}") { }
        SettingsButton("Not interested: ${state.dismissedCount}") { }
        SettingsButton("Reset Seen & Dismissed") { onAction(SettingsAction.ResetSeen) }
        SettingsButton("Back") { onAction(SettingsAction.Back) }
    }
}

@Composable
private fun SettingsButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.colors(
            containerColor = Color(0xFF1C222C),
            focusedContainerColor = Color(0xFF2A3342),
            contentColor = Ink,
            focusedContentColor = Ink,
        ),
        shape = ButtonDefaults.shape(shape = RoundedCornerShape(12.dp)),
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}
