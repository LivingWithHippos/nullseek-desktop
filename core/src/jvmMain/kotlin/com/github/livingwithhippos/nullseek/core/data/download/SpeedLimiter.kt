package com.github.livingwithhippos.nullseek.core.data.download

import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Limits the combined speed of every download sharing this instance.
 * Each read reserves its slot of time; callers sleep until their slot ends. Idle time is not saved up.
 */
class SpeedLimiter(
    private val bytesPerSecond: () -> Long,
    private val nanoTime: () -> Long = System::nanoTime,
) {
    private val mutex = Mutex()
    private var nextFree = 0L

    suspend fun acquire(bytes: Int) {
        val limit = bytesPerSecond()
        if (limit <= 0 || bytes <= 0) return
        val waitNanos =
            mutex.withLock {
                val now = nanoTime()
                val start = maxOf(now, nextFree)
                nextFree = start + bytes * 1_000_000_000L / limit
                nextFree - now
            }
        if (waitNanos > 1_000_000) delay(waitNanos / 1_000_000)
    }
}
