package com.github.livingwithhippos.nullseek.ui.downloads

import com.github.livingwithhippos.nullseek.core.data.database.model.DownloadEntity
import com.github.livingwithhippos.nullseek.core.data.database.model.DownloadStatus
import com.github.livingwithhippos.nullseek.core.data.download.DownloadItem
import com.github.livingwithhippos.nullseek.core.data.download.DownloadOrigin
import com.github.livingwithhippos.nullseek.data.repository.DownloadSort
import com.github.livingwithhippos.nullseek.data.repository.DownloadSortOption
import kotlin.test.Test
import kotlin.test.assertEquals

class DownloadListOrderTest {
    private fun item(
        id: Long,
        name: String,
        created: Long,
        completed: Long? = null,
        total: Long? = null,
        downloaded: Long = 0,
        dir: String = "/home/me/Downloads",
    ) = DownloadItem(
        DownloadEntity(
            id = id,
            url = "http://x/$name",
            fileName = name,
            directory = dir,
            totalBytes = total,
            downloadedBytes = downloaded,
            status = (if (completed != null) DownloadStatus.COMPLETED else DownloadStatus.PAUSED).name,
            createdAt = created,
            completedAt = completed,
        ),
        live = null,
    )

    private val a = item(1, "Alpha.mkv", created = 100, completed = 500, total = 3_000, downloaded = 3_000)
    private val b = item(2, "beta.zip", created = 300, total = null, downloaded = 50, dir = "/mnt/Media")
    private val c = item(3, "Gamma.iso", created = 200, completed = 900, total = 1_000, downloaded = 1_000)
    private val d = item(4, "delta.bin", created = 400, total = 2_000, downloaded = 500)
    private val all = listOf(a, b, c, d)

    private fun ids(list: List<DownloadItem>) = list.map { it.id }

    private fun sorted(option: DownloadSortOption, ascending: Boolean) = ids(sortDownloads(all, DownloadSort(option, ascending)))

    @Test
    fun filterMatchesNameAndFolderIgnoringCase() {
        assertEquals(listOf(1L), ids(filterDownloads(all, "ALPHA")))
        assertEquals(listOf(2L), ids(filterDownloads(all, "media")))
        assertEquals(all, filterDownloads(all, "   "))
        assertEquals(emptyList(), filterDownloads(all, "nothing"))
    }

    @Test
    fun filterMatchesTheSourceLinkUnlessTitlesOnly() {
        val sourced = item(5, "epsilon.mkv", created = 50).let {
            it.copy(entity = it.entity.copy(origin = DownloadOrigin(sourceLink = "magnet:?xt=urn:btih:FEEDBEEF")))
        }
        val list = all + sourced
        assertEquals(listOf(5L), ids(filterDownloads(list, "feedbeef")))
        assertEquals(emptyList(), filterDownloads(list, "feedbeef", titlesOnly = true))
    }

    @Test
    fun titlesOnlySkipsTheFolder() {
        // "media" is only in the folder of beta.zip, "beta" is in its name
        assertEquals(emptyList(), filterDownloads(all, "media", titlesOnly = true))
        assertEquals(listOf(2L), ids(filterDownloads(all, "BETA", titlesOnly = true)))
        assertEquals(all, filterDownloads(all, "", titlesOnly = true))
    }

    @Test
    fun sortsByDateAdded() {
        assertEquals(listOf(1L, 3L, 2L, 4L), sorted(DownloadSortOption.ADDED, true))
        assertEquals(listOf(4L, 2L, 3L, 1L), sorted(DownloadSortOption.ADDED, false))
    }

    @Test
    fun sortsByCompletionWithUnfinishedLast() {
        assertEquals(listOf(1L, 3L, 4L, 2L), sorted(DownloadSortOption.COMPLETED, true))
        assertEquals(listOf(3L, 1L, 4L, 2L), sorted(DownloadSortOption.COMPLETED, false))
    }

    @Test
    fun sortsByNameIgnoringCase() {
        assertEquals(listOf(1L, 2L, 4L, 3L), sorted(DownloadSortOption.NAME, true))
        assertEquals(listOf(3L, 4L, 2L, 1L), sorted(DownloadSortOption.NAME, false))
    }

    @Test
    fun sortsBySizeWithUnknownSmallest() {
        assertEquals(listOf(2L, 3L, 4L, 1L), sorted(DownloadSortOption.SIZE, true))
        assertEquals(listOf(1L, 4L, 3L, 2L), sorted(DownloadSortOption.SIZE, false))
    }

    @Test
    fun sortsByProgress() {
        // b has no size, so no progress: counts as 0
        assertEquals(listOf(2L, 4L, 1L, 3L), sorted(DownloadSortOption.PROGRESS, true))
        assertEquals(listOf(3L, 1L, 4L, 2L), sorted(DownloadSortOption.PROGRESS, false))
    }

    @Test
    fun tiesFallBackToDateAddedThenId() {
        val x = item(10, "same.bin", created = 50)
        val y = item(11, "same.bin", created = 50)
        val z = item(12, "same.bin", created = 10)
        assertEquals(listOf(12L, 10L, 11L), ids(sortDownloads(listOf(y, x, z), DownloadSort(DownloadSortOption.NAME, true))))
        assertEquals(listOf(11L, 10L, 12L), ids(sortDownloads(listOf(z, x, y), DownloadSort(DownloadSortOption.NAME, false))))
    }
}
