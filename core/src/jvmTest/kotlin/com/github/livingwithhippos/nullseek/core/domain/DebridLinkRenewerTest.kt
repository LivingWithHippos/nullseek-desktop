package com.github.livingwithhippos.nullseek.core.domain

import com.github.livingwithhippos.nullseek.core.data.download.DownloadOrigin
import com.github.livingwithhippos.nullseek.core.data.repository.NullProviderRepository
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.runBlocking

/** A service whose every call fails, the tests override what they use. */
private fun unimplementedService(): DebridService =
    Proxy.newProxyInstance(DebridService::class.java.classLoader, arrayOf(DebridService::class.java)) { _, method, _ ->
        throw UnsupportedOperationException(method.name)
    } as DebridService

private open class FakeService(
    override val kind: ProviderKind,
) : DebridService by unimplementedService() {
    val calls = mutableListOf<String>()

    private fun torrentOf(id: String) =
        DebridTorrent(
            id = id, provider = kind, name = "t", hash = "abc", size = 1, progress = 1.0, status = DownloadStatus.READY,
            downloadState = "done", cached = true, downloadFinished = true, active = false, createdAt = "",
        )

    private fun downloadOf(id: String) =
        DebridDownload(
            id = id, provider = kind, name = "w", size = 1, progress = 1.0, status = DownloadStatus.READY,
            downloadState = "done", cached = true, downloadFinished = true, active = false, originalUrl = "https://host/f",
            createdAt = "",
        )

    override suspend fun torrent(id: String): DebridResult<DebridTorrent> = DebridResult.Ok(torrentOf(id))

    override suspend fun torrentDownloadLink(torrent: DebridTorrent, fileId: Int?, zip: Boolean): DebridResult<DebridLink> {
        calls += "torrent ${torrent.id} $fileId $zip"
        return DebridResult.Ok(DebridLink("https://cdn/torrent"))
    }

    override suspend fun web(id: String): DebridResult<DebridDownload> = DebridResult.Ok(downloadOf(id))

    override suspend fun webDownloadLink(download: DebridDownload, fileId: Int?, zip: Boolean): DebridResult<DebridLink> {
        calls += "web ${download.id} $fileId"
        return DebridResult.Ok(DebridLink("https://cdn/web"))
    }

    override suspend fun usenet(id: String): DebridResult<DebridDownload> = DebridResult.Ok(downloadOf(id))

    override suspend fun usenetDownloadLink(download: DebridDownload, fileId: Int?, zip: Boolean): DebridResult<DebridLink> {
        calls += "usenet ${download.id} $fileId"
        return DebridResult.Ok(DebridLink("https://cdn/usenet"))
    }

    override suspend fun unlockLink(link: String): DebridResult<DebridLink> {
        calls += "unlock $link"
        return DebridResult.Ok(DebridLink("https://cdn/unlocked"))
    }
}

class DebridLinkRenewerTest {
    private val repository = Proxy.newProxyInstance(
        NullProviderRepository::class.java.classLoader,
        arrayOf(NullProviderRepository::class.java),
    ) { _, method, _ -> throw UnsupportedOperationException(method.name) } as NullProviderRepository

    private fun renewer(service: DebridService?) = DebridLinkRenewer(repository) { id -> service.takeIf { id == 1L } }

    private fun origin(
        kind: ItemKind,
        provider: ProviderKind = ProviderKind.TORBOX,
        fileId: Int? = 5,
        hosterLink: String? = null,
    ) = DownloadOrigin(
        sourceLink = "https://host/f",
        accountId = 1,
        provider = provider,
        kind = kind,
        itemId = "9",
        fileId = fileId,
        hosterLink = hosterLink,
    )

    @Test
    fun asksTheLinkOfTheSameFile() =
        runBlocking<Unit> {
            val service = FakeService(ProviderKind.TORBOX)
            val renewer = renewer(service)
            assertEquals(DebridResult.Ok("https://cdn/torrent"), renewer.renew(origin(ItemKind.TORRENT)))
            assertEquals(DebridResult.Ok("https://cdn/web"), renewer.renew(origin(ItemKind.WEB)))
            assertEquals(DebridResult.Ok("https://cdn/usenet"), renewer.renew(origin(ItemKind.USENET, fileId = null)))
            assertEquals(listOf("torrent 9 5 false", "web 9 5", "usenet 9 null"), service.calls)
        }

    @Test
    fun unlocksTheHosterLinkWhenThereIsOne() =
        runBlocking<Unit> {
            val service = FakeService(ProviderKind.REAL_DEBRID)
            val result = renewer(service).renew(origin(ItemKind.TORRENT, ProviderKind.REAL_DEBRID, null, "https://rd/h"))
            assertEquals(DebridResult.Ok("https://cdn/unlocked"), result)
            assertEquals(listOf("unlock https://rd/h"), service.calls)
        }

    @Test
    fun realDebridWebFallsBackToTheSourceLink() =
        runBlocking<Unit> {
            val service =
                object : FakeService(ProviderKind.REAL_DEBRID) {
                    override suspend fun web(id: String): DebridResult<DebridDownload> = DebridResult.Err(DebridError.NotFound)
                }
            val result = renewer(service).renew(origin(ItemKind.WEB, ProviderKind.REAL_DEBRID))
            assertEquals(DebridResult.Ok("https://cdn/unlocked"), result)
            assertEquals(listOf("unlock https://host/f"), service.calls)
        }

    @Test
    fun failsWhenTheAccountIsGoneOrChanged() =
        runBlocking<Unit> {
            assertIs<DebridResult.Err>(renewer(null).renew(origin(ItemKind.TORRENT)))
            val otherProvider = FakeService(ProviderKind.REAL_DEBRID)
            assertIs<DebridResult.Err>(renewer(otherProvider).renew(origin(ItemKind.TORRENT)))
            assertEquals(emptyList(), otherProvider.calls)
        }
}
