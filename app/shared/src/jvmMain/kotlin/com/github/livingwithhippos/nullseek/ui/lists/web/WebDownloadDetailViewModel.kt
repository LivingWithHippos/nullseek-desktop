package com.github.livingwithhippos.nullseek.ui.lists.web

import com.github.livingwithhippos.nullseek.core.domain.DebridDownload
import com.github.livingwithhippos.nullseek.core.domain.DebridLink
import com.github.livingwithhippos.nullseek.core.domain.DebridResult
import com.github.livingwithhippos.nullseek.core.domain.DebridService
import com.github.livingwithhippos.nullseek.core.domain.DebridServiceProvider
import com.github.livingwithhippos.nullseek.core.domain.ItemKind
import com.github.livingwithhippos.nullseek.data.repository.ExternalServicesRepository
import com.github.livingwithhippos.nullseek.data.repository.PreferencesRepository
import com.github.livingwithhippos.nullseek.ui.lists.detail.HosterDetailViewModel
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class WebDownloadDetailViewModel(
    debridProvider: DebridServiceProvider,
    preferencesRepository: PreferencesRepository,
    externalServicesRepository: ExternalServicesRepository,
) : HosterDetailViewModel(ItemKind.WEB, debridProvider, preferencesRepository, externalServicesRepository) {
    override suspend fun DebridService.fetch(id: String): DebridResult<DebridDownload> = web(id)

    override suspend fun DebridService.link(
        item: DebridDownload,
        fileId: Int?,
        zip: Boolean,
    ): DebridResult<DebridLink> = webDownloadLink(download = item, fileId = fileId, zip = zip)

    override suspend fun DebridService.delete(id: String): DebridResult<Unit> = deleteWeb(id)
}
