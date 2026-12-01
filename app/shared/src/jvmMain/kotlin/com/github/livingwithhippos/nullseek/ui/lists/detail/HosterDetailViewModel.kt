package com.github.livingwithhippos.nullseek.ui.lists.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.livingwithhippos.nullseek.core.domain.DebridCapabilities
import com.github.livingwithhippos.nullseek.core.domain.DebridDownload
import com.github.livingwithhippos.nullseek.core.domain.DebridLink
import com.github.livingwithhippos.nullseek.core.domain.DebridResult
import com.github.livingwithhippos.nullseek.core.domain.DebridService
import com.github.livingwithhippos.nullseek.core.domain.DebridServiceProvider
import com.github.livingwithhippos.nullseek.core.domain.ItemKind
import com.github.livingwithhippos.nullseek.core.domain.describe
import com.github.livingwithhippos.nullseek.data.model.ExternalService
import com.github.livingwithhippos.nullseek.data.model.ExternalServiceCategory
import com.github.livingwithhippos.nullseek.data.repository.DownloadZipMode
import com.github.livingwithhippos.nullseek.data.repository.ExternalServicesRepository
import com.github.livingwithhippos.nullseek.data.repository.PreferencesRepository
import com.github.livingwithhippos.nullseek.platform.text
import com.github.livingwithhippos.nullseek.resources.Res
import com.github.livingwithhippos.nullseek.resources.playlist_save_failed
import com.github.livingwithhippos.nullseek.resources.playlist_saved
import com.github.livingwithhippos.nullseek.ui.lists.UnlockedFile
import com.github.livingwithhippos.nullseek.ui.lists.buildM3u8Playlist
import com.github.livingwithhippos.nullseek.ui.lists.downloadOrigin
import com.github.livingwithhippos.nullseek.ui.lists.mediaFiles
import com.github.livingwithhippos.nullseek.ui.lists.notUnlockedIn
import com.github.livingwithhippos.nullseek.ui.lists.playlistEntries
import com.github.livingwithhippos.nullseek.ui.lists.playlistFileName
import com.github.livingwithhippos.nullseek.ui.lists.unlockOneByOne
import com.github.livingwithhippos.nullseek.ui.lists.unlockSummary
import com.github.livingwithhippos.nullseek.ui.lists.withLink
import com.github.livingwithhippos.nullseek.utils.detectFileTypeCategory
import com.github.livingwithhippos.nullseek.utils.isStreamableOrSubtitle
import com.github.livingwithhippos.nullseek.utils.saveFileToPublicDownloads
import com.github.livingwithhippos.nullseek.utils.setClipboardText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface HosterDetailEvent {
    data class ShowMessage(
        val message: String,
    ) : HosterDetailEvent

    /** a playlist was saved in [file] */
    data class PlaylistSaved(
        val message: String,
        val file: java.io.File?,
    ) : HosterDetailEvent

    data object Deleted : HosterDetailEvent
}

data class HosterDetailUiState(
    val item: DebridDownload? = null,
    /** the account the item belongs to, results for other accounts are dropped */
    val accountId: Long? = null,
    val isRefreshing: Boolean = false,
    /** a link for the whole download or one file is being requested */
    val isDownloading: Boolean = false,
    val isDeleting: Boolean = false,
    val showDeleteConfirmDialog: Boolean = false,
    val pendingDownload: PendingDownload? = null,
    /** every link got for this item: the whole download, single files and batch unlocks */
    val unlockedFiles: List<UnlockedFile> = emptyList(),
    /** key of the link just added, opened and scrolled to by the links card */
    val focusedLink: String? = null,
    /** done and total files while unlocking, null when idle */
    val unlockProgress: Pair<Int, Int>? = null,
)

/**
 * The details of a web (hoster) or usenet download. The two kinds work the same way and differ
 * only in the service calls, given by the subclasses.
 */
