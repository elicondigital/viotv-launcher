package dev.tvhome.launcher.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.tvhome.launcher.ui.theme.Ink
import dev.tvhome.launcher.ui.theme.Muted

@Composable
fun TvKeyboard(
    value: String,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit,
    allowSymbols: Boolean = false,
) {
    val firstFocus = remember { FocusRequester() }
    var lowercase by remember { mutableStateOf(allowSymbols) }
    LaunchedEffect(Unit) {
        runCatching { firstFocus.requestFocus() }
    }

    val letterRows = if (lowercase) {
        listOf(
            listOf("a", "b", "c", "d", "e", "f", "g", "h", "i", "j"),
            listOf("k", "l", "m", "n", "o", "p", "q", "r", "s", "t"),
            listOf("u", "v", "w", "x", "y", "z", "0", "1", "2", "3"),
            listOf("4", "5", "6", "7", "8", "9", "-", "Space", "Del", "Done"),
        )
    } else {
        listOf(
            listOf("A", "B", "C", "D", "E", "F", "G", "H", "I", "J"),
            listOf("K", "L", "M", "N", "O", "P", "Q", "R", "S", "T"),
            listOf("U", "V", "W", "X", "Y", "Z", "0", "1", "2", "3"),
            listOf("4", "5", "6", "7", "8", "9", "-", "Space", "Del", "Done"),
        )
    }
    val symbolRow = listOf(".", ":", "/", "?", "=", "&", "_", "+", "@", "Shift")
    val rows = if (allowSymbols) letterRows + listOf(symbolRow) else letterRows

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = value.ifBlank { "Type a value" },
            style = MaterialTheme.typography.headlineMedium,
            color = if (value.isBlank()) Muted else Ink,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        rows.forEachIndexed { rowIndex, keys ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                keys.forEachIndexed { keyIndex, key ->
                    val modifier = if (rowIndex == 0 && keyIndex == 0) {
                        Modifier
                            .weight(1f)
                            .focusRequester(firstFocus)
                    } else {
                        Modifier.weight(1f)
                    }
                    KeyButton(label = key, modifier = modifier) {
                        when (key) {
                            "Space" -> onValueChange("$value ")
                            "Del" -> if (value.isNotEmpty()) onValueChange(value.dropLast(1))
                            "Done" -> onDone()
                            "Shift" -> lowercase = !lowercase
                            else -> onValueChange(value + key)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyButton(
    label: String,
    modifier: Modifier,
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
        shape = ButtonDefaults.shape(shape = RoundedCornerShape(10.dp)),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}
