package com.github.livingwithhippos.nullseek.core.data.network

import logcat.LogPriority
import logcat.logcat
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.dnsoverhttps.DnsOverHttps
import java.net.InetAddress
import java.net.UnknownHostException
import java.net.spi.InetAddressResolver
import java.net.spi.InetAddressResolver.LookupPolicy
import java.net.spi.InetAddressResolverProvider
import java.util.concurrent.TimeUnit
import java.util.stream.Stream

/**
 * Replaces the JVM name lookups, so every connection of the app (OkHttp, the Ktor debrid clients,
 * images) can use DNS over HTTPS. Registered in META-INF/services.
 */
class DohResolverProvider : InetAddressResolverProvider() {
    override fun get(configuration: Configuration): InetAddressResolver =
        DohResolver(configuration.builtinResolver(), DohConfig::settings)

    override fun name(): String = "nullseek-doh"
}

/**
 * Asks the server in [settings] when DNS over HTTPS is on, the system resolver otherwise.
 * When the server fails the system resolver is used, so a broken server does not take the app offline.
 */
internal class DohResolver(
    private val builtin: InetAddressResolver,
    private val settings: () -> DohSettings?,
    // the tests point this to a local http server
    private val serverUrl: (DohSettings) -> String? = { it.url },
) : InetAddressResolver {
    private data class Cached(
        val settings: DohSettings,
        val dns: DnsOverHttps,
    )

    @Volatile
    private var cached: Cached? = null

    @Volatile
    private var warnedFor: DohSettings? = null

    // the client of the DoH server finds hosts with the system resolver: going through this class would loop
    private val systemDns = Dns { host -> builtin.lookupByName(host, ANY).toList() }

    private val client by lazy {
        OkHttpClient
            .Builder()
            .dns(systemDns)
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()
    }

    override fun lookupByName(
        host: String,
        lookupPolicy: LookupPolicy,
    ): Stream<InetAddress> {
        val current = settings()
        val url = current?.let(serverUrl)
        if (current == null || url == null || host.isLocal()) return builtin.lookupByName(host, lookupPolicy)
        val addresses =
            try {
                dnsFor(current, url).lookup(host).filterBy(lookupPolicy)
            } catch (e: UnknownHostException) {
                warnOnce(current, host, e)
                emptyList()
            } catch (e: Exception) {
                warnOnce(current, host, e)
                emptyList()
            }
        return if (addresses.isEmpty()) builtin.lookupByName(host, lookupPolicy) else addresses.stream()
    }

    override fun lookupByAddress(addr: ByteArray): String = builtin.lookupByAddress(addr)

    private fun dnsFor(
        current: DohSettings,
        url: String,
    ): DnsOverHttps {
        cached?.takeIf { it.settings == current }?.let { return it.dns }
        val builder =
            DnsOverHttps
                .Builder()
                .client(client)
                .url(url.toHttpUrl())
                .includeIPv6(true)
        val bootstrap = current.provider.bootstrap.map { InetAddress.getByName(it) }
        if (bootstrap.isNotEmpty()) builder.bootstrapDnsHosts(bootstrap)
        val dns = builder.build()
        cached = Cached(current, dns)
        return dns
    }

    private fun warnOnce(
        current: DohSettings,
        host: String,
        e: Exception,
    ) {
        if (warnedFor == current) return
        warnedFor = current
        logcat("DohResolver", LogPriority.WARN) {
            "DNS over HTTPS failed for $host (${e.message}), using the system DNS until it works again"
        }
    }

    private companion object {
        val ANY: LookupPolicy = LookupPolicy.of(LookupPolicy.IPV4 or LookupPolicy.IPV6)

        fun String.isLocal(): Boolean =
            equals("localhost", ignoreCase = true) || endsWith(".localhost", ignoreCase = true) || endsWith(".local", ignoreCase = true)

        fun List<InetAddress>.filterBy(policy: LookupPolicy): List<InetAddress> {
            val flags = policy.characteristics()
            val v4 = filterIsInstance<java.net.Inet4Address>()
            val v6 = filterIsInstance<java.net.Inet6Address>()
            val wantV4 = flags and LookupPolicy.IPV4 != 0
            val wantV6 = flags and LookupPolicy.IPV6 != 0
            return when {
                wantV4 && !wantV6 -> v4
                wantV6 && !wantV4 -> v6
                flags and LookupPolicy.IPV6_FIRST != 0 -> v6 + v4
                else -> v4 + v6
            }
        }
    }
}