abstract class HosterDetailViewModel(
    val kind: ItemKind,
    private val debridProvider: DebridServiceProvider,
    private val preferencesRepository: PreferencesRepository,
    private val externalServicesRepository: ExternalServicesRepository,
) : ViewModel() {
    protected abstract suspend fun DebridService.fetch(id: String): DebridResult<DebridDownload>

    protected abstract suspend fun DebridService.link(
        item: DebridDownload,
        fileId: Int?,
        zip: Boolean,
    ): DebridResult<DebridLink>

    protected abstract suspend fun DebridService.delete(id: String): DebridResult<Unit>

    private val _uiState = MutableStateFlow(HosterDetailUiState())
    val uiState = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<HosterDetailEvent>()
    val events = _events.asSharedFlow()

    private val service get() = debridProvider.current

    private val noun = if (kind == ItemKind.USENET) "usenet download" else "web download"

    val capabilities: StateFlow<DebridCapabilities> =
        debridProvider.active
            .map { it?.capabilities ?: debridProvider.capabilities }
            .stateIn(viewModelScope, SharingStarted.Eagerly, debridProvider.capabilities)

    private fun isCurrentAccount(accountId: Long?): Boolean = accountId == debridProvider.active.value?.provider?.id

    val defaultMediaPlayer: StateFlow<ExternalService?> =
        externalServicesRepository.defaultMediaPlayer.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null,
        )

    val mediaPlayerServices: StateFlow<List<ExternalService>> =
        externalServicesRepository.mediaPlayerServices.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    // used to label the whole download button when the result will be a zip
    val downloadZipMode: StateFlow<DownloadZipMode> =
        preferencesRepository.downloadZipMode.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DownloadZipMode.ASK,
        )

    val filterFilesFullPath: StateFlow<Boolean> =
        preferencesRepository.filterFilesFullPath.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false,
        )

    private suspend fun message(text: String) = _events.emit(HosterDetailEvent.ShowMessage(text))

    fun playOnMedia(
        service: ExternalService,
        url: String,
        setAsDefault: Boolean = false,
    ) {
        viewModelScope.launch {
            if (setAsDefault) {
                externalServicesRepository.setDefault(service.id, ExternalServiceCategory.MEDIA_PLAYER)
            }
            message("Sending to ${service.name}…")
            externalServicesRepository.playMedia(service, url).fold(
                onSuccess = { message("Playing on ${service.name}") },
                onFailure = { error -> message("Failed to play on ${service.name}: ${error.message}") },
            )
        }
    }

    fun init(item: DebridDownload) {
        if (_uiState.value.item?.id != item.id) {
            _uiState.value = HosterDetailUiState(item = item, accountId = debridProvider.active.value?.provider?.id)
        }
    }

    fun refresh() {
        val current = _uiState.value.item ?: return
        val accountId = _uiState.value.accountId
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRefreshing = true)
            val response = service.fetch(current.id)
            if (!isCurrentAccount(accountId)) return@launch
            if (response is DebridResult.Ok) {
                _uiState.value = _uiState.value.copy(item = response.value, isRefreshing = false)
                message("${noun.replaceFirstChar { it.uppercase() }} info refreshed")
            } else {
                _uiState.value = _uiState.value.copy(isRefreshing = false)
                message("Failed to refresh the $noun info")
            }
        }
    }

    /** Gets a link for [fileId], or for the whole download when null, following the zip setting. */
    fun startDownload(
        fileId: Int? = null,
        fileName: String? = null,
    ) {
        val item = _uiState.value.item ?: return
        if (!item.cached) {
            viewModelScope.launch { message("Links are only available for cached ${noun}s") }
            return
        }
        viewModelScope.launch {
            if (!service.capabilities.zipDownloads) {
                requestDownloadLink(fileId = fileId, fileName = fileName, zipLink = false)
                return@launch
            }
            when (val mode = preferencesRepository.getDownloadZipMode()) {
                DownloadZipMode.ASK ->
                    _uiState.value = _uiState.value.copy(pendingDownload = PendingDownload(fileId = fileId, fileName = fileName))
                else -> requestDownloadLink(fileId, fileName, resolveZipLink(mode, fileId, fileName))
            }
        }
    }

    fun confirmDownloadModal(
        mode: DownloadZipMode,
        rememberChoice: Boolean,
    ) {
        val pending = _uiState.value.pendingDownload ?: return
        _uiState.value = _uiState.value.copy(pendingDownload = null)
        viewModelScope.launch {
            if (rememberChoice) preferencesRepository.setDownloadZipMode(mode)
            requestDownloadLink(pending.fileId, pending.fileName, resolveZipLink(mode, pending.fileId, pending.fileName))
        }
    }

    fun dismissDownloadModal() {
        _uiState.value = _uiState.value.copy(pendingDownload = null)
    }

    /**
     * ZIP_NON_MEDIA keeps video, audio and subtitles uncompressed (streamable / external players).
     * Whole downloads with multiple files are always zipped, since only a zip can bundle them.
     */
    private fun resolveZipLink(
        mode: DownloadZipMode,
        fileId: Int?,
        fileName: String?,
    ): Boolean =
        when (mode) {
            DownloadZipMode.ASK, DownloadZipMode.ZIP -> true
            DownloadZipMode.UNCOMPRESSED -> false
            DownloadZipMode.ZIP_NON_MEDIA -> {
                val files = _uiState.value.item?.files.orEmpty()
                val target =
                    when {
                        fileId != null -> files.firstOrNull { it.id == fileId }
                        files.size == 1 -> files.first()
                        else -> null
                    }
                if (fileId == null && target == null) {
                    true
                } else {
                    !isStreamableOrSubtitle(target?.name ?: fileName.orEmpty(), target?.mimetype)
                }
            }
        }

    /** Gets an uncompressed link to one file, ignoring the zip setting, so it can be streamed. */
    fun downloadDirect(
        fileId: Int,
        fileName: String,
    ) {
        requestDownloadLink(fileId = fileId, fileName = fileName, zipLink = false)
    }

    private fun requestDownloadLink(
        fileId: Int?,
        fileName: String?,
        zipLink: Boolean,
    ) {
        val item = _uiState.value.item ?: return
        if (!item.cached) return
        val accountId = _uiState.value.accountId
        val zip = zipLink && service.capabilities.zipDownloads
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isDownloading = true)
            val response = service.link(item, fileId, zip)
            _uiState.value = _uiState.value.copy(isDownloading = false)
            if (!isCurrentAccount(accountId)) return@launch
            when (response) {
                is DebridResult.Ok -> {
                    val link = response.value
                    val files = item.files
                    val isZipped = zip || (fileId == null && files.size > 1 && service.capabilities.zipDownloads)
                    val target =
                        when {
                            fileId != null -> files.firstOrNull { it.id == fileId }
                            files.size == 1 -> files.first()
                            else -> null
                        }
                    val baseName = fileName ?: item.name
                    val entry =
                        UnlockedFile(
                            name = wholeLinkTitle(baseName, isZipped),
                            size = if (fileId == null) item.size else target?.size,
                            url = link.url,
                            streamingPageUrl = link.streamingPageUrl,
                            fileType = if (isZipped) null else detectFileTypeCategory(target?.name ?: baseName, target?.mimetype),
                            fileId = fileId,
                            origin = item.downloadOrigin(kind, accountId, fileId, zip),
                            wholeItem = fileId == null,
                            isZipped = isZipped,
                        )
                    _uiState.value =
                        _uiState.value.copy(unlockedFiles = _uiState.value.unlockedFiles.withLink(entry), focusedLink = entry.key)
                }
                is DebridResult.Err -> message(response.error.describe("Failed to get the link"))
            }
        }
    }

    /** Gets a direct link for every video and audio file, instead of a zip of the whole download. */
    fun unlockAllMedia() {
        val item = _uiState.value.item ?: return
        unlockFiles(item.files.mediaFiles().map { it.id }.toSet())
    }

    /** Gets a link for each of the chosen files, one at a time, adding them to the links list. */
    fun unlockFiles(fileIds: Set<Int>) {
        val item = _uiState.value.item ?: return
        if (!item.cached || fileIds.isEmpty() || _uiState.value.unlockProgress != null) return
        val accountId = _uiState.value.accountId
        val targets = item.files.filter { it.id in fileIds }.notUnlockedIn(_uiState.value.unlockedFiles)
        if (targets.isEmpty()) {
            viewModelScope.launch { message("These files already have a link") }
            return
        }
        viewModelScope.launch {
            val outcome =
                unlockOneByOne(
                    targets = targets,
                    existing = _uiState.value.unlockedFiles,
                    fetch = { file -> service.link(item, file.id, zip = false) },
                    onUpdate = { files, progress ->
                        _uiState.value = _uiState.value.copy(unlockedFiles = files, unlockProgress = progress)
                    },
                    isStillCurrent = { isCurrentAccount(accountId) && _uiState.value.item?.id == item.id },
                    origin = { file -> item.downloadOrigin(kind, accountId, file.id, zip = false) },
                )
            if (outcome == null) {
                _uiState.value = _uiState.value.copy(unlockProgress = null)
                return@launch
            }
            message(unlockSummary(outcome.unlocked, outcome.failures))
        }
    }

    fun clearUnlockedFiles() {
        if (_uiState.value.unlockProgress != null) return
        _uiState.value = _uiState.value.copy(unlockedFiles = emptyList(), focusedLink = null)
    }

    /** Drops one link from the list. */
    fun removeLink(key: String) {
        if (_uiState.value.unlockProgress != null) return
        _uiState.value = _uiState.value.copy(unlockedFiles = _uiState.value.unlockedFiles.filterNot { it.key == key })
    }

    /** The links card opened the new link. */
    fun consumeFocusedLink() {
        _uiState.value = _uiState.value.copy(focusedLink = null)
    }

    /** Saves an M3U8 playlist with the links in the Downloads folder. */
    fun savePlaylist() {
        val item = _uiState.value.item ?: return
        val files = _uiState.value.unlockedFiles
        if (files.playlistEntries().isEmpty()) return
        viewModelScope.launch {
            val sortByName = preferencesRepository.playlistSortByName.first()
            val attachSubtitles = preferencesRepository.playlistSubtitles.first()
            val playlist = buildM3u8Playlist(files, sortByName, attachSubtitles)
            val saved =
                withContext(Dispatchers.IO) {
                    saveFileToPublicDownloads(
                        fileName = playlistFileName(item.name),
                        bytes = playlist.toByteArray(Charsets.UTF_8),
                        extension = "m3u8",
                    )
                }
            _events.emit(
                if (saved != null) {
                    HosterDetailEvent.PlaylistSaved(message = Res.string.playlist_saved.text(), file = saved)
                } else {
                    HosterDetailEvent.ShowMessage(Res.string.playlist_save_failed.text())
                },
            )
        }
    }

    /** Copies every working link, one per line. */
    fun copyUnlockedLinks() {
        val links = _uiState.value.unlockedFiles.filter { !it.failed }.map { it.url }
        if (links.isEmpty()) return
        setClipboardText(links.joinToString("\n"))
        viewModelScope.launch { message("Copied ${links.size} links to the clipboard") }
    }

    fun showDeleteConfirmDialog(show: Boolean) {
        _uiState.value = _uiState.value.copy(showDeleteConfirmDialog = show)
    }

    fun deleteItem() {
        val item = _uiState.value.item ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isDeleting = true, showDeleteConfirmDialog = false)
            if (service.delete(item.id) is DebridResult.Ok) {
                message("${noun.replaceFirstChar { it.uppercase() }} deleted")
                _events.emit(HosterDetailEvent.Deleted)
            } else {
                _uiState.value = _uiState.value.copy(isDeleting = false)
                message("Failed to delete the $noun")
            }
        }
    }
}
