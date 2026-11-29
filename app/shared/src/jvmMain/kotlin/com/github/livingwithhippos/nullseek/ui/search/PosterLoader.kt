package com.github.livingwithhippos.nullseek.ui.search

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jetbrains.skia.Image
import java.util.concurrent.TimeUnit

/** Downloads and caches poster images (IMDb / Cinemeta) for the search screens. */
object PosterLoader {
    private const val MAX_ENTRIES = 60

    // access ordered LinkedHashMap as a small LRU cache
    private val cache =
        object : LinkedHashMap<String, ImageBitmap>(MAX_ENTRIES, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?): Boolean = size > MAX_ENTRIES
        }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient
            .Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun cached(url: String): ImageBitmap? = synchronized(cache) { cache[url] }

    suspend fun load(url: String): ImageBitmap? {
        cached(url)?.let { return it }
        val loaded =
            withContext(Dispatchers.IO) {
                runCatching {
                    val request = Request.Builder().url(url).build()
                    httpClient.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) return@use null
                        val bytes = response.body.bytes()
                        if (bytes.isEmpty()) return@use null
                        Image.makeFromEncoded(bytes).toComposeImageBitmap()
                    }
                }.getOrNull()
            }
        if (loaded != null) synchronized(cache) { cache[url] = loaded }
        return loaded
    }
}
