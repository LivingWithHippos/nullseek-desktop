package com.github.livingwithhippos.nullseek.core.utils

import java.net.InetSocketAddress
import java.net.Socket

/** Best effort connectivity check: can we open a socket to a public DNS server. */
internal fun checkIfOnline(): Boolean =
    runCatching {
        Socket().use { it.connect(InetSocketAddress("1.1.1.1", 53), 1500) }
        true
    }.getOrDefault(false)
