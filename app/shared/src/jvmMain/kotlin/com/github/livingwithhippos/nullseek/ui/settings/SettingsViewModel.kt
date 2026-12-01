package com.github.livingwithhippos.nullseek.ui.settings

import com.github.livingwithhippos.nullseek.core.data.network.DohSettings
import com.github.livingwithhippos.nullseek.data.repository.DownloadSettings
import com.github.livingwithhippos.nullseek.data.repository.AccessibilitySettings
import org.jetbrains.compose.resources.StringResource

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.livingwithhippos.nullseek.resources.*
import com.github.livingwithhippos.nullseek.core.data.repository.BackupRepository
import com.github.livingwithhippos.nullseek.data.repository.DEFAULT_PAGING_LOAD_SIZE
import com.github.livingwithhippos.nullseek.data.repository.DownloadZipMode
import com.github.livingwithhippos.nullseek.data.repository.PreferencesRepository
import com.github.livingwithhippos.nullseek.data.repository.SeedingOption
import com.github.livingwithhippos.nullseek.data.repository.ThemeColor
import com.github.livingwithhippos.nullseek.data.repository.ThemeMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.github.livingwithhippos.nullseek.core.di.appDataDirectory
import com.github.livingwithhippos.nullseek.core.domain.DebridServiceProvider
import com.github.livingwithhippos.nullseek.utils.openFolder
import java.io.File
import org.koin.core.annotation.KoinViewModel

sealed interface SettingsEvent {
    data class ShowMessage(
        val resId: StringResource,
    ) : SettingsEvent

    data class WriteBackupFile(
        val json: String,
    ) : SettingsEvent

    data object BackupRestored : SettingsEvent
}

