package com.github.livingwithhippos.nullseek.core.data.download

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.github.livingwithhippos.nullseek.core.data.database.NullDatabase
import com.github.livingwithhippos.nullseek.core.data.database.model.DownloadEntity
import com.github.livingwithhippos.nullseek.core.data.database.model.DownloadStatus
import com.github.livingwithhippos.nullseek.data.repository.DownloadSettings
import java.io.File
import java.nio.file.Files
import java.util.concurrent.TimeUnit
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okio.Buffer

/** Serves [data] with Range support, or the responses in [script] first. */
private class FileDispatcher(
    var data: ByteArray,
    var honorRange: Boolean = true,
    var throttle: Boolean = false,
    var contentDisposition: String? = null,
    val script: ArrayDeque<MockResponse> = ArrayDeque(),
) : Dispatcher() {
    override fun dispatch(request: RecordedRequest): MockResponse {
        script.removeFirstOrNull()?.let { return it }
        val range = request.headers["Range"]?.removePrefix("bytes=")?.substringBefore('-')?.toLongOrNull()
        val builder = MockResponse.Builder().addHeader("ETag", "\"v1\"")
        contentDisposition?.let { builder.addHeader("Content-Disposition", it) }
        if (throttle) builder.throttleBody(64 * 1024, 40, TimeUnit.MILLISECONDS)
        if (range != null && honorRange) {
            if (range >= data.size) {
                return builder.code(416).addHeader("Content-Range", "bytes */${data.size}").build()
            }
            return builder
                .code(206)
                .addHeader("Content-Range", "bytes $range-${data.size - 1}/${data.size}")
                .body(Buffer().write(data, range.toInt(), data.size - range.toInt()))
                .build()
        }
        return builder.code(200).body(Buffer().write(data)).build()
    }
}

class DownloadManagerTest {
    private lateinit var server: MockWebServer
    private lateinit var db: NullDatabase
    private lateinit var dir: File
    private lateinit var settings: MutableStateFlow<DownloadSettings>
    private val dispatcher = FileDispatcher(Random(1).nextBytes(1024 * 1024))
    private val managers = mutableListOf<DownloadManager>()

