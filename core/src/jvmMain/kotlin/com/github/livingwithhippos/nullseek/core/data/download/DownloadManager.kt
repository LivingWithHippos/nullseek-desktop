package com.github.livingwithhippos.nullseek.core.data.download

import com.github.livingwithhippos.nullseek.core.data.database.dao.DownloadDao
import com.github.livingwithhippos.nullseek.core.data.database.model.DownloadEntity
import com.github.livingwithhippos.nullseek.core.data.database.model.DownloadStatus
import com.github.livingwithhippos.nullseek.core.domain.DebridError
import com.github.livingwithhippos.nullseek.core.domain.DebridResult
import com.github.livingwithhippos.nullseek.core.domain.reason
import com.github.livingwithhippos.nullseek.data.repository.DownloadSettings
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import logcat.LogPriority
import logcat.asLog
import logcat.logcat
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

/** Progress of a running download, updated a few times per second. */
data class LiveProgress(
    val downloadedBytes: Long,
    val totalBytes: Long?,
    val bytesPerSecond: Long = 0,
    // waiting before retrying after a network error
    val retrying: Boolean = false,
)

/** A download row combined with its live progress. */
data class DownloadItem(
    val entity: DownloadEntity,
    val live: LiveProgress?,
) {
    val id get() = entity.id
    val status get() = entity.downloadStatus
    val downloadedBytes get() = live?.downloadedBytes ?: entity.downloadedBytes
    val totalBytes get() = live?.totalBytes ?: entity.totalBytes
    val bytesPerSecond get() = live?.bytesPerSecond ?: 0L
    val file get() = File(entity.directory, entity.fileName)
    val progress: Float?
        get() = totalBytes?.takeIf { it > 0 }?.let { (downloadedBytes.toFloat() / it).coerceIn(0f, 1f) }
    val etaSeconds: Long?
        get() {
            val total = totalBytes ?: return null
            val speed = bytesPerSecond.takeIf { it > 0 } ?: return null
            return ((total - downloadedBytes).coerceAtLeast(0) / speed)
        }

    /** The destination can change only before the first byte is written. */
    val canChangeDestination
        get() = downloadedBytes == 0L && (status == DownloadStatus.QUEUED || status == DownloadStatus.PAUSED)
}

/** A failure that retrying will not fix. */
class DownloadFailure(
    message: String,
) : Exception(message)

const val LINK_EXPIRED_MESSAGE = "Link expired or invalid, generate it again"
const val RENEWING_LINK_MESSAGE = "Getting a new link…"
const val RENEW_FAILED_PREFIX = "Couldn't get a new link: "

/**
 * Downloads files with OkHttp, one connection per file, resuming with HTTP Range requests.
 * State lives in the `downloads` table; the partial file is `<name>.part` next to the final one.
 */
