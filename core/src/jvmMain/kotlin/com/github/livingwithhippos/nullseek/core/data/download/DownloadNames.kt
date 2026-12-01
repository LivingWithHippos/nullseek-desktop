package com.github.livingwithhippos.nullseek.core.data.download

import java.io.File
import java.net.URLDecoder
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

private const val MAX_NAME_BYTES = 200
private val INVALID_CHARS = Regex("[\\\\/:*?\"<>|\\x00-\\x1F\\x7F]")
private val WINDOWS_RESERVED = Regex("^(CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])(\\..*)?$", RegexOption.IGNORE_CASE)

/** Makes [name] safe as a file name on Linux, macOS and Windows. */
fun sanitizeFileName(name: String): String {
    var clean = name.replace(INVALID_CHARS, "_").trim().trim('.').trim()
    if (clean.isEmpty()) clean = "download"
    if (WINDOWS_RESERVED.matches(clean)) clean = "_$clean"
    if (clean.toByteArray().size > MAX_NAME_BYTES) {
        val ext = clean.substringAfterLast('.', "").takeIf { it.isNotEmpty() && it.length <= 10 }?.let { ".$it" } ?: ""
        var base = clean.removeSuffix(ext)
        while ((base + ext).toByteArray().size > MAX_NAME_BYTES) base = base.dropLast(1)
        clean = base.trimEnd() + ext
    }
    return clean
}

/** The file name in a Content-Disposition header; RFC 5987 `filename*` wins over `filename`. */
fun contentDispositionName(header: String?): String? {
    if (header.isNullOrBlank()) return null
    val extended =
        Regex("filename\\*\\s*=\\s*([^;]+)", RegexOption.IGNORE_CASE).find(header)?.groupValues?.get(1)?.trim()
    if (extended != null) {
        // charset'language'percent-encoded
        val parts = extended.trim('"').split('\'', limit = 3)
        if (parts.size == 3) {
            val charset = parts[0].ifBlank { "UTF-8" }
            runCatching { URLDecoder.decode(parts[2].replace("+", "%2B"), charset) }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?.let { return it }
        }
    }
    val plain =
        Regex("filename\\s*=\\s*(\"((?:\\\\.|[^\"\\\\])*)\"|[^;]+)", RegexOption.IGNORE_CASE).find(header)
            ?: return null
    val value = plain.groupValues[2].ifEmpty { plain.groupValues[1] }.trim().replace("\\\"", "\"")
    return value.substringAfterLast('/').substringAfterLast('\\').takeIf { it.isNotBlank() }
}

/** The last path segment of [url], or "download". */
fun nameFromUrl(url: String): String =
    url.toHttpUrlOrNull()
        ?.pathSegments
        ?.lastOrNull { it.isNotBlank() }
        ?: "download"

/**
 * [name], or "name (1).ext", "name (2).ext"... so that it collides neither with files in [dir]
 * (finished or partial) nor with [taken] names of other downloads in the same folder.
 */
fun uniqueFileName(
    dir: File,
    name: String,
    taken: Set<String> = emptySet(),
): String {
    fun free(candidate: String) =
        candidate !in taken && !File(dir, candidate).exists() && !File(dir, "$candidate.part").exists()
    if (free(name)) return name
    val dot = name.lastIndexOf('.')
    val (base, ext) = if (dot > 0) name.substring(0, dot) to name.substring(dot) else name to ""
    var counter = 1
    while (true) {
        val candidate = "$base ($counter)$ext"
        if (free(candidate)) return candidate
        counter++
    }
}
