package com.github.livingwithhippos.nullseek.ui.downloads

import com.github.livingwithhippos.nullseek.core.data.download.DownloadItem
import com.github.livingwithhippos.nullseek.data.repository.DownloadSort
import com.github.livingwithhippos.nullseek.data.repository.DownloadSortOption

/**
 * Downloads whose file name, folder or source link contains [query], ignoring case. With
 * [titlesOnly] only the file name is checked. A blank query keeps all.
 */
fun filterDownloads(
    items: List<DownloadItem>,
    query: String,
    titlesOnly: Boolean = false,
): List<DownloadItem> {
    val q = query.trim()
    if (q.isEmpty()) return items
    return items.filter {
        it.entity.fileName.contains(q, ignoreCase = true) ||
            (
                !titlesOnly &&
                    (
                        it.entity.directory.contains(q, ignoreCase = true) ||
                            it.entity.origin?.sourceLink?.contains(q, ignoreCase = true) == true
                    )
            )
    }
}

/**
 * Orders [items] by [sort]. Ties fall back to the date added, then the id, so rows don't jump
 * around while progress updates arrive. Downloads not completed yet always go last when sorting
 * by completion date, and an unknown size counts as the smallest.
 */
fun sortDownloads(
    items: List<DownloadItem>,
    sort: DownloadSort,
): List<DownloadItem> {
    val primary: Comparator<DownloadItem> =
        when (sort.option) {
            DownloadSortOption.ADDED -> compareBy { it.entity.createdAt }
            DownloadSortOption.COMPLETED -> compareBy { it.entity.completedAt ?: 0L }
            DownloadSortOption.NAME -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.entity.fileName }
            DownloadSortOption.SIZE -> compareBy { it.totalBytes ?: -1L }
            DownloadSortOption.PROGRESS -> compareBy { it.progress ?: 0f }
        }
    val tieBreak = compareBy<DownloadItem>({ it.entity.createdAt }, { it.id })
    val directed = (if (sort.ascending) primary else primary.reversed()).then(if (sort.ascending) tieBreak else tieBreak.reversed())
    if (sort.option != DownloadSortOption.COMPLETED) return items.sortedWith(directed)
    val (done, notDone) = items.partition { it.entity.completedAt != null }
    return done.sortedWith(directed) + notDone.sortedWith(tieBreak.reversed())
}
