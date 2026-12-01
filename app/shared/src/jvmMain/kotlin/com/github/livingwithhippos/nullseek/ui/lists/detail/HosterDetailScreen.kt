package com.github.livingwithhippos.nullseek.ui.lists.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.livingwithhippos.nullseek.core.domain.DebridCapabilities
import com.github.livingwithhippos.nullseek.core.domain.DebridDownload
import com.github.livingwithhippos.nullseek.core.domain.ItemKind
import com.github.livingwithhippos.nullseek.core.utils.formatSpeed
import com.github.livingwithhippos.nullseek.core.utils.mockWebDownload
import com.github.livingwithhippos.nullseek.data.model.ExternalService
import com.github.livingwithhippos.nullseek.data.repository.DownloadZipMode
import com.github.livingwithhippos.nullseek.resources.*
import com.github.livingwithhippos.nullseek.ui.theme.NullSeekTheme
import com.github.livingwithhippos.nullseek.ui.utils.DetailOverviewCard
import com.github.livingwithhippos.nullseek.ui.utils.DownloadZipModal
import com.github.livingwithhippos.nullseek.ui.utils.OverviewInfo
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * The details of a web (hoster) or usenet download: the item on the left, its links on the right.
 * [WebDownloadDetailScreen] and [UsenetDetailScreen] pick the view model.
 */
@Composable
fun HosterDetailScreen(
    item: DebridDownload,
    closeDetails: () -> Unit,
    viewModel: HosterDetailViewModel,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(item.id) {
        viewModel.init(item)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val defaultPlayer by viewModel.defaultMediaPlayer.collectAsStateWithLifecycle()
    val mediaPlayers by viewModel.mediaPlayerServices.collectAsStateWithLifecycle()
    val filterFilesFullPath by viewModel.filterFilesFullPath.collectAsStateWithLifecycle()
    val downloadZipMode by viewModel.downloadZipMode.collectAsStateWithLifecycle()
    val capabilities by viewModel.capabilities.collectAsStateWithLifecycle()
    val currentItem = uiState.item ?: item
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                // don't wait for the snackbar, or Deleted would be handled only after it hides
                is HosterDetailEvent.ShowMessage -> launch { snackbarHostState.showSnackbar(event.message) }
                is HosterDetailEvent.PlaylistSaved -> launch { snackbarHostState.showPlaylistSaved(event.message, event.file) }
                HosterDetailEvent.Deleted -> closeDetails()
            }
        }
    }

    // nothing to refresh once the item is cached or fully downloaded
    val isRefreshable = !(currentItem.cached || currentItem.downloadFinished || currentItem.progress >= 1.0)
    DetailScaffold(
        title = currentItem.name,
        onBack = closeDetails,
        snackbarHostState = snackbarHostState,
        isDeleting = uiState.isDeleting,
        modifier = modifier,
        actions = {
            DetailActions(
                items = listOf(deleteMenuItem(enabled = !uiState.isDeleting) { viewModel.showDeleteConfirmDialog(true) }),
                onRefresh = { viewModel.refresh() }.takeIf { isRefreshable && !uiState.isDeleting },
                isRefreshing = uiState.isRefreshing,
            )
        },
    ) {
        HosterDetailContent(
            modifier = Modifier.fillMaxSize(),
            kind = viewModel.kind,
            item = currentItem,
            uiState = uiState,
            capabilities = capabilities,
            defaultPlayer = defaultPlayer,
            mediaPlayers = mediaPlayers,
            filterFilesFullPath = filterFilesFullPath,
            downloadZipMode = downloadZipMode,
            onPlayMedia = { service, url, setAsDefault -> viewModel.playOnMedia(service, url, setAsDefault) },
            onGetWholeLink = { viewModel.startDownload() },
            onGetAllMedia = { viewModel.unlockAllMedia() },
            onGetDirectLink = { fileId, fileName -> viewModel.downloadDirect(fileId, fileName) },
            onGetFileLink = { fileId, fileName -> viewModel.startDownload(fileId, fileName) },
            onGetFileLinks = { viewModel.unlockFiles(it) },
            onClearLinks = { viewModel.clearUnlockedFiles() },
            onRemoveLink = { viewModel.removeLink(it) },
            onFocusedLinkShown = { viewModel.consumeFocusedLink() },
            onCopyLinks = { viewModel.copyUnlockedLinks() },
            onSavePlaylist = { viewModel.savePlaylist() },
            onConfirmDownloadModal = { mode, rememberChoice -> viewModel.confirmDownloadModal(mode, rememberChoice) },
            onDismissDownloadModal = { viewModel.dismissDownloadModal() },
            onShowDeleteDialog = { viewModel.showDeleteConfirmDialog(it) },
            onConfirmDelete = { viewModel.deleteItem() },
        )
    }
}

