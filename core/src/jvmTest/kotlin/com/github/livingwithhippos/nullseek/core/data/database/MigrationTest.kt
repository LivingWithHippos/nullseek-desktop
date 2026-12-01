package com.github.livingwithhippos.nullseek.core.data.database

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Opens databases made with an older exported schema, to check the auto migrations keep the data. */
class MigrationTest {
    private lateinit var dir: File

    @BeforeTest
    fun setUp() {
        dir = Files.createTempDirectory("migration").toFile()
    }

    @AfterTest
    fun tearDown() {
        dir.deleteRecursively()
    }

    // creates the tables of schemas/<version>.json and runs [insert] on them
    private fun createDatabase(
        file: File,
        version: Int,
        insert: List<String>,
    ) {
        val schema = File("schemas/${NullDatabase::class.qualifiedName}/$version.json")
        val database = Json.parseToJsonElement(schema.readText()).jsonObject.getValue("database").jsonObject
        val connection = BundledSQLiteDriver().open(file.path)
        try {
            database.getValue("entities").jsonArray.forEach { entity ->
                val table = entity.jsonObject.getValue("tableName").jsonPrimitive.content
                connection.execSQL(entity.jsonObject.getValue("createSql").jsonPrimitive.content.replace("\${TABLE_NAME}", table))
            }
            database.getValue("setupQueries").jsonArray.forEach { connection.execSQL(it.jsonPrimitive.content) }
            insert.forEach { connection.execSQL(it) }
            connection.execSQL("PRAGMA user_version = $version")
        } finally {
            connection.close()
        }
    }

    @Test
    fun version3DownloadsSurviveTheOriginColumns() =
        runBlocking<Unit> {
            val file = File(dir, "null.db")
            createDatabase(
                file,
                3,
                listOf(
                    "INSERT INTO providers (id, type, name, token, active) VALUES (1, 0, 'main', 'secret', 1)",
                    "INSERT INTO downloads (id, url, fileName, directory, totalBytes, downloadedBytes, status, error, networkError, " +
                        "etag, lastModified, nameFixed, createdAt, completedAt) VALUES (7, 'https://cdn/x', 'x.mkv', '/tmp', 10, 10, " +
                        "'COMPLETED', NULL, 0, NULL, NULL, 1, 100, 200)",
                ),
            )
            // no destructive fallback here: a missing migration fails the test
            val db =
                Room.databaseBuilder<NullDatabase>(name = file.path)
                    .setDriver(BundledSQLiteDriver())
                    .setQueryCoroutineContext(Dispatchers.IO)
                    .build()
            try {
                val row = db.download().get(7)!!
                assertEquals("x.mkv", row.fileName)
                assertEquals(200L, row.completedAt)
                assertNull(row.origin)
                assertEquals(listOf("main"), db.provider().getAll().map { it.name })
            } finally {
                db.close()
            }
        }
}
