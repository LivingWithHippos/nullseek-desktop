package com.github.livingwithhippos.nullseek.ui.lists.detail

/** A link request waiting for the zip choice of the download options dialog. */
data class PendingDownload(
    val fileId: Int? = null,
    val fileName: String? = null,
)

/** The title of a link for the whole download: the item name, with .zip when the provider zips it. */
fun wholeLinkTitle(
    name: String,
    isZipped: Boolean,
): String {
    val base = name.substringAfterLast('/').substringAfterLast('\\')
    return if (isZipped && !base.endsWith(".zip", ignoreCase = true)) "$base.zip" else base
}
