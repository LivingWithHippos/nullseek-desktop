package com.github.livingwithhippos.nullseek.core.data.network

import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okio.Buffer
import okio.ByteString.Companion.decodeBase64
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.InetAddress
import java.net.spi.InetAddressResolver
import java.net.spi.InetAddressResolver.LookupPolicy
import java.util.stream.Stream
import kotlin.streams.toList

/** Answers A queries with [address] and AAAA queries with no records, in the DNS wire format. */
private class DnsDispatcher(
    var address: ByteArray = byteArrayOf(1, 2, 3, 4),
    var fail: Boolean = false,
) : Dispatcher() {
    val queries = mutableListOf<String>()

    override fun dispatch(request: RecordedRequest): MockResponse {
        if (fail) return MockResponse.Builder().code(500).build()
        val query =
            request.url.queryParameter("dns")!!.decodeBase64()!!.toByteArray()
        // the question starts after the 12 byte header and ends with type and class
        var end = 12
        while (query[end].toInt() != 0) end += query[end] + 1
        end += 5
        val type = ((query[end - 4].toInt() and 0xff) shl 8) or (query[end - 3].toInt() and 0xff)
        queries.add(if (type == 1) "A" else "AAAA")
        val answers = if (type == 1) 1 else 0
        val body =
            Buffer()
                .write(query, 0, 2)
                .writeShort(0x8180)
                .writeShort(1)
                .writeShort(answers)
                .writeShort(0)
                .writeShort(0)
                .write(query, 12, end - 12)
        if (answers == 1) {
            body
                .writeShort(0xc00c)
                .writeShort(1)
                .writeShort(1)
                .writeInt(60)
                .writeShort(4)
                .write(address)
        }
        return MockResponse
            .Builder()
            .code(200)
            .addHeader("Content-Type", "application/dns-message")
            .body(body)
            .build()
    }
}

/** The system resolver: localhost and a fixed address for everything else, to tell it apart. */
private class FakeSystemResolver : InetAddressResolver {
    val lookups = mutableListOf<String>()

    override fun lookupByName(
        host: String,
        lookupPolicy: LookupPolicy,
    ): Stream<InetAddress> {
        lookups.add(host)
        return if (host == "localhost") {
            Stream.of(InetAddress.getByAddress("localhost", byteArrayOf(127, 0, 0, 1)))
        } else {
            Stream.of(InetAddress.getByAddress(host, byteArrayOf(10, 0, 0, 1)))
        }
    }

    override fun lookupByAddress(addr: ByteArray): String = "host"
}

class DohResolverTest {
    private val server = MockWebServer()
    private val dispatcher = DnsDispatcher()
    private val system = FakeSystemResolver()
    private var settings: DohSettings? = DohSettings(DohProvider.CUSTOM, "https://unused.example/dns-query")
    private val any = LookupPolicy.of(LookupPolicy.IPV4 or LookupPolicy.IPV6)

    private fun resolver() = DohResolver(system, { settings }, { if (it.provider == DohProvider.OFF) null else server.url("/dns-query").toString() })

    @Before
    fun setUp() {
        server.dispatcher = dispatcher
        server.start()
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun answersComeFromTheDohServer() {
        val addresses = resolver().lookupByName("example.com", any).toList()
        assertEquals(listOf("1.2.3.4"), addresses.map { it.hostAddress })
        assertTrue("A" in dispatcher.queries)
        assertFalse("example.com" in system.lookups)
    }

    @Test
    fun theSystemResolverIsUsedWhenTheServerFails() {
        dispatcher.fail = true
        val addresses = resolver().lookupByName("example.com", any).toList()
        assertEquals(listOf("10.0.0.1"), addresses.map { it.hostAddress })
        assertTrue("example.com" in system.lookups)
    }

    @Test
    fun offAndLocalHostsSkipTheServer() {
        val resolver = resolver()
        assertEquals("127.0.0.1", resolver.lookupByName("localhost", any).toList().single().hostAddress)
        settings = DohSettings(DohProvider.OFF)
        assertEquals("10.0.0.1", resolver.lookupByName("example.com", any).toList().single().hostAddress)
        settings = null
        assertEquals("10.0.0.1", resolver.lookupByName("example.org", any).toList().single().hostAddress)
        assertTrue(dispatcher.queries.isEmpty())
    }

    @Test
    fun onlyHttpsAddressesAreAccepted() {
        assertTrue(isValidDohUrl(" https://dns.example/dns-query "))
        assertFalse(isValidDohUrl("http://dns.example/dns-query"))
        assertFalse(isValidDohUrl("https://"))
        assertEquals(null, DohSettings(DohProvider.CUSTOM, "dns.example").url)
        assertEquals("https://dns.google/dns-query", DohSettings(DohProvider.GOOGLE).url)
    }
}
