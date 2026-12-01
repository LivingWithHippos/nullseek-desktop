package com.github.livingwithhippos.nullseek.ui.downloads

import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.Checkbox
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import com.github.livingwithhippos.nullseek.ui.utils.ListScrollbar
import com.github.livingwithhippos.nullseek.ui.utils.mouseDragScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.saveable.rememberSaveable
import com.github.livingwithhippos.nullseek.data.repository.DownloadSort
import com.github.livingwithhippos.nullseek.data.repository.DownloadSortOption
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import com.github.livingwithhippos.nullseek.ui.theme.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.livingwithhippos.nullseek.core.data.database.model.DownloadStatus
import com.github.livingwithhippos.nullseek.core.data.download.DownloadItem
import com.github.livingwithhippos.nullseek.core.data.download.DownloadOrigin
import com.github.livingwithhippos.nullseek.utils.setClipboardText
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Link
import com.github.livingwithhippos.nullseek.platform.pickSaveFile
import com.github.livingwithhippos.nullseek.platform.showToast
import com.github.livingwithhippos.nullseek.resources.*
import com.github.livingwithhippos.nullseek.utils.openContainingFolder
import com.github.livingwithhippos.nullseek.utils.openSavedFile
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    modifier: Modifier = Modifier,
    // opens the debrid item a download comes from in Lists
    onOpenOrigin: (DownloadOrigin) -> Unit = {},
    viewModel: DownloadsViewModel = koinViewModel(),
) {
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val sort by viewModel.sort.collectAsStateWithLifecycle()
    val titlesOnly by viewModel.searchTitlesOnly.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    // the toolbar actions work on every download, the sections show the filtered and sorted ones
    val active = downloads.filter { it.status == DownloadStatus.RUNNING }
    val waiting = downloads.filter { it.status == DownloadStatus.QUEUED || it.status == DownloadStatus.PAUSED }
    val finished = downloads.filter { it.status.isFinished }
    val shown = remember(downloads, query, titlesOnly, sort) { sortDownloads(filterDownloads(downloads, query, titlesOnly), sort) }
    val saveAsTitle = stringResource(Res.string.download_save_as)
    val pickerScope = rememberCoroutineScope()
    val changeDestination: (DownloadItem) -> Unit = { item ->
        pickerScope.launch {
            pickSaveFile(saveAsTitle, item.entity.fileName)?.let { viewModel.changeDestination(item.id, it) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.downloads)) },
                actions = {
                    if (active.isNotEmpty() || waiting.any { it.status == DownloadStatus.QUEUED }) {
                        TextButton(onClick = viewModel::pauseAll) {
                            Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(stringResource(Res.string.downloads_pause_all))
                        }
                    }
                    if (waiting.any { it.status == DownloadStatus.PAUSED }) {
                        TextButton(onClick = viewModel::resumeAll) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(stringResource(Res.string.downloads_resume_all))
                        }
                    }
                    if (finished.isNotEmpty()) {
                        TextButton(onClick = viewModel::clearFinished) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(stringResource(Res.string.downloads_clear_finished))
                        }
                    }
                },
            )
        },
        modifier = modifier.fillMaxSize(),
    ) { innerPadding ->
        if (downloads.isEmpty()) {
            EmptyDownloads(Modifier.padding(innerPadding))
            return@Scaffold
        }
        val listState = rememberLazyListState()
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.widthIn(max = 1100.dp).fillMaxWidth().mouseDragScroll(listState),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "controls") {
                    DownloadControls(
                        query = query,
                        onQueryChange = { query = it },
                        titlesOnly = titlesOnly,
                        onTitlesOnlyChange = viewModel::setSearchTitlesOnly,
                        sort = sort,
                        onSortOption = viewModel::setSortOption,
                        onAscending = viewModel::setSortAscending,
                    )
                }
                if (shown.isEmpty()) {
                    item(key = "no-match") {
                        Text(
                            text = stringResource(Res.string.downloads_no_match, query.trim()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                section(Res.string.downloads_section_active, shown.filter { it.status == DownloadStatus.RUNNING }, viewModel, changeDestination, onOpenOrigin)
                section(
                    Res.string.downloads_section_waiting,
                    shown.filter { it.status == DownloadStatus.QUEUED || it.status == DownloadStatus.PAUSED },
                    viewModel,
                    changeDestination,
                    onOpenOrigin,
                )
                section(Res.string.downloads_section_finished, shown.filter { it.status.isFinished }, viewModel, changeDestination, onOpenOrigin)
            }
            ListScrollbar(state = listState, modifier = Modifier.align(Alignment.CenterEnd))
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.section(
    title: StringResource,
    items: List<DownloadItem>,
    viewModel: DownloadsViewModel,
    changeDestination: (DownloadItem) -> Unit,
    onOpenOrigin: (DownloadOrigin) -> Unit,
) {
    if (items.isEmpty()) return
    item(key = "header-${title.key}") {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
        )
    }
    items(items, key = { it.id }) { item ->
        DownloadRow(
            item = item,
            onPause = { viewModel.pause(item.id) },
            onResume = { viewModel.resume(item.id) },
            onRetry = { viewModel.retry(item.id) },
            onCancel = { viewModel.cancel(item.id) },
            onRemove = { deleteFile -> viewModel.remove(item.id, deleteFile) },
            onChangeDestination = { changeDestination(item) },
            onOpenOrigin = item.entity.origin?.takeIf { it.canOpen }?.let { origin -> { onOpenOrigin(origin) } },
        )
    }
}

@Composable
private fun EmptyDownloads(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.Default.Download,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        Text(stringResource(Res.string.downloads_empty_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(Res.string.downloads_empty_summary),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun DownloadRow(
    item: DownloadItem,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    onRemove: (deleteFile: Boolean) -> Unit,
    onChangeDestination: () -> Unit,
    onOpenOrigin: (() -> Unit)?,
) {
    val status = item.status
    val missingText = stringResource(Res.string.download_file_missing)
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.entity.fileName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = item.entity.directory,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = datesLine(item),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                when (status) {
                    DownloadStatus.RUNNING, DownloadStatus.QUEUED ->
                        RowAction(Icons.Default.Pause, Res.string.download_pause, onPause)
                    DownloadStatus.PAUSED ->
                        RowAction(Icons.Default.PlayArrow, Res.string.download_resume, onResume)
                    DownloadStatus.FAILED, DownloadStatus.CANCELLED ->
                        RowAction(Icons.Default.Refresh, Res.string.retry, onRetry)
                    DownloadStatus.COMPLETED -> {
                        RowAction(Icons.Default.OpenInNew, Res.string.download_open_file) {
                            if (!item.file.exists() || !openSavedFile(item.file)) showToast(missingText)
                        }
                        RowAction(Icons.Default.Folder, Res.string.download_open_folder) {
                            if (!openContainingFolder(item.file)) showToast(missingText)
                        }
                    }
                }
                if (!status.isFinished) {
                    RowAction(Icons.Default.Close, Res.string.download_cancel, onCancel)
                }
                OverflowMenu(item, onRemove, onChangeDestination, onOpenOrigin)
            }

            if (!status.isFinished || status == DownloadStatus.FAILED) {
                val progress = item.progress
                if (status == DownloadStatus.RUNNING && progress == null) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                } else if (status != DownloadStatus.FAILED || item.downloadedBytes > 0) {
                    LinearProgressIndicator(progress = { progress ?: 0f }, modifier = Modifier.fillMaxWidth())
                }
            }
            Text(
                text = detailLine(item),
                style = MaterialTheme.typography.bodySmall,
                color =
                    if (status == DownloadStatus.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun datesLine(item: DownloadItem): String {
    val added = stringResource(Res.string.download_added_on, formatTimestamp(item.entity.createdAt))
    val completed = item.entity.completedAt?.takeIf { item.status == DownloadStatus.COMPLETED }
    return if (completed == null) {
        added
    } else {
        added + " • " + stringResource(Res.string.download_completed_on, formatTimestamp(completed))
    }
}

/** The filter field and the sort menu above the list. */
@Composable
private fun DownloadControls(
    query: String,
    onQueryChange: (String) -> Unit,
    titlesOnly: Boolean,
    onTitlesOnlyChange: (Boolean) -> Unit,
    sort: DownloadSort,
    onSortOption: (DownloadSortOption) -> Unit,
    onAscending: (Boolean) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(Res.string.downloads_filter_hint)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon =
                    if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.clear_search))
                            }
                        }
                    } else {
                        null
                    },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            SortMenu(sort, onSortOption, onAscending)
        }
        Row(
            modifier =
                Modifier
                    .toggleable(value = titlesOnly, role = Role.Checkbox, onValueChange = onTitlesOnlyChange)
                    .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // the row handles the click, so the label toggles it too
            Checkbox(checked = titlesOnly, onCheckedChange = null)
            Text(text = stringResource(Res.string.downloads_search_titles_only), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun SortMenu(
    sort: DownloadSort,
    onSortOption: (DownloadSortOption) -> Unit,
    onAscending: (Boolean) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) {
            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(6.dp))
            Text(stringResource(Res.string.downloads_sort_label, stringResource(sort.option.label())))
            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DownloadSortOption.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(option.label())) },
                    leadingIcon = { RadioButton(selected = sort.option == option, onClick = null) },
                    onClick = {
                        expanded = false
                        onSortOption(option)
                    },
                )
            }
            HorizontalDivider()
            listOf(true to Res.string.search_order_ascending, false to Res.string.search_order_descending).forEach { (ascending, label) ->
                DropdownMenuItem(
                    text = { Text(stringResource(label)) },
                    leadingIcon = { RadioButton(selected = sort.ascending == ascending, onClick = null) },
                    onClick = {
                        expanded = false
                        onAscending(ascending)
                    },
                )
            }
        }
    }
}

