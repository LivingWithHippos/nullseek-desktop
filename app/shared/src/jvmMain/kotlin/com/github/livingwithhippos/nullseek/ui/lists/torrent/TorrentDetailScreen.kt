package com.github.livingwithhippos.nullseek.ui.lists.torrent

import com.github.livingwithhippos.nullseek.platform.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.livingwithhippos.nullseek.core.domain.DebridCapabilities
import com.github.livingwithhippos.nullseek.core.domain.DebridTorrent
import com.github.livingwithhippos.nullseek.core.domain.TorrentFullInfo
import com.github.livingwithhippos.nullseek.core.domain.needsFileSelection
import com.github.livingwithhippos.nullseek.core.utils.convertToSize
import com.github.livingwithhippos.nullseek.core.utils.formatSpeed
import com.github.livingwithhippos.nullseek.core.utils.mockTorrents
import com.github.livingwithhippos.nullseek.data.model.ExternalService
import com.github.livingwithhippos.nullseek.data.repository.DownloadZipMode
import com.github.livingwithhippos.nullseek.resources.*
import com.github.livingwithhippos.nullseek.ui.lists.UnlockedFile
import com.github.livingwithhippos.nullseek.ui.lists.detail.DeleteConfirmDialog
import com.github.livingwithhippos.nullseek.ui.lists.detail.DetailActions
import com.github.livingwithhippos.nullseek.ui.lists.detail.DetailFilesCard
import com.github.livingwithhippos.nullseek.ui.lists.detail.DetailLayout
import com.github.livingwithhippos.nullseek.ui.lists.detail.DetailMenuItem
import com.github.livingwithhippos.nullseek.ui.lists.detail.DetailScaffold
import com.github.livingwithhippos.nullseek.ui.lists.detail.GetLinksCard
import com.github.livingwithhippos.nullseek.ui.lists.detail.LinksCard
import com.github.livingwithhippos.nullseek.ui.lists.detail.deleteMenuItem
import com.github.livingwithhippos.nullseek.ui.lists.detail.rememberPlayLink
import com.github.livingwithhippos.nullseek.ui.lists.detail.showPlaylistSaved
import com.github.livingwithhippos.nullseek.ui.theme.NullSeekTheme
import com.github.livingwithhippos.nullseek.ui.theme.OutlinedButton
import com.github.livingwithhippos.nullseek.ui.theme.TextButton
import com.github.livingwithhippos.nullseek.ui.utils.AlertDialog
import com.github.livingwithhippos.nullseek.ui.utils.DetailOverviewCard
import com.github.livingwithhippos.nullseek.ui.utils.DownloadZipModal
import com.github.livingwithhippos.nullseek.ui.utils.FileSelectionCard
import com.github.livingwithhippos.nullseek.ui.utils.FileSelectionDialog
import com.github.livingwithhippos.nullseek.ui.utils.NullContentType
import com.github.livingwithhippos.nullseek.ui.utils.NullNavigationType
import com.github.livingwithhippos.nullseek.ui.utils.OverviewInfo
import java.util.Locale
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TorrentDetailScreen(
    modifier: Modifier = Modifier,
    contentType: NullContentType,
    navigationType: NullNavigationType,
    item: DebridTorrent,
    closeDetails: () -> Unit,
    // shows another torrent in this pane, e.g. the one added again with other files
    onOpenTorrent: (DebridTorrent) -> Unit = {},
    viewModel: TorrentDetailViewModel = koinViewModel(),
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
    val currentItem = uiState.torrent ?: item
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                // don't wait for the snackbar, or Deleted would be handled only after it hides
                is TorrentDetailEvent.ShowMessage -> launch { snackbarHostState.showSnackbar(event.message) }
                is TorrentDetailEvent.PlaylistSaved -> launch { snackbarHostState.showPlaylistSaved(event.message, event.file) }
                TorrentDetailEvent.Deleted -> closeDetails()
                is TorrentDetailEvent.OpenTorrent -> onOpenTorrent(event.torrent)
            }
        }
    }

    DetailScaffold(
        title = currentItem.name,
        onBack = closeDetails,
        snackbarHostState = snackbarHostState,
        isDeleting = uiState.isDeleting,
        modifier = modifier,
        actions = {
            TorrentActions(
                item = currentItem,
                uiState = uiState,
                capabilities = capabilities,
                onRefresh = { viewModel.refreshTorrent() },
                onExport = { viewModel.showExportDialog(true) },
                onToggleFullInfo = { viewModel.loadFullInfo() },
                onRequeue = { viewModel.startRequeue() },
                onDelete = { viewModel.showDeleteConfirmDialog(true) },
            )
        },
    ) {
        TorrentDetailContent(
            modifier = Modifier.fillMaxSize(),
            item = currentItem,
            uiState = uiState,
            capabilities = capabilities,
            defaultPlayer = defaultPlayer,
            mediaPlayers = mediaPlayers,
            filterFilesFullPath = filterFilesFullPath,
            downloadZipMode = downloadZipMode,
            onPlayMedia = { service, url, setAsDefault -> viewModel.playOnMedia(service, url, setAsDefault) },
            onSelectFiles = { viewModel.selectFiles(it) },
            onGetWholeLink = { viewModel.startDownload() },
            onGetAllFiles = { viewModel.unlockAllFiles() },
            onGetAllMedia = { viewModel.unlockAllMedia() },
            onGetDirectLink = { fileId, fileName -> viewModel.downloadDirect(fileId, fileName) },
            onGetFileLink = { fileId, fileName -> viewModel.startDownload(fileId, fileName) },
            onGetFileLinks = { viewModel.unlockFiles(it) },
            onClearLinks = { viewModel.clearUnlockedFiles() },
            onRemoveLink = { viewModel.removeLink(it) },
            onFocusedLinkShown = { viewModel.consumeFocusedLink() },
            onCopyLinks = { viewModel.copyUnlockedLinks() },
            onSavePlaylist = { viewModel.savePlaylist() },
            onConfirmRequeue = { viewModel.confirmRequeue(it) },
            onCancelRequeue = { viewModel.cancelRequeue() },
            onConfirmDownloadModal = { mode, rememberChoice -> viewModel.confirmDownloadModal(mode, rememberChoice) },
            onDismissDownloadModal = { viewModel.dismissDownloadModal() },
            onShowExportDialog = { viewModel.showExportDialog(it) },
            onExportMagnet = { viewModel.exportMagnet() },
            onExportTorrentFile = { viewModel.exportTorrentFile() },
            onToggleFullInfo = { viewModel.loadFullInfo() },
            onShowDeleteDialog = { viewModel.showDeleteConfirmDialog(it) },
            onConfirmDelete = { viewModel.deleteTorrent() },
        )
    }
}

