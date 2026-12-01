package com.github.livingwithhippos.nullseek.core.domain

import com.github.livingwithhippos.nullseek.core.data.download.DownloadOrigin
import com.github.livingwithhippos.nullseek.core.data.download.LinkRenewer
import com.github.livingwithhippos.nullseek.core.data.repository.NullProviderRepository

/**
 * Asks the debrid service a download came from for a new direct link, using the account that
 * generated the first one even when another account is active.
 */
class DebridLinkRenewer(
    private val repository: NullProviderRepository,
    private val serviceFor: suspend (accountId: Long) -> DebridService?,
) : LinkRenewer {
    constructor(
        repository: NullProviderRepository,
        provider: DebridServiceProvider,
    ) : this(
        repository,
        serviceFor = { accountId ->
            val active = provider.active.value
            if (active?.provider?.id == accountId) {
                active.service
            } else {
                repository.getById(accountId)?.let { provider.newTemp(ProviderKind.fromDbType(it.type), it.token) }
            }
        },
    )

    override suspend fun renew(origin: DownloadOrigin): DebridResult<String> {
        val accountId = origin.accountId ?: return DebridResult.Err(DebridError.Unsupported)
        val service =
            serviceFor(accountId)
                ?: return DebridResult.Err(DebridError.Provider(null, "the account of this download was removed"))
        if (origin.provider != null && service.kind != origin.provider) {
            return DebridResult.Err(DebridError.Provider(null, "the account of this download was changed"))
        }
        origin.hosterLink?.let { return service.unlockLink(it).map { link -> link.url } }
        val itemId = origin.itemId ?: return DebridResult.Err(DebridError.Unsupported)
        val link =
            when (origin.kind) {
                ItemKind.TORRENT ->
                    service.torrent(itemId).then { service.torrentDownloadLink(it, origin.fileId, origin.zip == true) }
                ItemKind.WEB -> {
                    val web = service.web(itemId)
                    val source = origin.sourceLink
                    // Real-Debrid only finds web downloads listed in this session, unlock the hoster link instead
                    if (web is DebridResult.Err && source != null && service.kind == ProviderKind.REAL_DEBRID) {
                        service.unlockLink(source)
                    } else {
                        web.then { service.webDownloadLink(it, origin.fileId, origin.zip == true) }
                    }
                }
                ItemKind.USENET ->
                    service.usenet(itemId).then { service.usenetDownloadLink(it, origin.fileId, origin.zip == true) }
                null -> DebridResult.Err(DebridError.Unsupported)
            }
        return link.map { it.url }
    }

    private inline fun <T, R> DebridResult<T>.then(next: (T) -> DebridResult<R>): DebridResult<R> =
        when (this) {
            is DebridResult.Ok -> next(value)
            is DebridResult.Err -> this
        }
}
