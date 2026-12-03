package org.hogwarts.android.feature.magazine.ui.reader

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize

/** Pure zoom maths, kept apart so it is unit-testable. Origin of the transform is the centre. */
internal object ZoomMath {
    const val MIN_SCALE = 1f
    const val MAX_SCALE = 5f
    const val DOUBLE_TAP_SCALE = 2.5f

    /** The pan limit per axis: the zoomed content may not leave a gap at the edge. */
    fun clampOffset(offset: Offset, scale: Float, width: Float, height: Float): Offset {
        val maxX = width * (scale - 1f) / 2f
        val maxY = height * (scale - 1f) / 2f
        return Offset(offset.x.coerceIn(-maxX, maxX), offset.y.coerceIn(-maxY, maxY))
    }

    /** Zoom by [zoom] around the screen point [focus], then pan by [pan]; the point under the fingers stays put. */
    fun transform(offset: Offset, scale: Float, zoom: Float, focus: Offset, pan: Offset, width: Float, height: Float): Pair<Float, Offset> {
        val newScale = (scale * zoom).coerceIn(MIN_SCALE, MAX_SCALE)
        val ratio = newScale / scale
        val rel = focus - Offset(width / 2f, height / 2f)
        val raw = pan + rel - (rel - offset) * ratio
        return newScale to clampOffset(raw, newScale, width, height)
    }
}

/**
 * Pinch and double-tap zoom with pan. While the page is not zoomed a single finger is left
 * unconsumed so the pager can swipe; once zoomed (or with two fingers) the gesture is ours.
 * [onZoomed] reports whether the page is zoomed so the pager can switch its own scrolling off.
 */
@Composable
fun ZoomablePage(
    isCurrent: Boolean,
    onZoomed: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }

    // A page the reader swiped away from returns to fit.
    LaunchedEffect(isCurrent) {
        if (!isCurrent) {
            scale = 1f
            offset = Offset.Zero
        }
    }
    LaunchedEffect(scale, isCurrent) { if (isCurrent) onZoomed(scale > 1.01f) }

    Box(
        modifier
            .onSizeChanged { size = it }
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { tap ->
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    if (scale > 1f) {
                        scale = 1f
                        offset = Offset.Zero
                    } else {
                        val (s, o) = ZoomMath.transform(offset, scale, ZoomMath.DOUBLE_TAP_SCALE, tap, Offset.Zero, w, h)
                        scale = s
                        offset = o
                    }
                })
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val fingers = event.changes.count { it.pressed }
                        if (fingers > 1 || scale > 1f) {
                            val (s, o) = ZoomMath.transform(
                                offset, scale, event.calculateZoom(), event.calculateCentroid(useCurrent = false),
                                event.calculatePan(), size.width.toFloat(), size.height.toFloat(),
                            )
                            scale = s
                            offset = o
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            },
    ) { content() }
}
