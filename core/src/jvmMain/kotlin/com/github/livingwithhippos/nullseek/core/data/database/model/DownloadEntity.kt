package com.github.livingwithhippos.nullseek.core.data.database.model

import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.github.livingwithhippos.nullseek.core.data.download.DownloadOrigin

enum class DownloadStatus {
    QUEUED,
    RUNNING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED,
    ;

    val isActive get() = this == QUEUED || this == RUNNING
    val isFinished get() = this == COMPLETED || this == FAILED || this == CANCELLED
}

/** A file downloaded by the built-in download manager. */
@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    // final name, without the .part suffix used while downloading
    val fileName: String,
    // absolute folder, fixed when the download is queued
    val directory: String,
    val totalBytes: Long? = null,
    val downloadedBytes: Long = 0,
    val status: String = DownloadStatus.QUEUED.name,
    val error: String? = null,
    // true when the last failure was a network error, so it can be retried on reconnection
    val networkError: Boolean = false,
    // validators sent with If-Range when resuming
    val etag: String? = null,
    val lastModified: String? = null,
    // true once the file name came from the server or the user, so it is not replaced
    val nameFixed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    // where the file comes from, null for downloads queued before it was stored
    @Embedded(prefix = "origin_")
    val origin: DownloadOrigin? = null,
) {
    val downloadStatus: DownloadStatus
        get() = runCatching { DownloadStatus.valueOf(status) }.getOrDefault(DownloadStatus.FAILED)
}
