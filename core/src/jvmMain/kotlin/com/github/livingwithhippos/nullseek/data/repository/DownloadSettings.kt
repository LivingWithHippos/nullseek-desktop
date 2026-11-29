package com.github.livingwithhippos.nullseek.data.repository

import com.github.livingwithhippos.nullseek.utils.downloadsDirectory

const val DEFAULT_CONCURRENT_DOWNLOADS = 2
const val MAX_CONCURRENT_DOWNLOADS = 5

/** Speed limit choices in bytes per second, 0 is unlimited. */
val DOWNLOAD_SPEED_LIMITS: List<Long> = listOf(0L, 1L, 2L, 5L, 10L, 20L, 50L).map { it * 1024 * 1024 }

data class DownloadSettings(
    // null means the system Downloads folder
    val directory: String? = null,
    val maxConcurrent: Int = DEFAULT_CONCURRENT_DOWNLOADS,
    val speedLimit: Long = 0L,
    val resumeOnStart: Boolean = true,
    val askLocation: Boolean = false,
) {
    val effectiveDirectory: String get() = directory ?: downloadsDirectory().absolutePath
}

enum class DownloadSortOption { ADDED, COMPLETED, NAME, SIZE, PROGRESS }

/** How the Downloads tab orders each section. Newest first by default. */
data class DownloadSort(
    val option: DownloadSortOption = DownloadSortOption.ADDED,
    val ascending: Boolean = false,
)
