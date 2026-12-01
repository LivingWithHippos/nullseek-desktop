package com.github.livingwithhippos.nullseek.ui.utils

import androidx.compose.foundation.ScrollbarStyle
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.launch

/**
 * Scrolls [state] by dragging with the mouse, with a fling on release. Touch already scrolls on
 * its own and is left alone. Clicks pass through: the drag starts only after the touch slop, and
 * from then on it consumes the moves, so the item under the pointer is not clicked.
 */
fun Modifier.mouseDragScroll(
    state: ScrollableState,
    orientation: Orientation = Orientation.Vertical,
): Modifier =
    composed {
        val fling = ScrollableDefaults.flingBehavior()
        val scope = rememberCoroutineScope()
        pointerInput(state, orientation) {
            val vertical = orientation == Orientation.Vertical
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (down.type != PointerType.Mouse || !currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
                val tracker = VelocityTracker()
                tracker.addPosition(down.uptimeMillis, down.position)
                var dragging = false
                var travelled = 0f
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                    val moved = change.positionChange().let { if (vertical) it.y else it.x }
                    tracker.addPosition(change.uptimeMillis, change.position)
                    if (!dragging) {
                        travelled += moved
                        if (abs(travelled) < viewConfiguration.touchSlop) continue
                        // something inside, like a scrollbar or a slider, took the drag
                        if (change.isConsumed) return@awaitEachGesture
                        dragging = true
                    }
                    change.consume()
                    state.dispatchRawDelta(-moved)
                }
                if (dragging) {
                    val velocity = tracker.calculateVelocity().let { if (vertical) it.y else it.x }
                    scope.launch { state.scroll { with(fling) { performFling(-velocity) } } }
                }
            }
        }
    }

/** A desktop scrollbar for a list, coloured with the theme. */
@Composable
fun ListScrollbar(
    state: LazyListState,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val style =
        remember(colors) {
            ScrollbarStyle(
                minimalHeight = 32.dp,
                thickness = 8.dp,
                shape = RoundedCornerShape(4.dp),
                hoverDurationMillis = 300,
                unhoverColor = colors.outline.copy(alpha = 0.5f),
                hoverColor = colors.onSurfaceVariant,
            )
        }
    VerticalScrollbar(
        adapter = rememberScrollbarAdapter(state),
        modifier = modifier.fillMaxHeight(),
        style = style,
    )
}

/**
 * A list with a scrollbar on its right. The list inside must use [state] and
 * [mouseDragScroll] to be dragged.
 */
@Composable
fun ScrollableList(
    state: LazyListState,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier) {
        content()
        ListScrollbar(state = state, modifier = Modifier.align(Alignment.CenterEnd))
    }
}
