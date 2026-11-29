package com.github.livingwithhippos.nullseek.core.utils

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.zip

/**
 * Tells when the computer has a working internet connection.
 * Desktops have no connectivity callbacks, so this polls a socket connection.
 */
class NetworkMonitor(
    private val pollMillis: Long = 10_000,
) {
    private val polling: Flow<Boolean> =
        flow {
            while (true) {
                emit(checkIfOnline())
                delay(pollMillis)
            }
        }.flowOn(Dispatchers.IO)

    val isOnline: Flow<Boolean> = polling.distinctUntilChanged()

    /** Emits when the connection comes back after being lost. */
    val events: Flow<Unit> =
        isOnline
            .zip(isOnline.drop(1)) { before, now -> !before && now }
            .filter { it }
            .map { }
}