/** Refresh and the ⋮ menu with the actions on the whole torrent. */
@Composable
private fun RowScope.TorrentActions(
    item: DebridTorrent,
    uiState: TorrentDetailUiState,
    capabilities: DebridCapabilities,
    onRefresh: () -> Unit,
    onExport: () -> Unit,
    onToggleFullInfo: () -> Unit,
    onRequeue: () -> Unit,
    onDelete: () -> Unit,
) {
    // nothing to refresh once the item is cached or fully downloaded
    val isRefreshable = !(item.cached || item.downloadFinished || item.progress >= 1.0)
    val idle = !uiState.isDeleting
    val items =
        buildList {
            if (!item.cached && capabilities.exportTorrent) {
                add(DetailMenuItem(Res.string.action_export, Res.drawable.ic_magnet, onExport, idle && !uiState.isExporting))
            }
            if (!item.cached && capabilities.fullTorrentInfo) {
                val label =
                    when {
                        uiState.fullInfo == null -> Res.string.action_full_info
                        uiState.isFullInfoExpanded -> Res.string.hide_full_info
                        else -> Res.string.show_full_info
                    }
                add(DetailMenuItem(label, Res.drawable.ic_info, onToggleFullInfo, idle && !uiState.isLoadingFullInfo))
            }
            // Real-Debrid can't change the files of a torrent, it is added again instead
            if (capabilities.reselectFiles && !item.needsFileSelection) {
                add(DetailMenuItem(Res.string.requeue_choose_files, Res.drawable.ic_edit, onRequeue, idle && uiState.requeue == null))
            }
            add(deleteMenuItem(enabled = idle, onClick = onDelete))
        }
    DetailActions(
        items = items,
        onRefresh = onRefresh.takeIf { isRefreshable && idle },
        isRefreshing = uiState.isRefreshing,
        busy = uiState.isExporting || uiState.isLoadingFullInfo || uiState.requeue != null,
    )
}

