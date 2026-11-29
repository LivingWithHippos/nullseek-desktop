package com.github.livingwithhippos.nullseek.core.data.network

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** The DNS over HTTPS servers to pick from. [bootstrap] are their addresses, so finding them needs no DNS. */
enum class DohProvider(
    val url: String?,
    val bootstrap: List<String>,
) {
    OFF(null, emptyList()),
    CLOUDFLARE(
        "https://cloudflare-dns.com/dns-query",
        listOf("1.1.1.1", "1.0.0.1", "2606:4700:4700::1111", "2606:4700:4700::1001"),
    ),
    GOOGLE(
        "https://dns.google/dns-query",
        listOf("8.8.8.8", "8.8.4.4", "2001:4860:4860::8888", "2001:4860:4860::8844"),
    ),
    QUAD9(
        "https://dns.quad9.net/dns-query",
        listOf("9.9.9.9", "149.112.112.112", "2620:fe::fe", "2620:fe::9"),
    ),

    /** a server typed by the user, found with the system DNS */
    CUSTOM(null, emptyList()),
}

data class DohSettings(
    val provider: DohProvider = DohProvider.OFF,
    val customUrl: String = "",
) {
    /** The server to ask, null when DNS over HTTPS is off or the custom address is not valid. */
    val url: String?
        get() =
            when (provider) {
                DohProvider.CUSTOM -> customUrl.trim().takeIf { isValidDohUrl(it) }
                else -> provider.url
            }
}

/** DNS over HTTPS servers are reached with https only. */
fun isValidDohUrl(url: String): Boolean {
    val trimmed = url.trim()
    return trimmed.startsWith("https://", ignoreCase = true) && trimmed.length > "https://".length && ' ' !in trimmed
}

/**
 * The DNS over HTTPS setting read by [DohResolverProvider], which the JVM creates on its own,
 * outside of Koin. The app sets it from the preferences.
 */
object DohConfig {
    @Volatile
    private var current: DohSettings? = null

    @Volatile
    private var waitAtStart = false
    private val ready = CountDownLatch(1)

    /** Lookups made before the first [update] wait for it a moment, so the first requests already use the setting. */
    fun expectSettings() {
        waitAtStart = true
    }

    fun update(settings: DohSettings) {
        current = settings
        ready.countDown()
    }

    internal fun settings(): DohSettings? {
        if (waitAtStart) {
            ready.await(STARTUP_WAIT_MS, TimeUnit.MILLISECONDS)
            waitAtStart = false
        }
        return current
    }

    private const val STARTUP_WAIT_MS = 2000L
}