    @BeforeTest
    fun setUp() {
        server = MockWebServer()
        server.dispatcher = dispatcher
        server.start()
        db =
            Room.inMemoryDatabaseBuilder<NullDatabase>()
                .setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.IO)
                .build()
        dir = Files.createTempDirectory("downloads").toFile()
        settings = MutableStateFlow(DownloadSettings(directory = dir.path))
    }

    @AfterTest
    fun tearDown() {
        managers.forEach { it.shutdown(1_000) }
        server.close()
        db.close()
        dir.deleteRecursively()
    }

    private fun manager() =
        DownloadManager(
            dao = db.download(),
            settings = settings,
            retryDelaysMillis = listOf(50, 50),
        ).also { managers += it }

    private val dao get() = db.download()

    private fun url(name: String = "file.bin") = server.url("/d/$name").toString()

    private suspend fun awaitRow(
        id: Long,
        timeoutMillis: Long = 15_000,
        predicate: (DownloadEntity) -> Boolean,
    ): DownloadEntity =
        withTimeout(timeoutMillis) {
            while (true) {
                dao.get(id)?.takeIf(predicate)?.let { return@withTimeout it }
                delay(20)
            }
            @Suppress("UNREACHABLE_CODE")
            error("unreachable")
        }

    private suspend fun awaitStatus(
        id: Long,
        status: DownloadStatus,
    ) = awaitRow(id) { it.downloadStatus == status }

    @Test
    fun downloadsAFile() =
        runBlocking<Unit> {
            val manager = manager()
            manager.start()
            val id = manager.enqueue(url(), fileName = "a.bin")
            val row = awaitStatus(id, DownloadStatus.COMPLETED)
            assertContentEquals(dispatcher.data, File(dir, "a.bin").readBytes())
            assertFalse(File(dir, "a.bin.part").exists())
            assertEquals(dispatcher.data.size.toLong(), row.totalBytes)
            assertNotNull(row.completedAt)
        }

    @Test
    fun pausesAndResumesWithARangeRequest() =
        runBlocking<Unit> {
            dispatcher.data = Random(2).nextBytes(3 * 1024 * 1024)
            dispatcher.throttle = true
            val manager = manager()
            manager.start()
            val id = manager.enqueue(url(), fileName = "big.bin")
            withTimeout(10_000) {
                while ((manager.liveProgress.value[id]?.downloadedBytes ?: 0) < 300_000) delay(20)
            }
            manager.pause(id)
            val paused = dao.get(id)!!
            assertEquals(DownloadStatus.PAUSED, paused.downloadStatus)
            val partSize = File(dir, "big.bin.part").length()
            assertTrue(partSize in 1 until dispatcher.data.size, "partial size $partSize")
            assertEquals(partSize, paused.downloadedBytes)

            dispatcher.throttle = false
            manager.resume(id)
            awaitStatus(id, DownloadStatus.COMPLETED)
            assertContentEquals(dispatcher.data, File(dir, "big.bin").readBytes())

            server.takeRequest()
            val resumed = server.takeRequest()
            assertEquals("bytes=$partSize-", resumed.headers["Range"])
            assertEquals("\"v1\"", resumed.headers["If-Range"])
        }

    @Test
    fun restartsWhenTheServerIgnoresRange() =
        runBlocking<Unit> {
            dispatcher.honorRange = false
            File(dir, "r.bin.part").writeBytes(ByteArray(1000) { 7 })
            val id = dao.insert(DownloadEntity(url = url(), fileName = "r.bin", directory = dir.path, downloadedBytes = 1000))
            manager().start()
            awaitStatus(id, DownloadStatus.COMPLETED)
            assertContentEquals(dispatcher.data, File(dir, "r.bin").readBytes())
        }

    @Test
    fun completesWhenThePartialFileIsAlreadyWhole() =
        runBlocking<Unit> {
            File(dir, "w.bin.part").writeBytes(dispatcher.data)
            val id = dao.insert(DownloadEntity(url = url(), fileName = "w.bin", directory = dir.path))
            manager().start()
            awaitStatus(id, DownloadStatus.COMPLETED)
            assertContentEquals(dispatcher.data, File(dir, "w.bin").readBytes())
        }

    @Test
    fun expiredLinksFailWithoutRetrying() =
        runBlocking<Unit> {
            dispatcher.script += MockResponse.Builder().code(403).build()
            val manager = manager()
            manager.start()
            val id = manager.enqueue(url(), fileName = "e.bin")
            val row = awaitStatus(id, DownloadStatus.FAILED)
            assertEquals(LINK_EXPIRED_MESSAGE, row.error)
            assertFalse(row.networkError)
            assertEquals(1, server.requestCount)
        }

    @Test
    fun retriesServerErrors() =
        runBlocking<Unit> {
            dispatcher.script += MockResponse.Builder().code(503).build()
            dispatcher.script += MockResponse.Builder().code(503).build()
            val manager = manager()
            manager.start()
            val id = manager.enqueue(url(), fileName = "s.bin")
            awaitStatus(id, DownloadStatus.COMPLETED)
            assertEquals(3, server.requestCount)
        }

    @Test
    fun networkFailuresAreMarkedForRetry() =
        runBlocking<Unit> {
            repeat(3) { dispatcher.script += MockResponse.Builder().code(503).build() }
            val manager = manager()
            manager.start()
            val id = manager.enqueue(url(), fileName = "n.bin")
            val row = awaitStatus(id, DownloadStatus.FAILED)
            assertTrue(row.networkError)
        }

    @Test
    fun nameCollisionsGetANumber() =
        runBlocking<Unit> {
            File(dir, "a.bin").writeText("old")
            val manager = manager()
            manager.start()
            val id = manager.enqueue(url(), fileName = "a.bin")
            assertEquals("a (1).bin", dao.get(id)!!.fileName)
            awaitStatus(id, DownloadStatus.COMPLETED)
            assertEquals("old", File(dir, "a.bin").readText())
            assertContentEquals(dispatcher.data, File(dir, "a (1).bin").readBytes())
        }

    @Test
    fun usesTheServerNameWhenNoneIsGiven() =
        runBlocking<Unit> {
            dispatcher.contentDisposition = "attachment; filename=\"server.mkv\""
            val manager = manager()
            manager.start()
            val id = manager.enqueue(url("abc123"))
            val row = awaitStatus(id, DownloadStatus.COMPLETED)
            assertEquals("server.mkv", row.fileName)
            assertTrue(File(dir, "server.mkv").exists())
        }

    @Test
    fun appliesTheSpeedLimit() =
        runBlocking<Unit> {
            settings.value = settings.value.copy(speedLimit = 512L * 1024)
            val manager = manager()
            manager.start()
            val begin = System.nanoTime()
            val id = manager.enqueue(url(), fileName = "slow.bin")
            awaitStatus(id, DownloadStatus.COMPLETED)
            val seconds = (System.nanoTime() - begin) / 1e9
            assertTrue(seconds >= 1.6, "1 MB at 512 KB/s took $seconds s")
        }

    @Test
    fun interruptedDownloadsResumeOnStart() =
        runBlocking<Unit> {
            val id = dao.insert(DownloadEntity(url = url(), fileName = "i.bin", directory = dir.path, status = DownloadStatus.RUNNING.name))
            manager().start()
            awaitStatus(id, DownloadStatus.COMPLETED)
        }

    @Test
    fun interruptedDownloadsStayPausedWhenResumeIsOff() =
        runBlocking<Unit> {
            settings.value = settings.value.copy(resumeOnStart = false)
            val running = dao.insert(DownloadEntity(url = url(), fileName = "p1.bin", directory = dir.path, status = DownloadStatus.RUNNING.name))
            val queued = dao.insert(DownloadEntity(url = url(), fileName = "p2.bin", directory = dir.path))
            manager().start()
            awaitStatus(running, DownloadStatus.PAUSED)
            awaitStatus(queued, DownloadStatus.PAUSED)
            delay(300)
            assertEquals(0, server.requestCount)
        }

    @Test
    fun perLinkDestinations() =
        runBlocking<Unit> {
            val manager = manager()
            val custom = File(dir, "custom/nested")
            val defaultId = manager.enqueue(url(), fileName = "default.bin")
            val customId = manager.enqueue(url(), fileName = "custom.bin", directory = custom.path)
            // changing the default afterwards must not move queued downloads
            val newDefault = File(dir, "other").apply { mkdirs() }
            settings.value = settings.value.copy(directory = newDefault.path)
            manager.start()
            awaitStatus(defaultId, DownloadStatus.COMPLETED)
            awaitStatus(customId, DownloadStatus.COMPLETED)
            assertTrue(File(dir, "default.bin").exists())
            assertTrue(File(custom, "custom.bin").exists())
            val laterId = manager.enqueue(url(), fileName = "later.bin")
            awaitStatus(laterId, DownloadStatus.COMPLETED)
            assertTrue(File(newDefault, "later.bin").exists())
        }

    @Test
    fun changesDestinationOnlyBeforeTheFirstByte() =
        runBlocking<Unit> {
            val manager = manager()
            val id = manager.enqueue(url(), fileName = "move.bin")
            val target = File(dir, "moved")
            assertTrue(manager.changeDestination(id, target.path, "renamed.bin"))
            manager.start()
            awaitStatus(id, DownloadStatus.COMPLETED)
            assertTrue(File(target, "renamed.bin").exists())
            assertFalse(manager.changeDestination(id, dir.path))
        }

    @Test
    fun cancelDeletesThePartialFile() =
        runBlocking<Unit> {
            dispatcher.data = Random(3).nextBytes(3 * 1024 * 1024)
            dispatcher.throttle = true
            val manager = manager()
            manager.start()
            val id = manager.enqueue(url(), fileName = "c.bin")
            withTimeout(10_000) {
                while ((manager.liveProgress.value[id]?.downloadedBytes ?: 0) < 100_000) delay(20)
            }
            manager.cancel(id)
            assertEquals(DownloadStatus.CANCELLED, dao.get(id)!!.downloadStatus)
            assertFalse(File(dir, "c.bin.part").exists())
            manager.remove(id)
            assertNull(dao.get(id))
        }

    @Test
    fun respectsTheConcurrencyLimit() =
        runBlocking<Unit> {
            dispatcher.throttle = true
            settings.value = settings.value.copy(maxConcurrent = 1)
            val manager = manager()
            manager.start()
            val first = manager.enqueue(url(), fileName = "one.bin")
            val second = manager.enqueue(url(), fileName = "two.bin")
            awaitStatus(first, DownloadStatus.RUNNING)
            delay(200)
            assertEquals(DownloadStatus.QUEUED, dao.get(second)!!.downloadStatus)
            dispatcher.throttle = false
            awaitStatus(second, DownloadStatus.COMPLETED)
        }
}
