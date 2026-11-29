package com.github.livingwithhippos.nullseek.ui.newdownload

import org.jetbrains.compose.resources.StringResource

import com.github.livingwithhippos.nullseek.resources.*
import com.github.livingwithhippos.nullseek.data.repository.SeedingOption

fun getFileName(file: java.io.File): String = file.name

fun isValidDownloadLink(link: String): Boolean {
    val trimmed = link.trim()
    return trimmed.startsWith("magnet:?xt=urn:btih:", ignoreCase = true) ||
        trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)
}

/** Splits free text into the links that can be sent to Torbox. */
fun parseDownloadLinks(text: String): List<String> =
    if (text.isBlank()) emptyList() else text.split("\\s+".toRegex()).filter { isValidDownloadLink(it) }

/** Reads the picked files as (name, bytes) pairs, skipping the ones that can't be opened. */
fun readPickedFiles(files: List<java.io.File>): List<Pair<String, ByteArray>> =
    files.mapNotNull { file -> runCatching { file.name to file.readBytes() }.getOrNull() }

/** Appends [addition] on its own line; blank additions leave [current] unchanged. */
fun appendLinkLine(
    current: String,
    addition: String?,
): String {
    val clean = addition?.trim().orEmpty()
    if (clean.isEmpty()) return current
    val base = current.trimEnd()
    return if (base.isEmpty()) clean else "$base\n$clean"
}

/** Label of a seeding choice, shared by the New Download forms and the settings screens. */
fun SeedingOption.labelRes(): StringResource =
    when (this) {
        SeedingOption.AUTO -> Res.string.seeding_auto
        SeedingOption.SEED -> Res.string.seeding_seed
        SeedingOption.DONT_SEED -> Res.string.seeding_dont_seed
    }
