package com.github.livingwithhippos.nullseek.core.data.download

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DownloadNamesTest {
    @Test
    fun sanitizeRemovesSeparatorsAndReservedNames() {
        assertEquals("a_b_c.mkv", sanitizeFileName("a/b\\c.mkv"))
        assertEquals("what_.txt", sanitizeFileName("what?.txt"))
        assertEquals("_CON.txt", sanitizeFileName("CON.txt"))
        assertEquals("download", sanitizeFileName("  ..  "))
        assertEquals("tab_name", sanitizeFileName("tab\tname"))
    }

    @Test
    fun sanitizeCapsLongNamesKeepingTheExtension() {
        val long = "x".repeat(400) + ".mkv"
        val clean = sanitizeFileName(long)
        assertTrue(clean.toByteArray().size <= 200)
        assertTrue(clean.endsWith(".mkv"))
    }

    @Test
    fun contentDispositionVariants() {
        assertEquals("movie.mkv", contentDispositionName("attachment; filename=\"movie.mkv\""))
        assertEquals("movie.mkv", contentDispositionName("attachment; filename=movie.mkv"))
        assertEquals("film è.mkv", contentDispositionName("attachment; filename=\"x.mkv\"; filename*=UTF-8''film%20%C3%A8.mkv"))
        assertEquals("a \"b\".txt", contentDispositionName("attachment; filename=\"a \\\"b\\\".txt\""))
        assertEquals("passwd", contentDispositionName("attachment; filename=\"../../etc/passwd\""))
        assertNull(contentDispositionName("inline"))
        assertNull(contentDispositionName(null))
    }

    @Test
    fun nameFromUrlUsesTheLastSegment() {
        assertEquals("file.zip", nameFromUrl("https://example.com/d/abc/file.zip?token=1"))
        assertEquals("download", nameFromUrl("https://example.com/"))
        assertEquals("download", nameFromUrl("not a url"))
    }

    @Test
    fun uniqueNameSkipsFilesPartialsAndTakenNames() {
        val dir = Files.createTempDirectory("names").toFile()
        File(dir, "a.bin").writeText("x")
        File(dir, "a (1).bin.part").writeText("x")
        assertEquals("a (3).bin", uniqueFileName(dir, "a.bin", taken = setOf("a (2).bin")))
        assertEquals("b.bin", uniqueFileName(dir, "b.bin"))
        assertEquals("noext (1)", uniqueFileName(dir, "noext", taken = setOf("noext")))
    }
}
