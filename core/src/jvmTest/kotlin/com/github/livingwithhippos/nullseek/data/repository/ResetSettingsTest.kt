package com.github.livingwithhippos.nullseek.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.github.livingwithhippos.nullseek.core.data.network.DohProvider
import com.github.livingwithhippos.nullseek.core.data.network.DohSettings
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okio.Path.Companion.toPath

class ResetSettingsTest {
    private val dir: File = Files.createTempDirectory("prefs").toFile()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val repository =
        PreferencesRepository(
            PreferenceDataStoreFactory.createWithPath(scope = scope) { File(dir, "settings.preferences_pb").absolutePath.toPath() },
        )

    @AfterTest
    fun tearDown() {
        scope.cancel()
        dir.deleteRecursively()
    }

    @Test
    fun resetRestoresTheDefaultsAndKeepsTheSearchHistory() =
        runBlocking<Unit> {
            val defaultTheme = repository.themeMode.first()
            val defaultDownloads = repository.downloadSettings.first()
            val defaultDoh = repository.dohSettings.first()

            repository.setThemeMode(if (defaultTheme == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK)
            repository.setDownloadDirectory(dir.path)
            repository.setDohSettings(DohSettings(DohProvider.QUAD9))
            repository.addSearchHistoryQuery("big buck bunny")
            assertEquals(dir.path, repository.downloadSettings.first().directory)

            repository.resetSettings()

            assertEquals(defaultTheme, repository.themeMode.first())
            assertEquals(defaultDownloads, repository.downloadSettings.first())
            assertEquals(defaultDoh, repository.dohSettings.first())
            assertEquals(listOf("big buck bunny"), repository.searchHistory.first())
        }
}
