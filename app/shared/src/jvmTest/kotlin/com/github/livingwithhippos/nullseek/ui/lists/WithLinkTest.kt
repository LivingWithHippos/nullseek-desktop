package com.github.livingwithhippos.nullseek.ui.lists

import com.github.livingwithhippos.nullseek.core.data.download.DownloadOrigin
import com.github.livingwithhippos.nullseek.ui.lists.detail.wholeLinkTitle
import com.github.livingwithhippos.nullseek.utils.FileTypeCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WithLinkTest {
    private fun link(
        name: String,
        url: String = "https://cdn/$name",
        fileId: Int? = null,
        wholeItem: Boolean = false,
        isZipped: Boolean = false,
        error: String? = null,
        hosterLink: String? = null,
    ) = UnlockedFile(
        name = name,
        size = 10,
        url = url,
        streamingPageUrl = null,
        fileType = if (isZipped) null else FileTypeCategory.VIDEO,
        fileId = fileId,
        error = error,
        origin = hosterLink?.let { DownloadOrigin(hosterLink = it) },
        wholeItem = wholeItem,
        isZipped = isZipped,
    )

    @Test
    fun `a new target is appended`() {
        val list = listOf(link("a.mkv", fileId = 1)).withLink(link("b.mkv", fileId = 2))
        assertEquals(listOf("a.mkv", "b.mkv"), list.map { it.name })
    }

    @Test
    fun `a link for the same file replaces the old one in place`() {
        val list =
            listOf(link("a.mkv", fileId = 1), link("b.mkv", fileId = 2), link("c.mkv", fileId = 3))
                .withLink(link("b.mkv", url = "https://cdn/new", fileId = 2))
        assertEquals(listOf("a.mkv", "b.mkv", "c.mkv"), list.map { it.name })
        assertEquals("https://cdn/new", list[1].url)
    }

    @Test
    fun `the whole download has one entry, zipped or not`() {
        val list =
            listOf(link("Show.zip", wholeItem = true, isZipped = true), link("a.mkv", fileId = 1))
                .withLink(link("Show", wholeItem = true))
        assertEquals(2, list.size)
        assertEquals("Show", list[0].name)
        assertTrue(list[0].wholeItem)
    }

    @Test
    fun `a whole download link does not replace a file link`() {
        val list = listOf(link("a.mkv", fileId = 1)).withLink(link("Show.zip", wholeItem = true, isZipped = true))
        assertEquals(2, list.size)
    }

    @Test
    fun `a retry replaces the failed entry`() {
        val list =
            listOf(link("a.mkv", url = "", fileId = 1, error = "busy"))
                .withLink(link("a.mkv", fileId = 1))
        assertEquals(1, list.size)
        assertTrue(!list[0].failed)
    }

    @Test
    fun `Real-Debrid links are matched by hoster link`() {
        val list =
            listOf(link("a.mkv", hosterLink = "https://hoster/1"), link("b.mkv", hosterLink = "https://hoster/2"))
                .withLink(link("a.mkv", url = "https://cdn/again", hosterLink = "https://hoster/1"))
        assertEquals(2, list.size)
        assertEquals("https://cdn/again", list[0].url)
    }

    @Test
    fun `zipped whole links are left out of the playlist`() {
        val list = listOf(link("Show.zip", wholeItem = true, isZipped = true), link("a.mkv", fileId = 1))
        assertEquals(listOf("a.mkv"), list.playlistEntries().map { it.name })
    }

    @Test
    fun `whole link titles keep the base name and mark zips`() {
        assertEquals("Show.zip", wholeLinkTitle("folder/Show", isZipped = true))
        assertEquals("ep1.mkv", wholeLinkTitle("Show/ep1.mkv", isZipped = false))
    }
}
