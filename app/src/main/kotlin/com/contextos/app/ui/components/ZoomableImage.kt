package com.contextos.app.ui.components

import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import coil3.compose.AsyncImage
import java.io.File

private const val MAX_ZOOM_SCALE = 6f

/**
 * Pinch-zoom + pan wrapper for a bitmap-backed composable (§7.1: zoomable
 * screenshot in the entry detail).
 */
@Composable
fun ZoomableImage(
    image: File?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    placeholder: @Composable () -> Unit,
) {
    if (image == null || !image.exists()) {
        placeholder()
        return
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, MAX_ZOOM_SCALE)
                        offset = if (scale > 1f) offset + pan else Offset.Zero
                    }
                }.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
    ) {
        AsyncImage(
            model = image,
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
