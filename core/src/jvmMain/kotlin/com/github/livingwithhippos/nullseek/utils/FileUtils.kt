package com.github.livingwithhippos.nullseek.utils

import java.io.File

/** The user's Downloads folder, falling back to the home folder. */
fun downloadsDirectory(): File {
    val home = File(System.getProperty("user.home"))
    val xdg =
        runCatching {
            File(home, ".config/user-dirs.dirs")
                .takeIf { it.exists() }
                ?.readLines()
                ?.firstOrNull { it.startsWith("XDG_DOWNLOAD_DIR=") }
                ?.substringAfter('=')
                ?.trim('"')
                ?.replace("\$HOME", home.path)
                ?.let(::File)
        }.getOrNull()
    return listOfNotNull(xdg, File(home, "Downloads")).firstOrNull { it.isDirectory } ?: home
}

/** Saves [bytes] in the Downloads folder, without overwriting existing files. */
fun saveFileToPublicDownloads(
    fileName: String,
    bytes: ByteArray,
    extension: String = "torrent",
): File? =
    try {
        val sanitizedName =
            (if (fileName.endsWith(".$extension", ignoreCase = true)) fileName else "$fileName.$extension")
                .replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val dir = downloadsDirectory()
        var target = File(dir, sanitizedName)
        var counter = 1
        while (target.exists()) {
            target = File(dir, "${sanitizedName.substringBeforeLast('.')} ($counter).$extension")
            counter++
        }
        target.writeBytes(bytes)
        target
    } catch (_: Exception) {
        null
    }
