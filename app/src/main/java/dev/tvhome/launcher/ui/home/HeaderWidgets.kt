package dev.tvhome.launcher.ui.home

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.tvhome.launcher.ui.theme.Ink

@Composable
fun HeaderInfoPill(
    text: String,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = {},
        modifier = modifier,
        shape = CardDefaults.shape(shape = RoundedCornerShape(16.dp)),
        colors = CardDefaults.colors(
            containerColor = Color(0x66141A22),
            focusedContainerColor = Color(0xFF1A2639),
            contentColor = Ink,
            focusedContentColor = Color.White,
        ),
        scale = CardDefaults.scale(focusedScale = 1.04f),
        border = CardDefaults.border(
            focusedBorder = Border(
                border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFF38BDF8)),
                shape = RoundedCornerShape(16.dp),
            ),
        ),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = Ink,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            maxLines = 1,
        )
    }
}