private fun DownloadSortOption.label(): StringResource =
    when (this) {
        DownloadSortOption.ADDED -> Res.string.downloads_sort_added
        DownloadSortOption.COMPLETED -> Res.string.downloads_sort_completed
        DownloadSortOption.NAME -> Res.string.search_sort_name
        DownloadSortOption.SIZE -> Res.string.search_sort_size
        DownloadSortOption.PROGRESS -> Res.string.downloads_sort_progress
    }

@Composable
private fun detailLine(item: DownloadItem): String {
    val parts = mutableListOf<String>()
    val status = item.status
    val statusText =
        when {
            item.live?.retrying == true -> stringResource(Res.string.download_status_retrying)
            status == DownloadStatus.FAILED -> item.entity.error ?: stringResource(Res.string.download_status_failed)
            else -> stringResource(status.label())
        }
    parts += statusText
    val total = item.totalBytes
    if (status == DownloadStatus.COMPLETED) {
        total?.let { parts += formatBytes(it) }
    } else if (item.downloadedBytes > 0 || total != null) {
        parts +=
            if (total != null) {
                stringResource(Res.string.download_progress, formatBytes(item.downloadedBytes), formatBytes(total))
            } else {
                formatBytes(item.downloadedBytes)
            }
    }
    if (status == DownloadStatus.RUNNING && item.bytesPerSecond > 0) {
        parts += stringResource(Res.string.download_speed_value, formatBytes(item.bytesPerSecond))
        item.etaSeconds?.let { parts += stringResource(Res.string.download_eta, formatEta(it)) }
    }
    return parts.joinToString(" • ")
}

