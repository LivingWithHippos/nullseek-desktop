package com.github.livingwithhippos.nullseek.utils

import logcat.asLog
import logcat.logcat
import java.awt.Desktop
import java.io.File
import java.net.URI

private fun desktop(): Desktop? = if (Desktop.isDesktopSupported()) Desktop.getDesktop() else null

private fun isLinux() = System.getProperty("os.name").lowercase().contains("linux")

/** Opens [target] (a link or a path) with the system default handler. */
private fun systemOpen(target: String): Boolean =
    try {
        val d = desktop()
        when {
            d != null && File(target).exists() && d.isSupported(Desktop.Action.OPEN) -> d.open(File(target))
            d != null && d.isSupported(Desktop.Action.BROWSE) -> d.browse(URI(target))
            isLinux() -> ProcessBuilder("xdg-open", target).start()
            System.getProperty("os.name").lowercase().contains("mac") -> ProcessBuilder("open", target).start()
            else -> ProcessBuilder("cmd", "/c", "start", "", target).start()
        }
        true
    } catch (e: Exception) {
        // on some Linux desktops AWT can't browse, xdg-open usually can
        if (isLinux()) {
            runCatching { ProcessBuilder("xdg-open", target).start() }.isSuccess
        } else {
            logcat("IntentUtils") { "Failed to open $target: ${e.asLog()}" }
            false
        }
    }

fun openWebPage(url: String) {
    systemOpen(url)
}

/**
 * Opens a file saved by the app, e.g. a playlist, in another app.
 * @return false when no app can open it
 */
fun openSavedFile(file: File): Boolean = systemOpen(file.absolutePath)

/** Opens [dir] in the file manager. */
fun openFolder(dir: File): Boolean = systemOpen(dir.absolutePath)

/** Opens the folder containing [file] in the file manager. */
fun openContainingFolder(file: File): Boolean = file.absoluteFile.parentFile?.let { systemOpen(it.absolutePath) } ?: false
