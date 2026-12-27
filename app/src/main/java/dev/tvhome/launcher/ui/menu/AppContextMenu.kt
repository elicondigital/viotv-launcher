package dev.tvhome.launcher.ui.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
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
import dev.tvhome.launcher.data.RowDef
import dev.tvhome.launcher.data.WatchNextItem
import dev.tvhome.launcher.ui.MenuAction
import dev.tvhome.launcher.ui.MenuPage
import dev.tvhome.launcher.ui.WatchNextAction
import dev.tvhome.launcher.ui.theme.Charcoal
import dev.tvhome.launcher.ui.theme.Ink
import dev.tvhome.launcher.ui.theme.Muted

@Composable
fun AppContextMenu(
    app: AppRecord,
    page: MenuPage,
    rows: List<RowDef>,
    onAction: (MenuAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(page) {
        runCatching { firstFocus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC07090C)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(420.dp)
                .background(Charcoal, RoundedCornerShape(18.dp))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(app.label, style = MaterialTheme.typography.headlineMedium, color = Ink)
            Text(
                text = if (page == MenuPage.Root) "App options" else "Move to category",
                style = MaterialTheme.typography.bodyMedium,
                color = Muted,
            )

            if (page == MenuPage.Root) {
                MenuButton("Reorder", firstFocus) { onAction(MenuAction.StartReorder) }
                MenuButton("Move left") { onAction(MenuAction.MoveLeft) }
                MenuButton("Move right") { onAction(MenuAction.MoveRight) }
                MenuButton("Move to category") { onAction(MenuAction.OpenMoveTo) }
                MenuButton("Hide app") { onAction(MenuAction.Hide) }
                MenuButton("App info") { onAction(MenuAction.AppInfo) }
                MenuButton("Cancel") { onDismiss() }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(rows, key = { it.id }) { row ->
                        val modifier = if (row.id == rows.first().id) {
                            Modifier.focusRequester(firstFocus)
                        } else {
                            Modifier
                        }
                        MenuButton(row.title, modifier = modifier) {
                            onAction(MenuAction.MoveTo(row.id))
                        }
                    }
                    item {
                        MenuButton("Back") { onAction(MenuAction.Back) }
                    }
                }
            }
        }
    }
}

@Composable
fun WatchNextContextMenu(
    item: WatchNextItem,
    onAction: (WatchNextAction) -> Unit,
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(item.id) {
        runCatching { firstFocus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC07090C)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(420.dp)
                .background(Charcoal, RoundedCornerShape(18.dp))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(item.title, style = MaterialTheme.typography.headlineMedium, color = Ink)
            Text(item.sourceLabel, style = MaterialTheme.typography.bodyMedium, color = Muted)
            MenuButton("Resume", firstFocus) { onAction(WatchNextAction.Resume) }
            MenuButton("Dismiss") { onAction(WatchNextAction.Dismiss) }
            MenuButton("Cancel") { onAction(WatchNextAction.Back) }
        }
    }
}

@Composable
private fun MenuButton(
    label: String,
    focusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val applied = if (focusRequester != null) {
        modifier.focusRequester(focusRequester)
    } else {
        modifier
    }
    Button(
        onClick = onClick,
        modifier = applied.fillMaxWidth(),
        colors = ButtonDefaults.colors(
            containerColor = Color(0xFF1C222C),
            focusedContainerColor = Color(0xFF1A2639),
            contentColor = Ink,
            focusedContentColor = Color.White,
        ),
        shape = ButtonDefaults.shape(shape = RoundedCornerShape(12.dp)),
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}
