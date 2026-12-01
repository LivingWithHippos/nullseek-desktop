package com.github.livingwithhippos.nullseek.ui.lists

import com.github.livingwithhippos.nullseek.core.data.download.DownloadOrigin
import com.github.livingwithhippos.nullseek.core.domain.DebridDownload
import com.github.livingwithhippos.nullseek.core.domain.DebridTorrent
import com.github.livingwithhippos.nullseek.core.domain.ItemKind

/** Where a link generated for this torrent comes from. [fileId] null for the whole torrent. */
fun DebridTorrent.downloadOrigin(
    accountId: Long?,
    fileId: Int?,
    zip: Boolean,
    hosterLink: String? = null,
): DownloadOrigin =
    DownloadOrigin(
        sourceLink = magnet?.takeIf { it.isNotBlank() } ?: hash.takeIf { it.isNotBlank() }?.let { "magnet:?xt=urn:btih:$it" },
        accountId = accountId,
        provider = provider,
        kind = ItemKind.TORRENT,
        itemId = id,
        fileId = fileId,
        zip = zip,
        hosterLink = hosterLink,
    )

/** Where a link generated for this web or usenet download comes from. */
fun DebridDownload.downloadOrigin(
    kind: ItemKind,
    accountId: Long?,
    fileId: Int?,
    zip: Boolean,
): DownloadOrigin =
    DownloadOrigin(
        // empty for uploaded NZB files
        sourceLink = originalUrl.takeIf { it.isNotBlank() },
        accountId = accountId,
        provider = provider,
        kind = kind,
        itemId = id,
        fileId = fileId,
        zip = zip,
    )
