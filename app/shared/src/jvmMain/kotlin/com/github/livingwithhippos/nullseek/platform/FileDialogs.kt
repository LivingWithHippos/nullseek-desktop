package com.github.livingwithhippos.nullseek.platform

import java.awt.FileDialog
import java.awt.Frame
import java.io.File

/** Native "open" dialog. [extensions] without dots, empty to allow every file. */
fun pickFiles(
    title: String,
    extensions: List<String> = emptyList(),
    multiple: Boolean = true,
): List<File> {
    val dialog = FileDialog(null as Frame?, title, FileDialog.LOAD)
    dialog.isMultipleMode = multiple
    if (extensions.isNotEmpty()) {
        dialog.setFilenameFilter { _, name -> extensions.any { name.endsWith(".$it", ignoreCase = true) } }
    }
    dialog.isVisible = true
    return dialog.files?.toList().orEmpty()
}

/** Native "save" dialog, returns the chosen file or null if cancelled. */
fun pickSaveFile(
    title: String,
    suggestedName: String,
): File? {
    val dialog = FileDialog(null as Frame?, title, FileDialog.SAVE)
    dialog.file = suggestedName
    dialog.isVisible = true
    val name = dialog.file ?: return null
    return File(dialog.directory, name)
}
