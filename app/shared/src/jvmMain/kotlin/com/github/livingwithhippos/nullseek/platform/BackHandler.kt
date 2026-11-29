package com.github.livingwithhippos.nullseek.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/**
 * Desktop "back" support: screens register handlers like Android's BackHandler,
 * the window calls [dispatch] on Escape or the mouse back button and the most recent
 * enabled handler wins.
 */
object BackDispatcher {
    internal class Entry(
        var enabled: Boolean,
        var onBack: () -> Unit,
    )

    private val entries = mutableStateListOf<Entry>()

    internal fun add(entry: Entry) = entries.add(entry)

    internal fun remove(entry: Entry) = entries.remove(entry)

    /** Fallback when no screen handles back, e.g. popping the navigation stack. */
    var fallback: (() -> Boolean)? = null

    /** @return true if something handled the event */
    fun dispatch(): Boolean {
        val entry = entries.lastOrNull { it.enabled }
        if (entry != null) {
            entry.onBack()
            return true
        }
        return fallback?.invoke() ?: false
    }
}

@Composable
fun BackHandler(
    enabled: Boolean = true,
    onBack: () -> Unit,
) {
    val currentOnBack = rememberUpdatedState(onBack)
    val entry = remember { BackDispatcher.Entry(enabled) { currentOnBack.value() } }
    entry.enabled = enabled
    DisposableEffect(entry) {
        BackDispatcher.add(entry)
        onDispose { BackDispatcher.remove(entry) }
    }
}
