package com.github.livingwithhippos.nullseek.platform

import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitDialogParent
import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings
import io.github.vinceglb.filekit.dialogs.FileKitMode
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.openDirectoryPicker
import io.github.vinceglb.filekit.dialogs.openFilePicker
import io.github.vinceglb.filekit.dialogs.openFileSaver
import io.github.vinceglb.filekit.path
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import logcat.LogPriority
import logcat.logcat
import java.awt.FileDialog
import java.awt.Frame
import java.awt.Window
import java.io.File

/**
 * The window the file dialogs belong to, set by main(). The dialogs open on top of it.
 * The system pickers come from FileKit: the XDG desktop portal on Linux (the KDE or GNOME dialog),
 * the Explorer dialog on Windows, NSOpenPanel on macOS.
 */
object FileDialogParent {
    @Volatile
    var window: Window? = null
}

private fun settings(title: String) =
    FileKitDialogSettings(
        title = title,
        parent = FileDialogParent.window?.let { FileKitDialogParent.awt(it) },
    )

private val PlatformFile.asFile: File get() = File(path)

/** The system dialog, or the Java one when the system dialog fails. */
private suspend fun <T> withFallback(
    native: suspend () -> T,
    fallback: () -> T,
): T =
    try {
        native()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        logcat("FileDialogs", LogPriority.WARN) { "system file dialog failed (${e.message}), using the Java one" }
        withContext(Dispatchers.Main) { fallback() }
    }

/** "Open" dialog. [extensions] without dots, empty to allow every file. */
suspend fun pickFiles(
    title: String,
    extensions: List<String> = emptyList(),
    multiple: Boolean = true,
): List<File> =
    withFallback(
        native = {
            val type = FileKitType.File(extensions.takeIf { it.isNotEmpty() }?.toSet())
            if (multiple) {
                FileKit.openFilePicker(type = type, mode = FileKitMode.Multiple(), dialogSettings = settings(title))
                    ?.map { it.asFile }
                    .orEmpty()
            } else {
                listOfNotNull(FileKit.openFilePicker(type = type, dialogSettings = settings(title))?.asFile)
            }
        },
        fallback = { awtPickFiles(title, extensions, multiple) },
    )

/** "Save" dialog, returns the chosen file or null if cancelled. */
suspend fun pickSaveFile(
    title: String,
    suggestedName: String,
): File? =
    withFallback(
        native = {
            val extension = suggestedName.substringAfterLast('.', "").takeIf { it.isNotEmpty() && it.length <= 10 }
            FileKit
                .openFileSaver(
                    suggestedName = if (extension != null) suggestedName.substringBeforeLast('.') else suggestedName,
                    defaultExtension = extension,
                    dialogSettings = settings(title),
                )?.asFile
        },
        fallback = { awtPickSaveFile(title, suggestedName) },
    )

/** Folder chooser, returns the chosen folder or null if cancelled. */
suspend fun pickDirectory(
    title: String,
    initial: File? = null,
): File? =
    withFallback(
        native = {
            FileKit
                .openDirectoryPicker(
                    directory = initial?.takeIf { it.isDirectory }?.let { PlatformFile(it.absolutePath) },
                    dialogSettings = settings(title),
                )?.asFile
        },
        fallback = { swingPickDirectory(title, initial) },
    )

private fun awtPickFiles(
    title: String,
    extensions: List<String>,
    multiple: Boolean,
): List<File> {
    val dialog = FileDialog(null as Frame?, title, FileDialog.LOAD)
    dialog.isMultipleMode = multiple
    if (extensions.isNotEmpty()) {
        dialog.setFilenameFilter { _, name -> extensions.any { name.endsWith(".$it", ignoreCase = true) } }
    }
    dialog.isVisible = true
    return dialog.files?.toList().orEmpty()
}

private fun awtPickSaveFile(
    title: String,
    suggestedName: String,
): File? {
    val dialog = FileDialog(null as Frame?, title, FileDialog.SAVE)
    dialog.file = suggestedName
    dialog.isVisible = true
    val name = dialog.file ?: return null
    return File(dialog.directory, name)
}

// Swing's chooser, since AWT FileDialog can't pick folders on Linux and Windows
private fun swingPickDirectory(
    title: String,
    initial: File?,
): File? {
    val chooser =
        javax.swing.JFileChooser(initial?.takeIf { it.isDirectory }).apply {
            dialogTitle = title
            fileSelectionMode = javax.swing.JFileChooser.DIRECTORIES_ONLY
            isAcceptAllFileFilterUsed = false
        }
    return if (chooser.showOpenDialog(null) == javax.swing.JFileChooser.APPROVE_OPTION) chooser.selectedFile else null
}