@Composable
private fun HosterDetailContent(
    kind: ItemKind,
    item: DebridDownload,
    uiState: HosterDetailUiState,
    modifier: Modifier = Modifier,
    capabilities: DebridCapabilities = DebridCapabilities.Torbox,
    defaultPlayer: ExternalService? = null,
    mediaPlayers: List<ExternalService> = emptyList(),
    filterFilesFullPath: Boolean = false,
    downloadZipMode: DownloadZipMode = DownloadZipMode.ASK,
    onPlayMedia: (ExternalService, String, Boolean) -> Unit = { _, _, _ -> },
    onGetWholeLink: () -> Unit = {},
    onGetAllMedia: () -> Unit = {},
    onGetDirectLink: (Int, String) -> Unit = { _, _ -> },
    onGetFileLink: (Int, String) -> Unit = { _, _ -> },
    onGetFileLinks: (Set<Int>) -> Unit = {},
    onClearLinks: () -> Unit = {},
    onRemoveLink: (String) -> Unit = {},
    onFocusedLinkShown: () -> Unit = {},
    onCopyLinks: () -> Unit = {},
    onSavePlaylist: () -> Unit = {},
    onConfirmDownloadModal: (DownloadZipMode, Boolean) -> Unit = { _, _ -> },
    onDismissDownloadModal: () -> Unit = {},
    onShowDeleteDialog: (Boolean) -> Unit = {},
    onConfirmDelete: () -> Unit = {},
) {
    val usenet = kind == ItemKind.USENET
    val playLink = rememberPlayLink(defaultPlayer, mediaPlayers, onPlayMedia)
    // the Video filter lives here so the Get links card can turn it on
    var filterVideo by rememberSaveable { mutableStateOf(false) }
    var filterAudio by rememberSaveable { mutableStateOf(false) }
    var filterSubtitles by rememberSaveable { mutableStateOf(false) }
    val filesRequester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    val showVideos: () -> Unit = {
        filterVideo = true
        filterAudio = false
        filterSubtitles = false
        scope.launch { filesRequester.bringIntoView() }
    }

    DetailLayout(
        modifier = modifier,
        item = {
            DetailOverviewCard(info = item.toOverviewInfo(usenet))

            val isCompleted = item.progress >= 1.0 || item.downloadFinished
            if (!item.cached || !isCompleted) {
                HosterTransferProgressCard(item = item)
            }

            GetLinksCard(
                files = item.files,
                size = item.size,
                cached = item.cached,
                capabilities = capabilities,
                downloadZipMode = downloadZipMode,
                isGettingLink = uiState.isDownloading,
                unlockProgress = uiState.unlockProgress,
                onGetWholeLink = onGetWholeLink,
                onGetAllMedia = onGetAllMedia,
                onGetDirectLink = onGetDirectLink,
                onShowVideos = showVideos,
                enabled = !uiState.isDeleting,
                notCachedText = if (usenet) Res.string.usenet_not_cached_warning else Res.string.web_download_not_cached_warning,
            )

            if (item.files.isNotEmpty()) {
                DetailFilesCard(
                    files = item.files,
                    canGetLinks = item.cached,
                    filterVideo = filterVideo,
                    onFilterVideoChange = { filterVideo = it },
                    filterAudio = filterAudio,
                    onFilterAudioChange = { filterAudio = it },
                    filterSubtitles = filterSubtitles,
                    onFilterSubtitlesChange = { filterSubtitles = it },
                    modifier = Modifier.bringIntoViewRequester(filesRequester),
                    filterFilesFullPath = filterFilesFullPath,
                    onGetLink = onGetFileLink,
                    // pick several files to avoid a zip
                    onGetLinks = onGetFileLinks.takeIf { item.cached && capabilities.perFileLinks },
                    unlockProgress = uiState.unlockProgress,
                )
            }
        },
        links = {
            LinksCard(
                links = uiState.unlockedFiles,
                defaultPlayer = defaultPlayer,
                onPlay = playLink,
                onCopyAll = onCopyLinks,
                onSavePlaylist = onSavePlaylist,
                onClear = onClearLinks,
                onRemove = onRemoveLink,
                focusedLink = uiState.focusedLink,
                onFocusedLinkShown = onFocusedLinkShown,
                isUnlocking = uiState.unlockProgress != null,
                showTokenWarning = capabilities.linksContainToken,
            )
        },
    )

    uiState.pendingDownload?.let { pending ->
        DownloadZipModal(
            itemName = pending.fileName ?: item.name,
            alwaysZipped = pending.fileId == null && item.files.size > 1,
            onDismiss = onDismissDownloadModal,
            onConfirm = onConfirmDownloadModal,
        )
    }

    if (uiState.showDeleteConfirmDialog) {
        DeleteConfirmDialog(
            title = if (usenet) Res.string.delete_usenet_confirm_title else Res.string.delete_web_download_confirm_title,
            message = if (usenet) Res.string.delete_usenet_confirm_message else Res.string.delete_web_download_confirm_message,
            onDismiss = { onShowDeleteDialog(false) },
            onConfirm = onConfirmDelete,
        )
    }
}

private fun DebridDownload.toOverviewInfo(usenet: Boolean) =
    OverviewInfo(
        titleRes = if (usenet) Res.string.usenet_overview else Res.string.web_overview,
        name = name,
        sizeBytes = size,
        downloadState = downloadState,
        active = active,
        cached = cached,
        createdAt = createdAt,
        expiresAt = expiresAt,
        error = error,
        hash = hash,
        link = originalUrl.takeIf { it.isNotBlank() },
    )

@Composable
private fun HosterTransferProgressCard(
    item: DebridDownload,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.torrent_transfer_progress),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            ProgressRow(label = stringResource(Res.string.progress)) {
                Text(
                    text = "${(item.progress * 100).toInt()}%",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            LinearProgressIndicator(
                progress = { item.progress.toFloat().coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp),
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ProgressRow(label = stringResource(Res.string.download_speed)) {
                Text(
                    text = formatSpeed(item.downloadSpeed),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ProgressRow(label = stringResource(Res.string.eta)) {
                Text(
                    text =
                        when {
                            item.downloadFinished || item.progress >= 1.0 -> stringResource(Res.string.finished)
                            (item.eta ?: 0) > 0 -> stringResource(Res.string.eta_seconds, item.eta ?: 0)
                            else -> "—"
                        },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun ProgressRow(
    label: String,
    value: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        value()
    }
}

@Preview
@Composable
fun HosterDetailScreenPreview() {
    NullSeekTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            HosterDetailContent(
                kind = ItemKind.WEB,
                item = mockWebDownload,
                uiState = HosterDetailUiState(item = mockWebDownload),
            )
        }
    }
}
