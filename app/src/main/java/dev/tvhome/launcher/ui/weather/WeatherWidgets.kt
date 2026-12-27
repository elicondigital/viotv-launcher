package dev.tvhome.launcher.ui.weather

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.tvhome.launcher.data.CyprusCities
import dev.tvhome.launcher.data.WeatherCodes
import dev.tvhome.launcher.data.WeatherFormat
import dev.tvhome.launcher.data.WeatherGlyph
import dev.tvhome.launcher.data.WeatherPrefs
import dev.tvhome.launcher.data.WeatherSnapshot
import dev.tvhome.launcher.ui.theme.Accent
import dev.tvhome.launcher.ui.theme.Charcoal
import dev.tvhome.launcher.ui.theme.Ink
import dev.tvhome.launcher.ui.theme.Muted

@Composable
fun WeatherPill(
    snapshot: WeatherSnapshot?,
    prefs: WeatherPrefs,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val city = CyprusCities.byId(prefs.cityId)
    val temp = snapshot?.let { WeatherFormat.temperature(it.temperatureC, prefs.useFahrenheit) } ?: "--°"
    val condition = snapshot?.let { WeatherCodes.label(it.weatherCode) } ?: "Weather"
    val glyph = snapshot?.let { WeatherCodes.glyph(it.weatherCode) } ?: WeatherGlyph.Cloudy

    Card(
        onClick = onClick,
        modifier = modifier,
        shape = CardDefaults.shape(shape = RoundedCornerShape(18.dp)),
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
                shape = RoundedCornerShape(18.dp),
            ),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WeatherGlyphIcon(glyph = glyph, modifier = Modifier.size(22.dp))
            Column {
                Text(temp, style = MaterialTheme.typography.titleMedium, color = Ink)
                Text(
                    text = "$condition · ${city.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Muted,
                )
            }
        }
    }
}

@Composable
fun WeatherSettingsDialog(
    prefs: WeatherPrefs,
    onSelectCity: (String) -> Unit,
    onToggleUnit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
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
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Weather", style = MaterialTheme.typography.headlineMedium, color = Ink)
            Text(
                "Choose a Cyprus city and temperature unit.",
                style = MaterialTheme.typography.bodyMedium,
                color = Muted,
            )
            CyprusCities.all.forEachIndexed { index, city ->
                val selected = city.id == prefs.cityId
                DialogButton(
                    label = if (selected) "${city.title}  ·  selected" else city.title,
                    modifier = if (index == 0) Modifier.focusRequester(firstFocus) else Modifier,
                    onClick = { onSelectCity(city.id) },
                )
            }
            DialogButton(
                label = if (prefs.useFahrenheit) "Units: °F" else "Units: °C",
                onClick = onToggleUnit,
            )
            DialogButton("Close", onClick = onDismiss)
        }
    }
}

@Composable
private fun DialogButton(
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

@Composable
fun WeatherGlyphIcon(
    glyph: WeatherGlyph,
    modifier: Modifier = Modifier,
    tint: Color = Ink,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (glyph) {
            WeatherGlyph.Clear -> {
                drawCircle(tint, radius = w * 0.22f, center = Offset(w * 0.5f, h * 0.5f))
                val ray = w * 0.08f
                listOf(
                    Offset(w * 0.5f, h * 0.12f) to Offset(w * 0.5f, h * 0.24f),
                    Offset(w * 0.5f, h * 0.76f) to Offset(w * 0.5f, h * 0.88f),
                    Offset(w * 0.12f, h * 0.5f) to Offset(w * 0.24f, h * 0.5f),
                    Offset(w * 0.76f, h * 0.5f) to Offset(w * 0.88f, h * 0.5f),
                ).forEach { (start, end) ->
                    drawLine(tint, start, end, strokeWidth = ray, cap = StrokeCap.Round)
                }
            }
            WeatherGlyph.PartlyCloudy, WeatherGlyph.Cloudy, WeatherGlyph.Fog -> {
                if (glyph == WeatherGlyph.PartlyCloudy) {
                    drawCircle(tint.copy(alpha = 0.9f), radius = w * 0.16f, center = Offset(w * 0.34f, h * 0.36f))
                }
                drawCircle(tint, radius = w * 0.18f, center = Offset(w * 0.38f, h * 0.58f))
                drawCircle(tint, radius = w * 0.22f, center = Offset(w * 0.58f, h * 0.52f))
                drawCircle(tint, radius = w * 0.16f, center = Offset(w * 0.74f, h * 0.60f))
                if (glyph == WeatherGlyph.Fog) {
                    drawLine(tint, Offset(w * 0.18f, h * 0.82f), Offset(w * 0.82f, h * 0.82f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
                }
            }
            WeatherGlyph.Rain, WeatherGlyph.Storm -> {
                drawCircle(tint, radius = w * 0.18f, center = Offset(w * 0.40f, h * 0.40f))
                drawCircle(tint, radius = w * 0.22f, center = Offset(w * 0.60f, h * 0.36f))
                drawLine(tint, Offset(w * 0.34f, h * 0.68f), Offset(w * 0.28f, h * 0.86f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.52f, h * 0.68f), Offset(w * 0.46f, h * 0.86f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.70f, h * 0.68f), Offset(w * 0.64f, h * 0.86f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                if (glyph == WeatherGlyph.Storm) {
                    drawLine(Accent, Offset(w * 0.56f, h * 0.58f), Offset(w * 0.46f, h * 0.78f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                }
            }
            WeatherGlyph.Snow -> {
                drawCircle(tint, radius = w * 0.18f, center = Offset(w * 0.50f, h * 0.38f))
                drawCircle(tint, radius = w * 0.06f, center = Offset(w * 0.32f, h * 0.74f))
                drawCircle(tint, radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.82f))
                drawCircle(tint, radius = w * 0.06f, center = Offset(w * 0.68f, h * 0.74f))
                drawCircle(color = Color.Transparent, radius = w * 0.2f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(width = 1f))
            }
        }
    }
}
