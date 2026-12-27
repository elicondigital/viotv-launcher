package dev.tvhome.launcher.ui.discover

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.tvhome.launcher.ui.LauncherUiState
import dev.tvhome.launcher.ui.theme.Charcoal
import dev.tvhome.launcher.ui.theme.Ink
import dev.tvhome.launcher.ui.theme.Muted

private val FocusCyan = Color(0xFF38BDF8)
private val FocusSlate = Color(0xFF1A2639)

@Composable
fun PlexConnectPanel(
    state: LauncherUiState,
    onStartPin: () -> Unit,
    onCancelPin: () -> Unit,
    onManual: () -> Unit,
    onDismiss: () -> Unit,
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(state.plexPinCode, state.plexLinking) {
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
                .width(560.dp)
                .background(Charcoal, RoundedCornerShape(18.dp))
                .padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Connect Plex", style = MaterialTheme.typography.displayLarge, color = Ink)
            val code = state.plexPinCode
            if (code != null) {
                Text(
                    "On your phone, go to plex.tv/link and enter:",
                    color = Muted,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = code,
                    color = Ink,
                    fontSize = 64.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 10.sp,
                )
                Text(
                    state.plexPinMessage ?: "Waiting for Plex sign-in…",
                    color = Muted,
                    style = MaterialTheme.typography.bodyLarge,
                )
                PanelButton("Cancel", firstFocus, onCancelPin)
            } else {
                Text(
                    "Sign in with plex.tv/link. No TV typing needed.",
                    color = Muted,
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (!state.plexPinMessage.isNullOrBlank()) {
                    Text(state.plexPinMessage ?: "", color = Ink, style = MaterialTheme.typography.bodyLarge)
                }
                PanelButton("Sign in with plex.tv/link", firstFocus, onStartPin)
                PanelButton("Manual Server URL & Token", onClick = onManual)
                PanelButton("Close", onClick = onDismiss)
            }
        }
    }
}

@Composable
private fun PanelButton(
    label: String,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier,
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
        shape = ButtonDefaults.shape(shape = RoundedCornerShape(12.dp)),
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}
