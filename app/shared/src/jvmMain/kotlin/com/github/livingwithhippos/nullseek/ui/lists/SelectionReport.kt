package com.github.livingwithhippos.nullseek.ui.lists

import com.github.livingwithhippos.nullseek.core.domain.DebridFile
import com.github.livingwithhippos.nullseek.utils.isAudioFile
import com.github.livingwithhippos.nullseek.utils.isSubtitleFile
import com.github.livingwithhippos.nullseek.utils.isVideoFile

/** What the files picked in selection mode contain. */
data class SelectionReport(
    val selected: Int,
    /** picked files the search or the chips are hiding */
    val hidden: Int,
    val videos: Int,
    val audio: Int,
    val subtitles: Int,
    val others: Int,
)

/** Counts the [files] whose id is in [selectedIds], by type and by whether [visibleIds] shows them. */
fun selectionReport(
    files: List<DebridFile>,
    selectedIds: Set<Int>,
    visibleIds: Set<Int>,
): SelectionReport {
    val picked = files.filter { it.id in selectedIds }
    var videos = 0
    var audio = 0
    var subtitles = 0
    var others = 0
    picked.forEach {
        when {
            isVideoFile(it.name, it.mimetype) -> videos++
            isAudioFile(it.name, it.mimetype) -> audio++
            isSubtitleFile(it.name) -> subtitles++
            else -> others++
        }
    }
    return SelectionReport(
        selected = picked.size,
        hidden = picked.count { it.id !in visibleIds },
        videos = videos,
        audio = audio,
        subtitles = subtitles,
        others = others,
    )
}
