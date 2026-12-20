package dev.srwalkerb.duckhq.ui.reader

import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntSize
import dev.srwalkerb.duckhq.data.settings.PageFit

/**
 * Página com pinça para zoom, toque duplo e arraste quando ampliada.
 * Sem zoom, o gesto de deslizar passa para o pager (virar a página).
 */
@Composable
fun ZoomableImage(
    bitmap: ImageBitmap,
    fit: PageFit,
    onTap: (Offset, IntSize) -> Unit,
    modifier: Modifier = Modifier,
) {
    var scale by remember(bitmap) { mutableFloatStateOf(1f) }
    var offset by remember(bitmap) { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }

    fun clamp(o: Offset, s: Float): Offset {
        val maxX = size.width * (s - 1f) / 2f
        val maxY = size.height * (s - 1f) / 2f
        return Offset(o.x.coerceIn(-maxX, maxX), o.y.coerceIn(-maxY, maxY))
    }

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .clipToBounds()
            .pointerInput(bitmap) {
                detectTapGestures(
                    onTap = { onTap(it, this.size) },
                    onDoubleTap = { p ->
                        if (scale > 1.05f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                            val center = Offset(this.size.width / 2f, this.size.height / 2f)
                            offset = clamp((center - p) * (scale - 1f), scale)
                        }
                    },
                )
            }
            .pointerInput(bitmap) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pointers = event.changes.count { it.pressed }
                        if (pointers > 1 || scale > 1.01f) {
                            val newScale = (scale * event.calculateZoom()).coerceIn(1f, 5f)
                            scale = newScale
                            offset = if (newScale <= 1.01f) Offset.Zero else clamp(offset + event.calculatePan(), newScale)
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
    ) {
        size = IntSize(constraints.maxWidth, constraints.maxHeight)
        val layer = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            translationX = offset.x
            translationY = offset.y
        }
        val tallerThanScreen = bitmap.height.toFloat() / bitmap.width > maxHeight.value / maxWidth.value
        when {
            fit == PageFit.WIDTH && tallerThanScreen -> {
                Box(layer.fillMaxSize().verticalScroll(rememberScrollState())) {
                    Image(bitmap, null, Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
                }
            }
            fit == PageFit.HEIGHT -> {
                Box(layer.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Image(bitmap, null, Modifier.fillMaxHeight(), contentScale = ContentScale.FillHeight)
                }
            }
            else -> Image(bitmap, null, layer.fillMaxSize(), contentScale = ContentScale.Fit)
        }
    }
}
