package com.github.livingwithhippos.nullseek.ui.downloads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.livingwithhippos.nullseek.core.data.download.DownloadItem
import com.github.livingwithhippos.nullseek.core.data.download.DownloadManager
import com.github.livingwithhippos.nullseek.data.repository.DownloadSort
import com.github.livingwithhippos.nullseek.data.repository.DownloadSortOption
import com.github.livingwithhippos.nullseek.data.repository.PreferencesRepository
import java.io.File
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class DownloadsViewModel(
    private val manager: DownloadManager,
    private val preferences: PreferencesRepository,
) : ViewModel() {
    val sort: StateFlow<DownloadSort> =
        preferences.downloadsSort.stateIn(viewModelScope, SharingStarted.Eagerly, DownloadSort())

    fun setSortOption(option: DownloadSortOption) = launch { preferences.setDownloadsSortOption(option) }

    fun setSortAscending(ascending: Boolean) = launch { preferences.setDownloadsSortAscending(ascending) }

    val searchTitlesOnly: StateFlow<Boolean> =
        preferences.downloadsSearchTitlesOnly.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setSearchTitlesOnly(enabled: Boolean) = launch { preferences.setDownloadsSearchTitlesOnly(enabled) }

    val downloads: StateFlow<List<DownloadItem>> =
        manager.downloads.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun pause(id: Long) = launch { manager.pause(id) }

    fun resume(id: Long) = launch { manager.resume(id) }

    fun retry(id: Long) = launch { manager.retry(id) }

    fun cancel(id: Long) = launch { manager.cancel(id) }

    fun remove(
        id: Long,
        deleteFile: Boolean,
    ) = launch { manager.remove(id, deleteFile) }

    fun changeDestination(
        id: Long,
        target: File,
    ) = launch { manager.changeDestination(id, target.parent, target.name) }

    fun pauseAll() = launch { manager.pauseAll() }

    fun resumeAll() = launch { manager.resumeAll() }

    fun clearFinished() = launch { manager.clearFinished() }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