private fun DownloadStatus.label(): StringResource =
    when (this) {
        DownloadStatus.QUEUED -> Res.string.download_status_queued
        DownloadStatus.RUNNING -> Res.string.download_status_running
        DownloadStatus.PAUSED -> Res.string.download_status_paused
        DownloadStatus.COMPLETED -> Res.string.download_status_completed
        DownloadStatus.FAILED -> Res.string.download_status_failed
        DownloadStatus.CANCELLED -> Res.string.download_status_cancelled
    }

@Composable
private fun RowAction(
    icon: ImageVector,
    label: StringResource,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Icon(icon, contentDescription = stringResource(label))
    }
}

@Composable
private fun OverflowMenu(
    item: DownloadItem,
    onRemove: (deleteFile: Boolean) -> Unit,
    onChangeDestination: () -> Unit,
    onOpenOrigin: (() -> Unit)?,
) {
    var expanded by remember { mutableStateOf(false) }
    val linkCopied = stringResource(Res.string.search_detail_link_copied)
    val sourceLink = item.entity.origin?.sourceLink

    fun copy(text: String) {
        expanded = false
        setClipboardText(text)
        showToast(linkCopied)
    }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = stringResource(Res.string.download_more_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (onOpenOrigin != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.download_open_item)) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                    onClick = {
                        expanded = false
                        onOpenOrigin()
                    },
                )
            }
            if (sourceLink != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.download_copy_source)) },
                    leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                    onClick = { copy(sourceLink) },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.download_copy_link)) },
                leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                onClick = { copy(item.entity.url) },
            )
            if (item.canChangeDestination) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.download_change_destination)) },
                    leadingIcon = { Icon(Icons.Default.DriveFileMove, contentDescription = null) },
                    onClick = {
                        expanded = false
                        onChangeDestination()
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.download_remove)) },
                leadingIcon = { Icon(Icons.Default.Close, contentDescription = null) },
                onClick = {
                    expanded = false
                    onRemove(false)
                },
            )
            if (item.status == DownloadStatus.COMPLETED) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.download_remove_and_delete)) },
                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                    onClick = {
                        expanded = false
                        onRemove(true)
                    },
                )
            }
        }
    }
}