class DownloadManager(
    private val dao: DownloadDao,
    private val settings: Flow<DownloadSettings>,
    private val reconnections: Flow<Unit> = emptyFlow(),
    private val client: OkHttpClient = defaultDownloadClient(),
    private val retryDelaysMillis: List<Long> = listOf(5_000, 15_000, 30_000),
    // generates a new link for downloads whose link expired, see [retry]
    private val linkRenewer: LinkRenewer? = null,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val started = AtomicBoolean(false)
    private val jobsMutex = Mutex()
    private val jobs = mutableMapOf<Long, Job>()
    private val wakeUps = Channel<Unit>(Channel.CONFLATED)
    private val live = MutableStateFlow<Map<Long, LiveProgress>>(emptyMap())

    // null until the stored settings arrive: a default in their place would send downloads
    // queued right after start to the system Downloads folder instead of the chosen one
    private val currentSettings: StateFlow<DownloadSettings?> =
        settings.stateIn(scope, SharingStarted.Eagerly, null)

    /** The stored settings, waiting for them on start. */
    private suspend fun settingsNow(): DownloadSettings = currentSettings.filterNotNull().first()

    // downloads run only after [schedule] waited for the settings, so they are there
    private val limiter = SpeedLimiter({ currentSettings.value?.speedLimit ?: 0L })

    val downloads: Flow<List<DownloadItem>> =
        combine(dao.observeAll(), live) { rows, progress ->
            rows.map { DownloadItem(it, progress[it.id]) }
        }

    val liveProgress: StateFlow<Map<Long, LiveProgress>> = live.asStateFlow()

    /** Number of queued or running downloads. */
    val activeCount: Flow<Int> =
        dao.observeAll().map { rows -> rows.count { it.downloadStatus.isActive } }.distinctUntilChanged()

    /**
     * Restores the queue after an app start and begins scheduling. Interrupted downloads continue
     * when the resume setting is on, otherwise everything unfinished is paused. Safe to call twice.
     */
    fun start() {
        if (!started.compareAndSet(false, true)) return
        scope.launch {
            val initial = settings.first()
            dao.moveStatus(DownloadStatus.RUNNING.name, DownloadStatus.QUEUED.name)
            if (!initial.resumeOnStart) {
                dao.moveStatus(DownloadStatus.QUEUED.name, DownloadStatus.PAUSED.name)
            }
            launch { for (signal in wakeUps) schedule() }
            launch {
                currentSettings.filterNotNull().map { it.maxConcurrent }.distinctUntilChanged().collect { wake() }
            }
            launch {
                reconnections.collect {
                    dao.getByStatus(DownloadStatus.FAILED.name)
                        .filter { it.networkError }
                        .forEach { dao.setStatus(it.id, DownloadStatus.QUEUED.name) }
                    wake()
                }
            }
            wake()
        }
    }

    /**
     * Queues [url]. [fileName] comes from the provider or the user and is kept; without it the
     * server's Content-Disposition or the URL is used. [directory] null means the default folder.
     * [origin] is where the link comes from, used to open the item again and to renew the link.
     */
    suspend fun enqueue(
        url: String,
        fileName: String? = null,
        size: Long? = null,
        directory: String? = null,
        origin: DownloadOrigin? = null,
    ): Long {
        val dir = File(directory ?: settingsNow().effectiveDirectory).absoluteFile
        val name = sanitizeFileName(fileName?.takeIf { it.isNotBlank() } ?: nameFromUrl(url))
        val id =
            jobsMutex.withLock {
                val unique = uniqueFileName(dir, name, takenNames(dir))
                dao.insert(
                    DownloadEntity(
                        url = url,
                        fileName = unique,
                        directory = dir.path,
                        totalBytes = size?.takeIf { it > 0 },
                        nameFixed = !fileName.isNullOrBlank(),
                        origin = origin,
                    ),
                )
            }
        wake()
        return id
    }

    /** Moves a download that has not started yet. Returns false once bytes were written. */
    suspend fun changeDestination(
        id: Long,
        directory: String,
        fileName: String? = null,
    ): Boolean =
        jobsMutex.withLock {
            val row = dao.get(id) ?: return@withLock false
            val status = row.downloadStatus
            if (id in jobs || row.downloadedBytes > 0 || !(status == DownloadStatus.QUEUED || status == DownloadStatus.PAUSED)) {
                return@withLock false
            }
            val dir = File(directory).absoluteFile
            val name = sanitizeFileName(fileName?.takeIf { it.isNotBlank() } ?: row.fileName)
            val unique = uniqueFileName(dir, name, takenNames(dir, exclude = id))
            dao.update(row.copy(directory = dir.path, fileName = unique, nameFixed = row.nameFixed || fileName != null))
            true
        }

    suspend fun pause(id: Long) {
        stopThen(id) { row ->
            if (row.downloadStatus.isActive) {
                dao.update(row.copy(status = DownloadStatus.PAUSED.name, downloadedBytes = partLength(row)))
            }
        }
    }

    suspend fun resume(id: Long) {
        val row = dao.get(id) ?: return
        if (row.downloadStatus == DownloadStatus.PAUSED || row.downloadStatus == DownloadStatus.FAILED) {
            dao.setStatus(id, DownloadStatus.QUEUED.name)
            wake()
        }
    }

    /**
     * Queues a failed or cancelled download again. When it failed because the link expired and its
     * origin is known, a new link is requested first and the download resumes from the partial file.
     */
    suspend fun retry(id: Long) {
        val row = dao.get(id) ?: return
        if (row.downloadStatus == DownloadStatus.FAILED && needsNewLink(row.error)) {
            val origin = row.origin
            val renewer = linkRenewer
            if (origin != null && origin.canRenew && renewer != null) {
                renewLink(row, origin, renewer)
                return
            }
        }
        if (row.downloadStatus == DownloadStatus.CANCELLED) {
            dao.update(row.copy(status = DownloadStatus.QUEUED.name, error = null, downloadedBytes = 0))
        } else {
            dao.setStatus(id, DownloadStatus.QUEUED.name)
        }
        wake()
    }

    // also after a failed or interrupted renewal, so Retry tries again
    private fun needsNewLink(error: String?): Boolean =
        error == LINK_EXPIRED_MESSAGE || error == RENEWING_LINK_MESSAGE || error?.startsWith(RENEW_FAILED_PREFIX) == true

    private suspend fun renewLink(
        row: DownloadEntity,
        origin: DownloadOrigin,
        renewer: LinkRenewer,
    ) {
        dao.update(row.copy(error = RENEWING_LINK_MESSAGE))
        val result =
            try {
                renewer.renew(origin)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                DebridResult.Err(DebridError.Network(e))
            }
        // the row may have been removed or changed while waiting
        val current = dao.get(row.id) ?: return
        if (current.downloadStatus != DownloadStatus.FAILED) return
        when (result) {
            is DebridResult.Ok -> {
                logcat(LogPriority.INFO) { "renewed the link of download ${row.id}" }
                // a new link may point to another server, its validators would not match
                dao.update(
                    current.copy(
                        url = result.value,
                        status = DownloadStatus.QUEUED.name,
                        error = null,
                        networkError = false,
                        etag = null,
                        lastModified = null,
                    ),
                )
                wake()
            }
            is DebridResult.Err -> {
                dao.update(current.copy(error = RENEW_FAILED_PREFIX + result.error.reason()))
            }
        }
    }

    /** Stops the download and deletes its partial file. */
    suspend fun cancel(id: Long) {
        stopThen(id) { row ->
            if (row.downloadStatus != DownloadStatus.COMPLETED) {
                partFile(row).delete()
                dao.update(row.copy(status = DownloadStatus.CANCELLED.name, downloadedBytes = 0, error = null))
            }
        }
    }

    /** Removes the row; the partial file is always deleted, a finished file only with [deleteFile]. */
    suspend fun remove(
        id: Long,
        deleteFile: Boolean = false,
    ) {
        stopThen(id) { row ->
            partFile(row).delete()
            if (deleteFile && row.downloadStatus == DownloadStatus.COMPLETED) File(row.directory, row.fileName).delete()
            dao.delete(id)
        }
    }

    suspend fun pauseAll() {
        dao.getAll().filter { it.downloadStatus.isActive }.forEach { pause(it.id) }
    }

    suspend fun resumeAll() {
        dao.moveStatus(DownloadStatus.PAUSED.name, DownloadStatus.QUEUED.name)
        wake()
    }

    suspend fun clearFinished() {
        dao.getAll()
            .filter { it.downloadStatus == DownloadStatus.FAILED || it.downloadStatus == DownloadStatus.CANCELLED }
            .forEach { partFile(it).delete() }
        dao.deleteFinished()
    }

    /**
     * Stops every transfer and saves its progress, leaving the rows RUNNING so that [start]
     * resumes or pauses them on the next launch. Blocks for at most [timeoutMillis].
     */
    fun shutdown(timeoutMillis: Long = 5_000) {
        runBlocking {
            withTimeoutOrNull(timeoutMillis) {
                val running = jobsMutex.withLock { jobs.values.toList() }
                running.forEach { it.cancelAndJoin() }
            }
        }
        scope.coroutineContext[Job]?.cancel()
    }

    private fun wake() {
        wakeUps.trySend(Unit)
    }

    private suspend fun schedule() {
        val maxConcurrent = settingsNow().maxConcurrent
        jobsMutex.withLock {
            val free = maxConcurrent - jobs.size
            if (free <= 0) return
            dao.getByStatus(DownloadStatus.QUEUED.name)
                .filter { it.id !in jobs }
                .take(free)
                .forEach { row ->
                    dao.setStatus(row.id, DownloadStatus.RUNNING.name)
                    val job = scope.launch { run(row.id) }
                    jobs[row.id] = job
                    job.invokeOnCompletion {
                        scope.launch {
                            jobsMutex.withLock { if (jobs[row.id] === job) jobs.remove(row.id) }
                            live.update { it - row.id }
                            wake()
                        }
                    }
                }
        }
    }

    /**
     * Stops the transfer of [id], then runs [block] on its row while holding the scheduler lock,
     * so the scheduler cannot start it again in between.
     */
    private suspend fun stopThen(
        id: Long,
        block: suspend (DownloadEntity) -> Unit,
    ) {
        while (true) {
            stopJob(id)
            val done =
                jobsMutex.withLock {
                    if (id in jobs) {
                        false
                    } else {
                        dao.get(id)?.let { block(it) }
                        true
                    }
                }
            if (done) return
        }
    }

    private suspend fun stopJob(id: Long) {
        val job = jobsMutex.withLock { jobs.remove(id) } ?: return
        job.cancelAndJoin()
        live.update { it - id }
    }

    private suspend fun takenNames(
        dir: File,
        exclude: Long? = null,
    ): Set<String> =
        dao.getAll()
            .filter { it.id != exclude && File(it.directory) == dir && !it.downloadStatus.isFinished }
            .map { it.fileName }
            .toSet()

    private fun partFile(row: DownloadEntity) = File(row.directory, "${row.fileName}.part")

    private fun partLength(row: DownloadEntity) = partFile(row).takeIf { it.exists() }?.length() ?: 0L

    private suspend fun run(id: Long) {
        var attempt = 0
        while (true) {
            try {
                transfer(id)
                return
            } catch (e: CancellationException) {
                throw e
            } catch (e: DownloadFailure) {
                logcat(LogPriority.WARN) { "download $id failed: ${e.message}" }
                dao.setStatus(id, DownloadStatus.FAILED.name, e.message)
                return
            } catch (e: IOException) {
                currentCoroutineContext().ensureActive()
                if (attempt < retryDelaysMillis.size) {
                    logcat(LogPriority.INFO) { "download $id: ${e.message}, retrying" }
                    live.update { map -> map[id]?.let { map + (id to it.copy(retrying = true, bytesPerSecond = 0)) } ?: map }
                    delay(retryDelaysMillis[attempt++])
                    continue
                }
                dao.setStatus(id, DownloadStatus.FAILED.name, e.message ?: "Network error", networkError = true)
                return
            } catch (e: Exception) {
                logcat(LogPriority.ERROR) { "download $id crashed: ${e.asLog()}" }
                dao.setStatus(id, DownloadStatus.FAILED.name, e.message ?: e.javaClass.simpleName)
                return
            }
        }
    }

    /** One HTTP attempt: resumes the partial file when the server supports ranges. */
    private suspend fun transfer(id: Long) {
        var row = dao.get(id) ?: return
        val dir = File(row.directory)
        if (!dir.isDirectory && !dir.mkdirs()) throw DownloadFailure("Folder not writable: ${dir.path}")
        if (!dir.canWrite()) throw DownloadFailure("Folder not writable: ${dir.path}")

        var part = partFile(row)
        val existing = partLength(row)
        val validator = row.etag?.takeUnless { it.startsWith("W/") } ?: row.lastModified
        val request =
            Request.Builder()
                .url(row.url)
                .header("Accept-Encoding", "identity")
                .apply {
                    if (existing > 0) {
                        header("Range", "bytes=$existing-")
                        validator?.let { header("If-Range", it) }
                    }
                }.build()
        val call = client.newCall(request)

        var written = existing
        try {
            coroutineScope {
                // blocking socket reads ignore coroutine cancellation: cancel the call instead
                val canceller = launch { try { awaitCancellation() } finally { call.cancel() } }
                try {
                    call.execute().use { response ->
                        val total =
                            when (val check = checkResponse(response, existing)) {
                                ResponseCheck.AlreadyComplete -> {
                                    finish(row, part, existing)
                                    return@use
                                }
                                is ResponseCheck.Download -> check.totalBytes
                            }
                        val append = response.code == 206 && existing > 0
                        written = if (append) existing else 0L

                        if (!row.nameFixed && written == 0L) {
                            contentDispositionName(response.header("Content-Disposition"))
                                ?.let(::sanitizeFileName)
                                ?.takeIf { it != row.fileName }
                                ?.let { serverName ->
                                    jobsMutex.withLock {
                                        part.delete()
                                        row = row.copy(fileName = uniqueFileName(dir, serverName, takenNames(dir, exclude = id)))
                                    }
                                    part = partFile(row)
                                }
                        }
                        if (total != null && dir.usableSpace < total - written) {
                            throw DownloadFailure("Not enough disk space")
                        }
                        row =
                            row.copy(
                                totalBytes = total ?: row.totalBytes.takeIf { written > 0 },
                                downloadedBytes = written,
                                etag = response.header("ETag") ?: row.etag.takeIf { append },
                                lastModified = response.header("Last-Modified") ?: row.lastModified.takeIf { append },
                                status = DownloadStatus.RUNNING.name,
                                error = null,
                                networkError = false,
                                nameFixed = true,
                            )
                        dao.update(row)

                        val meter = SpeedMeter(written)
                        live.update { it + (id to LiveProgress(written, row.totalBytes)) }
                        var lastSaved = System.nanoTime()
                        val buffer = ByteArray(64 * 1024)
                        val input = response.body.byteStream()
                        FileOutputStream(part, append).use { output ->
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val read = input.read(buffer)
                                if (read < 0) break
                                output.write(buffer, 0, read)
                                written += read
                                limiter.acquire(read)
                                meter.sample(written)?.let { speed ->
                                    live.update { it + (id to LiveProgress(written, row.totalBytes, speed)) }
                                }
                                val now = System.nanoTime()
                                if (now - lastSaved > 2_000_000_000L) {
                                    dao.updateProgress(id, written)
                                    lastSaved = now
                                }
                            }
                        }
                        val expected = row.totalBytes
                        if (expected != null && written < expected) {
                            throw IOException("Connection closed at $written of $expected bytes")
                        }
                        finish(row, part, written)
                    }
                } finally {
                    canceller.cancel()
                }
            }
        } catch (e: IOException) {
            // a cancelled call surfaces as an IOException: report the cancellation instead
            currentCoroutineContext().ensureActive()
            throw e
        } finally {
            withContext(NonCancellable) {
                val current = dao.get(id)
                if (current != null && current.downloadStatus != DownloadStatus.COMPLETED) {
                    dao.updateProgress(id, partLength(current))
                }
            }
        }
    }

    private sealed interface ResponseCheck {
        // 416 for a partial file that already holds the whole file
        data object AlreadyComplete : ResponseCheck

        data class Download(
            val totalBytes: Long?,
        ) : ResponseCheck
    }

    /** Throws for responses that cannot be downloaded. */
    private fun checkResponse(
        response: Response,
        existing: Long,
    ): ResponseCheck {
        val code = response.code
        when {
            code == 416 -> {
                val total = response.header("Content-Range")?.substringAfter('/')?.toLongOrNull()
                if (existing > 0 && (total == null || total == existing)) return ResponseCheck.AlreadyComplete
                throw DownloadFailure("The server rejected the resume request (HTTP 416)")
            }
            code == 401 || code == 403 || code == 404 || code == 410 -> throw DownloadFailure(LINK_EXPIRED_MESSAGE)
            code >= 500 || code == 408 || code == 429 -> throw IOException("HTTP $code")
            !response.isSuccessful -> throw DownloadFailure("HTTP $code")
        }
        val length = response.body.contentLength().takeIf { it >= 0 }
        val total =
            if (code == 206) {
                response.header("Content-Range")?.substringAfter('/')?.toLongOrNull() ?: length?.plus(existing)
            } else {
                length
            }
        return ResponseCheck.Download(total)
    }

    private suspend fun finish(
        row: DownloadEntity,
        part: File,
        size: Long,
    ) {
        val dir = File(row.directory)
        val finalName =
            jobsMutex.withLock {
                val name = if (File(dir, row.fileName).exists()) uniqueFileName(dir, row.fileName, takenNames(dir, exclude = row.id)) else row.fileName
                if (!part.renameTo(File(dir, name))) throw IOException("Could not rename ${part.name}")
                name
            }
        dao.update(
            row.copy(
                fileName = finalName,
                status = DownloadStatus.COMPLETED.name,
                downloadedBytes = size,
                totalBytes = size,
                error = null,
                networkError = false,
                completedAt = System.currentTimeMillis(),
            ),
        )
        live.update { it - row.id }
    }

    companion object {
        fun defaultDownloadClient(): OkHttpClient =
            OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .followRedirects(true)
                .build()
    }
}

/** Speed as a moving average, sampled at most every 500 ms. */
private class SpeedMeter(
    private var lastBytes: Long,
) {
    private var lastTime = System.nanoTime()
    private var average = 0.0

    fun sample(bytes: Long): Long? {
        val now = System.nanoTime()
        val elapsed = now - lastTime
        if (elapsed < 500_000_000L) return null
        val instant = (bytes - lastBytes) * 1_000_000_000.0 / elapsed
        average = if (average == 0.0) instant else average * 0.7 + instant * 0.3
        lastBytes = bytes
        lastTime = now
        return average.toLong()
    }
}
