package dev.tvhome.launcher.ui.theme

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size as CoilSize

private val ObsidianTop = Color(0xFF070B14)
private val MidnightBottom = Color(0xFF0C1426)
private val Cyan = Color(0xFF38BDF8)
private val Indigo = Color(0xFF6366F1)
private val Mint = Color(0xFF2DD4BF)

@Composable
fun AmbientBackground(
    modifier: Modifier = Modifier,
    backdropUrl: String? = null,
) {
    val bitmap = remember { renderAmbientBitmap() }
    Box(modifier = modifier.fillMaxSize()) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )
        Crossfade(targetState = backdropUrl, animationSpec = tween(420), label = "backdrop") { url ->
            if (!url.isNullOrBlank()) {
                val context = LocalContext.current
                val request = remember(url) {
                    ImageRequest.Builder(context)
                        .data(largeBackdropUrl(url))
                        .size(CoilSize(1280, 720))
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x99070B14), Color(0xCC070B14), Color(0xF2070B14)),
                            ),
                        ),
                )
            }
        }
    }
}

internal fun largeBackdropUrl(url: String): String {
    return url.replace("/t/p/w500/", "/t/p/w1280/")
        .replace("/t/p/w780/", "/t/p/w1280/")
}

internal fun renderAmbientBitmap(width: Int = 1280, height: Int = 720): ImageBitmap {
    val image = ImageBitmap(width, height)
    val canvas = Canvas(image)
    CanvasDrawScope().draw(
        density = Density(1f),
        layoutDirection = LayoutDirection.Ltr,
        canvas = canvas,
        size = Size(width.toFloat(), height.toFloat()),
    ) {
        drawAmbient()
    }
    return image
}

private fun DrawScope.drawAmbient() {
    val w = size.width
    val h = size.height
    val base = Brush.verticalGradient(listOf(ObsidianTop, MidnightBottom, Color(0xFF080D18)))
    val facets = listOf(
        facet(0f, h * 0.08f, w * 0.42f, 0f, w * 0.58f, h * 0.34f, w * 0.12f, h * 0.40f),
        facet(w * 0.46f, 0f, w, h * 0.06f, w * 0.92f, h * 0.38f, w * 0.40f, h * 0.28f),
        facet(w * 0.08f, h * 0.36f, w * 0.48f, h * 0.30f, w * 0.40f, h * 0.62f, 0f, h * 0.58f),
        facet(w * 0.52f, h * 0.32f, w, h * 0.40f, w * 0.96f, h * 0.70f, w * 0.48f, h * 0.64f),
        facet(0f, h * 0.62f, w * 0.36f, h * 0.58f, w * 0.28f, h, 0f, h),
        facet(w * 0.34f, h * 0.66f, w * 0.78f, h * 0.60f, w * 0.70f, h, w * 0.22f, h),
        facet(w * 0.72f, h * 0.64f, w, h * 0.70f, w, h, w * 0.66f, h),
    )
    val facetColors = listOf(
        Color(0x33141E33),
        Color(0x2E18243C),
        Color(0x33101A2C),
        Color(0x2A1A2740),
        Color(0x40101828),
        Color(0x3A0E1624),
        Color(0x44101826),
    )
    val rimPaths = listOf(
        edge(0f, h * 0.08f, w * 0.42f, 0f, w * 0.58f, h * 0.34f),
        edge(w * 0.46f, 0f, w, h * 0.06f, w * 0.92f, h * 0.38f),
        edge(w * 0.52f, h * 0.32f, w, h * 0.40f, w * 0.96f, h * 0.70f),
    )
    val rimColors = listOf(Cyan.copy(alpha = 0.28f), Indigo.copy(alpha = 0.26f), Mint.copy(alpha = 0.22f))
    val vignette = Brush.verticalGradient(
        colors = listOf(Color.Transparent, Color(0x66070B14), Color(0xCC070B14)),
        startY = h * 0.18f,
        endY = h,
    )
    val radialVignette = Brush.radialGradient(
        colors = listOf(Color.Transparent, Color(0x99050810)),
        center = Offset(w / 2f, h / 2f),
        radius = size.maxDimension * 0.74f,
    )

    drawRect(brush = base)
    facets.forEachIndexed { index, path ->
        drawPath(path, facetColors[index])
    }

    val horizonY = h * 0.58f
    val vanishX = w * 0.50f
    for (i in 0..10) {
        val t = i / 10f
        val y = horizonY + (h - horizonY) * (t * t)
        val alpha = 0.05f + 0.10f * t
        drawLine(
            color = Cyan.copy(alpha = alpha),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 1.2f,
        )
    }
    for (i in -8..8) {
        val x = vanishX + i * (w * 0.09f)
        drawLine(
            color = Indigo.copy(alpha = 0.10f),
            start = Offset(vanishX, horizonY),
            end = Offset(x, h),
            strokeWidth = 1.1f,
        )
    }

    val hexR = w * 0.028f
    for (row in 0..3) {
        for (col in 0..8) {
            val cx = w * 0.08f + col * hexR * 2.4f + if (row % 2 == 0) 0f else hexR * 1.2f
            val cy = h * 0.10f + row * hexR * 2.1f
            drawPath(hex(cx, cy, hexR), Mint.copy(alpha = 0.08f), style = Stroke(width = 1.2f))
        }
    }

    rimPaths.forEachIndexed { index, path ->
        drawPath(path, rimColors[index], style = Stroke(width = 2.2f, cap = StrokeCap.Round))
    }

    drawRect(brush = vignette)
    drawRect(brush = radialVignette)
}

private fun facet(
    x1: Float, y1: Float,
    x2: Float, y2: Float,
    x3: Float, y3: Float,
    x4: Float, y4: Float,
): Path = Path().apply {
    moveTo(x1, y1)
    lineTo(x2, y2)
    lineTo(x3, y3)
    lineTo(x4, y4)
    close()
}

private fun edge(
    x1: Float, y1: Float,
    x2: Float, y2: Float,
    x3: Float, y3: Float,
): Path = Path().apply {
    moveTo(x1, y1)
    lineTo(x2, y2)
    lineTo(x3, y3)
}

private fun hex(cx: Float, cy: Float, r: Float): Path = Path().apply {
    for (i in 0 until 6) {
        val angle = Math.toRadians((60.0 * i) - 30.0)
        val x = cx + (r * kotlin.math.cos(angle)).toFloat()
        val y = cy + (r * kotlin.math.sin(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}
