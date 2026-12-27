package dev.tvhome.launcher.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import dev.tvhome.launcher.data.ContinueItem
import dev.tvhome.launcher.data.DiscoverTitle
import dev.tvhome.launcher.data.HoldDecision
import dev.tvhome.launcher.data.SelectHoldController
import dev.tvhome.launcher.ui.theme.Elevated
import dev.tvhome.launcher.ui.theme.Ink
import dev.tvhome.launcher.ui.theme.Muted
import dev.tvhome.launcher.ui.theme.tvFocusScale
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val CardWidth = 168.dp
private val CardHeight = 96.dp
private val RowPad = PaddingValues(horizontal = 48.dp, vertical = 14.dp)
private val FocusCyan = Color(0xFF38BDF8)
private val FocusSlate = Color(0xFF1A2639)

@Composable
fun UnifiedContinueWatchingRow(
    items: List<ContinueItem>,
    posters: Map<Long, ImageBitmap>,
    firstTileFocus: FocusRequester?,
    onOpen: (ContinueItem) -> Unit,
    onFocused: (DiscoverTitle?) -> Unit = {},
) {
    if (items.isEmpty()) return
    Column {
        Text(
            text = "Continue Watching",
            style = MaterialTheme.typography.headlineMedium,
            color = Ink,
            modifier = Modifier.padding(start = 48.dp, bottom = 2.dp),
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = RowPad,
        ) {
            items(items, key = { it.id }, contentType = { "continue" }) { item ->
                val isFirst = firstTileFocus != null && item.id == items.first().id
                ContinueCard(
                    item = item,
                    poster = item.watchNextId?.let { posters[it] },
                    modifier = if (isFirst) Modifier.focusRequester(firstTileFocus!!) else Modifier,
                    onOpen = { onOpen(item) },
                    onFocused = { onFocused(item.discoverTitle) },
                )
            }
        }
    }
}

@Composable
private fun ContinueCard(
    item: ContinueItem,
    poster: ImageBitmap?,
    modifier: Modifier,
    onOpen: () -> Unit,
    onFocused: () -> Unit = {},
) {
    Card(
        onClick = onOpen,
        modifier = modifier
            .width(CardWidth)
            .height(CardHeight)
            .tvFocusScale()
            .onFocusChanged { if (it.isFocused) onFocused() }
            .continueKeys(onOpen),
        shape = CardDefaults.shape(shape = RoundedCornerShape(10.dp)),
        colors = CardDefaults.colors(containerColor = Elevated, focusedContainerColor = FocusSlate),
        scale = CardDefaults.scale(focusedScale = 1f),
        border = CardDefaults.border(
            focusedBorder = Border(
                border = androidx.compose.foundation.BorderStroke(2.dp, FocusCyan),
                shape = RoundedCornerShape(10.dp),
            ),
        ),
    ) {
        Box(Modifier.fillMaxSize()) {
            when {
                !item.posterUrl.isNullOrBlank() -> {
                    val context = LocalContext.current
                    val request = remember(item.posterUrl) {
                        ImageRequest.Builder(context)
                            .data(item.posterUrl)
                            .size(Size(336, 192))
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = request,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                poster != null -> Image(
                    bitmap = poster,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                else -> Box(Modifier.fillMaxSize().background(Color(0xFF1A2433)))
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Color(0xCC070B14))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(item.title, color = Ink, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(item.subtitle, color = Muted, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val progress = item.progress
                if (progress != null) {
                    Box(
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0x33FFFFFF)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(3.dp)
                                .background(FocusCyan),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Modifier.continueKeys(onOpen: () -> Unit): Modifier {
    val hold = remember { SelectHoldController() }
    val scope = rememberCoroutineScope()
    var timerJob by remember { mutableStateOf<Job?>(null) }
    val open = rememberUpdatedState(onOpen)
    DisposableEffect(Unit) {
        onDispose {
            timerJob?.cancel()
            hold.reset()
        }
    }
    return onPreviewKeyEvent { event ->
        val native = event.nativeKeyEvent
        val select = event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter
        val menuOrInfo = event.key == Key.Menu || event.key == Key.Info
        when {
            menuOrInfo && event.type == KeyEventType.KeyDown && native.repeatCount == 0 -> {
                open.value()
                true
            }
            menuOrInfo -> true
            select && event.type == KeyEventType.KeyDown -> {
                when (hold.onSelectDown(native.repeatCount, native.isLongPress)) {
                    HoldDecision.StartTimer -> {
                        timerJob?.cancel()
                        timerJob = scope.launch {
                            delay(hold.holdMs)
                            if (hold.onTimerFired() == HoldDecision.OpenActions) open.value()
                        }
                        true
                    }
                    HoldDecision.OpenActions -> {
                        timerJob?.cancel()
                        open.value()
                        true
                    }
                    else -> true
                }
            }
            select && event.type == KeyEventType.KeyUp -> {
                timerJob?.cancel()
                when (hold.onSelectUp()) {
                    HoldDecision.AllowClick -> {
                        open.value()
                        true
                    }
                    else -> true
                }
            }
            else -> false
        }
    }
}
