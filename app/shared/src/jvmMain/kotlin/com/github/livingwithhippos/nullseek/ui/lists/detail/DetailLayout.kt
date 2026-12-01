package com.github.livingwithhippos.nullseek.ui.lists.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import com.github.livingwithhippos.nullseek.ui.utils.DETAIL_CONTENT_MAX_WIDTH

/** Width cap of the two columns of a details screen on wide windows. */
val DETAIL_TWO_PANE_MAX_WIDTH = 1500.dp

// below this the item and its links are stacked in one column
private val TWO_PANE_MIN_WIDTH = 900.dp

/**
 * The body of a torrent, web or usenet details screen: the [item] on the left and its [links] on
 * the right, each scrolling on its own, or one column with the item first on narrow windows.
 */
@Composable
fun DetailLayout(
    modifier: Modifier = Modifier,
    item: @Composable ColumnScope.() -> Unit,
    links: @Composable ColumnScope.() -> Unit,
) {
    val focusManager = LocalFocusManager.current
    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { focusManager.clearFocus() },
        contentAlignment = Alignment.TopCenter,
    ) {
        if (maxWidth >= TWO_PANE_MIN_WIDTH) {
            Row(
                modifier =
                    Modifier
                        .widthIn(max = DETAIL_TWO_PANE_MAX_WIDTH)
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                DetailPane(modifier = Modifier.weight(0.55f), content = item)
                DetailPane(modifier = Modifier.weight(0.45f), content = links)
            }
        } else {
            Column(
                modifier =
                    Modifier
                        .widthIn(max = DETAIL_CONTENT_MAX_WIDTH)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item()
                links()
                Spacer(modifier = Modifier.height(BOTTOM_SPACE))
            }
        }
    }
}

// room below the last card, so it isn't hidden by snackbars
private val BOTTOM_SPACE = 88.dp

@Composable
private fun DetailPane(
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        content()
        Spacer(modifier = Modifier.fillMaxWidth().height(BOTTOM_SPACE))
    }
}
