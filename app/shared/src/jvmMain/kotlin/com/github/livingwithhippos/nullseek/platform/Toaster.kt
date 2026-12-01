package com.github.livingwithhippos.nullseek.platform

import com.github.livingwithhippos.nullseek.platform.showToast

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString

/**
 * Desktop replacement for Android toasts: short messages that must stay visible after
 * leaving a screen. The root composable shows them in a snackbar.
 */
object Toaster {
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun show(message: String) {
        _messages.tryEmit(message)
    }
}

fun showToast(message: String) = Toaster.show(message)

fun showToast(
    resource: StringResource,
    vararg args: Any,
) = Toaster.show(resource.text(*args))

/** Reads a string outside of composition, the resources are inside the jar so this is quick. */
fun StringResource.text(vararg args: Any): String = runBlocking { getString(this@text, *args) }

fun PluralStringResource.text(
    quantity: Int,
    vararg args: Any,
): String = runBlocking { getPluralString(this@text, quantity, *args) }
