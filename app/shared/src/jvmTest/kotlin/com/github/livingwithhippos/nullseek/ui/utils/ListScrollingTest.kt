package com.github.livingwithhippos.nullseek.ui.utils

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerButtons
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalComposeUiApi::class)
class ListScrollingTest {
    private class Setup {
        val state = LazyListState()
        val clicked = mutableListOf<Int>()
        val scene =
            ImageComposeScene(300, 400, Density(1f)) {
                LazyColumn(state = state, modifier = Modifier.fillMaxSize().mouseDragScroll(state)) {
                    items((0 until 100).toList()) { i ->
                        Text(
                            text = "item $i",
                            modifier = Modifier.fillMaxWidth().height(40.dp).clickable { clicked += i },
                        )
                    }
                }
            }
        var time = 0L

        fun frame() {
            time += 16_000_000L
            scene.render(time)
        }

        fun mouse(
            type: PointerEventType,
            y: Float,
            pressed: Boolean,
        ) {
            scene.sendPointerEvent(
                eventType = type,
                position = Offset(150f, y),
                type = PointerType.Mouse,
                buttons = PointerButtons(isPrimaryPressed = pressed),
                button = if (type == PointerEventType.Move) null else PointerButton.Primary,
                timeMillis = time / 1_000_000L,
            )
            frame()
        }
    }

    @Test
    fun `dragging with the mouse scrolls without clicking`() {
        val s = Setup()
        s.frame()
        s.mouse(PointerEventType.Press, 300f, true)
        for (y in 290 downTo 60 step 10) s.mouse(PointerEventType.Move, y.toFloat(), true)
        s.mouse(PointerEventType.Release, 60f, false)
        repeat(30) { s.frame() }
        assertTrue("first visible ${s.state.firstVisibleItemIndex}", s.state.firstVisibleItemIndex >= 5)
        assertEquals(emptyList<Int>(), s.clicked)
        s.scene.close()
    }

    @Test
    fun `a click still clicks`() {
        val s = Setup()
        s.frame()
        s.mouse(PointerEventType.Press, 50f, true)
        s.mouse(PointerEventType.Release, 50f, false)
        repeat(5) { s.frame() }
        assertEquals(listOf(1), s.clicked)
        assertEquals(0, s.state.firstVisibleItemIndex)
        s.scene.close()
    }
}
