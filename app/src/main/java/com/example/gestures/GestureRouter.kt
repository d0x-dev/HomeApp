package com.example.gestures

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.core.GestureTrigger
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Conflict-safe vertical/corner/two-finger/pinch gesture router.
 * Horizontal swipes pass untouched to the Home HorizontalPager.
 */
fun Modifier.launcherGestureRouter(
    enabled: Boolean,
    onGesture: (GestureTrigger) -> Unit
): Modifier {
    if (!enabled) return this
    return this.pointerInput(enabled) {
        val swipeThresholdPx = 96.dp.toPx()
        val topZonePx = 180.dp.toPx()

        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val startX = down.position.x
            val startY = down.position.y
            val width = size.width.toFloat()

            var maxPointers = 1
            var lastY1 = startY
            var initialSpan = -1f
            var lastSpan = -1f

            while (true) {
                val event = awaitPointerEvent()
                val pressed = event.changes.filter { it.pressed }
                if (pressed.size > maxPointers) maxPointers = pressed.size

                if (pressed.size >= 2) {
                    val p0 = pressed[0].position
                    val p1 = pressed[1].position
                    val span = hypot(p1.x - p0.x, p1.y - p0.y)
                    if (initialSpan < 0f) initialSpan = span
                    lastSpan = span
                    lastY1 = (p0.y + p1.y) / 2f
                } else if (pressed.size == 1) {
                    lastY1 = pressed[0].position.y
                }

                if (pressed.isEmpty()) {
                    val end = event.changes.firstOrNull()?.position ?: down.position
                    val dx = end.x - startX
                    val dy = lastY1 - startY

                    if (maxPointers >= 2) {
                        val spanDelta = if (initialSpan > 0f && lastSpan > 0f) lastSpan - initialSpan else 0f
                        when {
                            spanDelta < -swipeThresholdPx * 0.8f -> onGesture(GestureTrigger.PINCH_IN)
                            spanDelta > swipeThresholdPx * 0.8f -> onGesture(GestureTrigger.PINCH_OUT)
                            abs(dy) > swipeThresholdPx * 0.6f -> onGesture(GestureTrigger.TWO_FINGER_SWIPE)
                        }
                    } else if (abs(dy) > swipeThresholdPx && abs(dy) > abs(dx) * 1.35f) {
                        if (dy < 0f) {
                            onGesture(GestureTrigger.SWIPE_UP)
                        } else {
                            when {
                                startY <= topZonePx && startX < width * 0.36f -> onGesture(GestureTrigger.SWIPE_TOP_LEFT)
                                startY <= topZonePx && startX > width * 0.64f -> onGesture(GestureTrigger.SWIPE_TOP_RIGHT)
                                else -> onGesture(GestureTrigger.SWIPE_DOWN)
                            }
                        }
                    }
                    break
                }
            }
        }
    }
}
