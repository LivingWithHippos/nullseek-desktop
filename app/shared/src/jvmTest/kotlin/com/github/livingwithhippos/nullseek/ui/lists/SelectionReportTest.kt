package com.github.livingwithhippos.nullseek.ui.lists

import com.github.livingwithhippos.nullseek.core.domain.DebridFile
import org.junit.Assert.assertEquals
import org.junit.Test

class SelectionReportTest {
    private fun file(
        id: Int,
        name: String,
        mimetype: String? = null,
    ) = DebridFile(id = id, name = "Show/$name", shortName = name, size = 1, mimetype = mimetype)

    private val files =
        listOf(
            file(1, "Ep1.mkv"),
            file(2, "Ep2.mkv"),
            file(3, "Ep3.bin", mimetype = "video/mp4"),
            file(4, "Theme.flac"),
            file(5, "Ep1.srt"),
            file(6, "Info.nfo"),
            file(7, "Extras.zip"),
        )

    @Test
    fun countsEachTypeOfTheSelection() {
        val report = selectionReport(files, selectedIds = setOf(1, 3, 4, 5, 6, 7), visibleIds = files.map { it.id }.toSet())
        assertEquals(SelectionReport(selected = 6, hidden = 0, videos = 2, audio = 1, subtitles = 1, others = 2), report)
    }

    @Test
    fun countsTheSelectedFilesTheFiltersHide() {
        // the video chip is on: only the three videos are shown
        val report = selectionReport(files, selectedIds = setOf(1, 4, 5), visibleIds = setOf(1, 2, 3))
        assertEquals(3, report.selected)
        assertEquals(2, report.hidden)
    }

    @Test
    fun ignoresIdsThatAreNotInTheList() {
        val report = selectionReport(files, selectedIds = setOf(2, 99), visibleIds = emptySet())
        assertEquals(SelectionReport(selected = 1, hidden = 1, videos = 1, audio = 0, subtitles = 0, others = 0), report)
    }
}
