package com.github.livingwithhippos.nullseek.core.data.download

import com.github.livingwithhippos.nullseek.core.domain.DebridResult
import com.github.livingwithhippos.nullseek.core.domain.ItemKind
import com.github.livingwithhippos.nullseek.core.domain.ProviderKind

/**
 * Where a download comes from: the link the user started from, and the debrid item and file the
 * direct link was generated for. Stored with the download so the item can be opened again and an
 * expired link can be generated again.
 */
data class DownloadOrigin(
    // magnet, web/hoster link or NZB link, for copying
    val sourceLink: String? = null,
    // id of the NullProvider account the item belongs to
    val accountId: Long? = null,
    val provider: ProviderKind? = null,
    val kind: ItemKind? = null,
    val itemId: String? = null,
    // null for the whole item
    val fileId: Int? = null,
    // a zip of several files; nullable so the downloads saved before it was added have no origin at all
    val zip: Boolean? = null,
    // Real-Debrid hoster link of the file, unlocked again to renew the link
    val hosterLink: String? = null,
) {
    /** The debrid item can be opened in Lists. */
    val canOpen: Boolean get() = kind != null && itemId != null && accountId != null

    /** A new direct link can be requested. */
    val canRenew: Boolean
        get() = accountId != null && provider != null && (hosterLink != null || (kind != null && itemId != null))
}

/** Generates a new direct link for an [DownloadOrigin], used when the stored one expired. */
fun interface LinkRenewer {
    suspend fun renew(origin: DownloadOrigin): DebridResult<String>
}