@KoinViewModel
class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val backupRepository: BackupRepository,
    private val debridProvider: DebridServiceProvider,
) : ViewModel() {
    /** The folder with the database and the settings file. */
    val dataDirectory: String = appDataDirectory().absolutePath

    fun openDataFolder() {
        viewModelScope.launch {
            val opened = withContext(Dispatchers.IO) { openFolder(File(dataDirectory)) }
            if (!opened) _events.emit(SettingsEvent.ShowMessage(Res.string.data_open_folder_failed))
        }
    }

    /** Puts every setting back to its default; accounts, add-ons, indexers and downloads are kept. */
    fun resetSettings() {
        viewModelScope.launch {
            preferencesRepository.resetSettings()
            debridProvider.clearCaches()
            _events.emit(SettingsEvent.ShowMessage(Res.string.data_reset_done))
        }
    }

    private val _events = MutableSharedFlow<SettingsEvent>()
    val events: SharedFlow<SettingsEvent> = _events.asSharedFlow()

    private val _isBackupBusy = MutableStateFlow(false)
    val isBackupBusy: StateFlow<Boolean> = _isBackupBusy.asStateFlow()

    val downloadZipMode: StateFlow<DownloadZipMode> =
        preferencesRepository.downloadZipMode.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DownloadZipMode.ASK,
        )

    val defaultSeedingOption: StateFlow<SeedingOption> =
        preferencesRepository.defaultSeedingOption.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SeedingOption.AUTO,
        )

    val pagingLoadSize: StateFlow<Int> =
        preferencesRepository.pagingLoadSize.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DEFAULT_PAGING_LOAD_SIZE,
        )

    val searchAutoAddDownload: StateFlow<Boolean> =
        preferencesRepository.searchAutoAddDownload.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false,
        )

    val downloadSettings: StateFlow<DownloadSettings> =
        preferencesRepository.downloadSettings.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = DownloadSettings(),
        )

    fun setDownloadDirectory(path: String?) {
        viewModelScope.launch { preferencesRepository.setDownloadDirectory(path) }
    }

    fun setAskDownloadLocation(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAskDownloadLocation(enabled) }
    }

    fun setMaxConcurrentDownloads(count: Int) {
        viewModelScope.launch { preferencesRepository.setMaxConcurrentDownloads(count) }
    }

    fun setDownloadSpeedLimit(bytesPerSecond: Long) {
        viewModelScope.launch { preferencesRepository.setDownloadSpeedLimit(bytesPerSecond) }
    }

    fun setResumeDownloadsOnStart(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setResumeDownloadsOnStart(enabled) }
    }

    val accessibility: StateFlow<AccessibilitySettings> =
        preferencesRepository.accessibility.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AccessibilitySettings(),
        )

    val imdbDetailsExpanded: StateFlow<Boolean> =
        preferencesRepository.imdbDetailsExpanded.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false,
        )

    val searchCheckCache: StateFlow<Boolean> =
        preferencesRepository.searchCheckCache.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true,
        )

    val playlistSortByName: StateFlow<Boolean> =
        preferencesRepository.playlistSortByName.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false,
        )

    val dohSettings: StateFlow<DohSettings> =
        preferencesRepository.dohSettings.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DohSettings(),
        )

    val playlistSubtitles: StateFlow<Boolean> =
        preferencesRepository.playlistSubtitles.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false,
        )

    val filterFilesFullPath: StateFlow<Boolean> =
        preferencesRepository.filterFilesFullPath.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false,
        )

    val themeMode: StateFlow<ThemeMode> =
        preferencesRepository.themeMode.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ThemeMode.SYSTEM,
        )

    val themeColor: StateFlow<ThemeColor> =
        preferencesRepository.themeColor.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ThemeColor.SYSTEM,
        )

    val useStandardFont: StateFlow<Boolean> =
        preferencesRepository.useStandardFont.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false,
        )

    val externalDisclaimerAccepted: StateFlow<Boolean> =
        preferencesRepository.externalDisclaimerAccepted.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false,
        )

    fun acceptExternalDisclaimer() {
        viewModelScope.launch {
            preferencesRepository.setExternalDisclaimerAccepted(true)
        }
    }

    fun setSearchAutoAddDownload(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setSearchAutoAddDownload(enabled) }
    }

    fun setImdbDetailsExpanded(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setImdbDetailsExpanded(enabled) }
    }

    fun setSearchCheckCache(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setSearchCheckCache(enabled) }
    }

    fun setPlaylistSortByName(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setPlaylistSortByName(enabled) }
    }

    fun setDohSettings(settings: DohSettings) {
        viewModelScope.launch { preferencesRepository.setDohSettings(settings) }
    }

    fun setPlaylistSubtitles(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setPlaylistSubtitles(enabled) }
    }

    fun setFilterFilesFullPath(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setFilterFilesFullPath(enabled) }
    }

    fun setDownloadZipMode(mode: DownloadZipMode) {
        viewModelScope.launch {
            preferencesRepository.setDownloadZipMode(mode)
        }
    }

    fun setDefaultSeedingOption(option: SeedingOption) {
        viewModelScope.launch { preferencesRepository.setDefaultSeedingOption(option) }
    }

    fun setPagingLoadSize(size: Int) {
        viewModelScope.launch {
            preferencesRepository.setPagingLoadSize(size)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setThemeColor(color: ThemeColor) {
        viewModelScope.launch {
            preferencesRepository.setThemeColor(color)
        }
    }

    fun setTextScale(scale: Float) {
        viewModelScope.launch { preferencesRepository.setTextScale(scale) }
    }

    fun setUiZoom(zoom: Float) {
        viewModelScope.launch { preferencesRepository.setUiZoom(zoom) }
    }

    fun setHighContrast(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setHighContrast(enabled) }
    }

    fun setReduceMotion(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setReduceMotion(enabled) }
    }

    fun setUseStandardFont(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setUseStandardFont(enabled) }
    }

    fun exportBackup() {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            backupRepository
                .createBackupJson()
                .onSuccess { json ->
                    _events.emit(SettingsEvent.WriteBackupFile(json))
                }.onFailure {
                    _events.emit(SettingsEvent.ShowMessage(Res.string.backup_create_failed))
                }
            _isBackupBusy.value = false
        }
    }

    fun onBackupWriteCompleted(success: Boolean) {
        viewModelScope.launch {
            _events.emit(
                SettingsEvent.ShowMessage(
                    if (success) Res.string.backup_created_success else Res.string.backup_create_failed,
                ),
            )
        }
    }

    fun importBackup(rawJson: String) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            backupRepository
                .restoreFromBackupJson(rawJson)
                .onSuccess {
                    _events.emit(SettingsEvent.BackupRestored)
                    _events.emit(SettingsEvent.ShowMessage(Res.string.backup_restored_success))
                }.onFailure {
                    _events.emit(SettingsEvent.ShowMessage(Res.string.backup_restore_failed))
                }
            _isBackupBusy.value = false
        }
    }

    fun onBackupReadFailed() {
        viewModelScope.launch {
            _events.emit(SettingsEvent.ShowMessage(Res.string.backup_restore_failed))
        }
    }
}