/** The torrent on the left (overview, ways to get links, files) and its links on the right. */
@Composable
private fun TorrentDetailContent(
    item: DebridTorrent,
    uiState: TorrentDetailUiState,
    modifier: Modifier = Modifier,
    capabilities: DebridCapabilities = DebridCapabilities.Torbox,
    defaultPlayer: ExternalService? = null,
    mediaPlayers: List<ExternalService> = emptyList(),
    filterFilesFullPath: Boolean = false,
    downloadZipMode: DownloadZipMode = DownloadZipMode.ASK,
    onPlayMedia: (ExternalService, String, Boolean) -> Unit = { _, _, _ -> },
    onSelectFiles: (Set<Int>) -> Unit = {},
    onGetWholeLink: () -> Unit = {},
    onGetAllFiles: () -> Unit = {},
    onGetAllMedia: () -> Unit = {},
    onGetDirectLink: (Int, String) -> Unit = { _, _ -> },
    onGetFileLink: (Int, String) -> Unit = { _, _ -> },
    onGetFileLinks: (Set<Int>) -> Unit = {},
    onClearLinks: () -> Unit = {},
    onRemoveLink: (String) -> Unit = {},
    onFocusedLinkShown: () -> Unit = {},
    onCopyLinks: () -> Unit = {},
    onSavePlaylist: () -> Unit = {},
    onConfirmRequeue: (Set<Int>) -> Unit = {},
    onCancelRequeue: () -> Unit = {},
    onConfirmDownloadModal: (DownloadZipMode, Boolean) -> Unit = { _, _ -> },
    onDismissDownloadModal: () -> Unit = {},
    onShowExportDialog: (Boolean) -> Unit = {},
    onExportMagnet: () -> Unit = {},
    onExportTorrentFile: () -> Unit = {},
    onToggleFullInfo: () -> Unit = {},
    onShowDeleteDialog: (Boolean) -> Unit = {},
    onConfirmDelete: () -> Unit = {},
) {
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
            DetailOverviewCard(info = item.toOverviewInfo())

            // hidden once cached and complete
            val isCachedAndComplete = item.cached && (item.progress >= 1.0 || item.downloadFinished)
            if (!isCachedAndComplete) {
                TorrentTransferProgressCard(item = item)
            }

            // Real-Debrid waits for the files to be picked before downloading
            if (item.needsFileSelection && item.files.isNotEmpty()) {
                FileSelectionCard(
                    files = item.files,
                    isSelecting = uiState.isSelectingFiles,
                    onConfirm = onSelectFiles,
                )
            }

            if (!item.needsFileSelection) {
                val selectedFiles = remember(item.files) { item.files.filter { it.selected } }
                GetLinksCard(
                    files = selectedFiles,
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
                    notCachedText = Res.string.download_not_cached_warning,
                    // without zips a whole download works only with a single link, otherwise each file gets its own
                    wholeAsLinks = !capabilities.zipDownloads && selectedFiles.size > 1 && item.hosterLinks.size != 1,
                    onGetAllFiles = onGetAllFiles,
                )
            }

            // swarm and trackers, opened from the menu
            uiState.fullInfo?.let { fullInfo ->
                TorrentFullInfoCard(
                    fullInfo = fullInfo,
                    isExpanded = uiState.isFullInfoExpanded,
                    onToggleExpand = onToggleFullInfo,
                )
            }

            // every file, the ones not picked on Real-Debrid are marked as such
            if (item.files.isNotEmpty() && !item.needsFileSelection) {
                val perFile = item.cached && capabilities.perFileLinks
                DetailFilesCard(
                    files = item.files,
                    // on Real-Debrid the files come together, the list is read-only
                    canGetLinks = perFile,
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
                    onGetLinks = onGetFileLinks.takeIf { perFile },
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

    (uiState.requeue as? RequeueState.Picking)?.let { picking ->
        FileSelectionDialog(
            name = picking.newTorrent.name,
            files = picking.newTorrent.files,
            remaining = 0,
            onConfirm = onConfirmRequeue,
            onLater = onCancelRequeue,
            onSelectAllRemaining = {},
            onDelete = {},
            initialSelected = picking.preselected,
            showDelete = false,
        )
    }

    uiState.pendingDownload?.let { pending ->
        DownloadZipModal(
            itemName = pending.fileName ?: item.name,
            alwaysZipped = pending.fileId == null && item.files.size > 1,
            onDismiss = onDismissDownloadModal,
            onConfirm = onConfirmDownloadModal,
        )
    }

    if (uiState.showExportDialog) {
        TorrentExportDialog(
            onDismiss = { onShowExportDialog(false) },
            onExportMagnet = onExportMagnet,
            onExportTorrentFile = onExportTorrentFile,
        )
    }

    if (uiState.showDeleteConfirmDialog) {
        DeleteConfirmDialog(
            title = Res.string.delete_torrent_confirm_title,
            message = Res.string.delete_torrent_confirm_message,
            onDismiss = { onShowDeleteDialog(false) },
            onConfirm = onConfirmDelete,
        )
    }
}

private fun DebridTorrent.toOverviewInfo() =
    OverviewInfo(
        titleRes = Res.string.torrent_overview,
        name = name,
        sizeBytes = size,
        downloadState = downloadState,
        active = active,
        cached = cached,
        createdAt = createdAt,
        expiresAt = expiresAt,
        link = magnet?.takeIf { it.isNotBlank() } ?: "magnet:?xt=urn:btih:$hash",
        linkLabelRes = Res.string.magnet_link,
        copyLinkDescriptionRes = Res.string.copy_magnet,
        showLinkText = false,
        itemId = id,
    )

@Composable
private fun TorrentTransferProgressCard(
    item: DebridTorrent,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.torrent_transfer_progress),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )

            // Progress bar with percentage
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.progress),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "${(item.progress * 100).toInt()}%",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            LinearWavyProgressIndicator(
                progress = { item.progress.toFloat().coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.download_speed),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = formatSpeed(item.downloadSpeed),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.upload_speed),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = formatSpeed(item.uploadSpeed ?: 0),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.torrent_seeds_peers),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(Res.string.seeds_peers_count, item.seeds ?: 0, item.peers ?: 0),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.ratio),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = item.ratio?.let { String.format(Locale.US, "%.2f", it) } ?: "—",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.eta),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = if (item.downloadFinished || item.progress >= 1.0) {
                        stringResource(Res.string.finished)
                    } else if ((item.eta ?: 0) > 0) {
                        stringResource(Res.string.eta_seconds, item.eta ?: 0)
                    } else {
                        "—"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun TorrentFullInfoCard(
    fullInfo: TorrentFullInfo,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_info),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(Res.string.full_info_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }

                IconButton(onClick = onToggleExpand) {
                    Icon(
                        painter = painterResource(if (isExpanded) {
                                Res.drawable.ic_arrow_drop_up
                            } else {
                                Res.drawable.ic_arrow_drop_down
                            },
                        ),
                        contentDescription = if (isExpanded) stringResource(Res.string.collapse) else stringResource(Res.string.expand),
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(Res.string.swarm_seeds),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "${fullInfo.seeds}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(Res.string.swarm_peers),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "${fullInfo.peers}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    if (fullInfo.trackers.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Text(
                            text = "${stringResource(Res.string.trackers_label)} (${fullInfo.trackers.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )

                        fullInfo.trackers.forEach { tracker ->
                            Text(
                                text = tracker,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TorrentExportDialog(
    onDismiss: () -> Unit,
    onExportMagnet: () -> Unit,
    onExportTorrentFile: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(Res.string.export_dialog_title))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onExportMagnet() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_magnet),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(Res.string.export_as_magnet))
                }

                OutlinedButton(
                    onClick = { onExportTorrentFile() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_download),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(Res.string.export_as_file))
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.action_cancel))
            }
        },
    )
}

@Preview
@Composable
fun TorrentDetailScreenPreview() {
    NullSeekTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            val torrent = mockTorrents.first()
            TorrentDetailContent(
                item = torrent,
                uiState =
                    TorrentDetailUiState(
                        torrent = torrent,
                        unlockedFiles =
                            listOf(
                                UnlockedFile(
                                    name = "${torrent.name}.zip",
                                    size = torrent.size,
                                    url = "https://example.com/zip",
                                    streamingPageUrl = null,
                                    fileType = null,
                                    wholeItem = true,
                                    isZipped = true,
                                ),
                                UnlockedFile(
                                    name = "sample.mkv",
                                    size = null,
                                    url = "",
                                    streamingPageUrl = null,
                                    fileType = null,
                                    fileId = 1,
                                    error = "The provider is busy",
                                ),
                            ),
                    ),
            )
        }
    }
}
