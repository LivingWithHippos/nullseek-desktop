package com.github.livingwithhippos.nullseek.ui.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Width cap of the single column in the torrent, web and usenet detail screens. */
val DETAIL_CONTENT_MAX_WIDTH = 1100.dp

/** Collects the cards of a [ResponsiveCardColumns]. */
class ResponsiveScope {
    internal class Entry(
        val fullWidth: Boolean,
        val content: @Composable () -> Unit,
    )

    internal val entries = mutableListOf<Entry>()

    /** A card placed in the next column. */
    fun item(content: @Composable () -> Unit) {
        entries += Entry(false, content)
    }

    /** A card spanning every column, e.g. a header or a notice. */
    fun fullWidth(content: @Composable () -> Unit) {
        entries += Entry(true, content)
    }
}

/** How many card columns fit in [width]. */
fun responsiveColumnCount(width: Dp): Int =
    when {
        width < 840.dp -> 1
        width < 1300.dp -> 2
        else -> 3
    }

/**
 * Lays out cards in 1 to 3 columns depending on the available width.
 * Cards are dealt round-robin into the columns (masonry style), so different heights leave no gaps;
 * full width entries break the columns and restart them below.
 */
@Composable
fun ResponsiveCardColumns(
    modifier: Modifier = Modifier,
    contentMaxWidth: Dp = 1600.dp,
    spacing: Dp = 16.dp,
    content: ResponsiveScope.() -> Unit,
) {
    val entries = ResponsiveScope().apply(content).entries
    BoxWithConstraints(
        modifier = modifier.widthIn(max = contentMaxWidth).fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val columns = responsiveColumnCount(maxWidth)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing),
        ) {
            // split in segments: runs of normal cards, separated by full width entries
            var index = 0
            while (index < entries.size) {
                val start = index
                if (entries[index].fullWidth) {
                    key(start) { entries[start].content() }
                    index++
                    continue
                }
                while (index < entries.size && !entries[index].fullWidth) index++
                val run = entries.subList(start, index)
                key(start) {
                    if (columns == 1) {
                        run.forEach { it.content() }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                            repeat(columns) { column ->
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(spacing),
                                ) {
                                    run.forEachIndexed { i, entry -> if (i % columns == column) entry.content() }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
