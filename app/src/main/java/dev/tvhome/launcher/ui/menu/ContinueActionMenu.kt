package dev.tvhome.launcher.ui.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import dev.tvhome.launcher.data.ContinueItem
import dev.tvhome.launcher.ui.ContinueAction
import dev.tvhome.launcher.ui.theme.Charcoal
import dev.tvhome.launcher.ui.theme.Ink
import dev.tvhome.launcher.ui.theme.Muted

@Composable
fun ContinueActionMenu(
    item: ContinueItem,
    onAction: (ContinueAction) -> Unit,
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
            Text(item.subtitle, style = MaterialTheme.typography.bodyMedium, color = Muted)
            ActionButton("Resume", firstFocus) { onAction(ContinueAction.Resume) }
            ActionButton("Dismiss") { onAction(ContinueAction.Dismiss) }
            ActionButton("Mark Seen") { onAction(ContinueAction.MarkSeen) }
            ActionButton("Cancel") { onAction(ContinueAction.Back) }
        }
    }
}

@Composable
private fun ActionButton(
    label: String,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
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
