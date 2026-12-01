package com.github.livingwithhippos.nullseek.ui.lists.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.livingwithhippos.nullseek.core.domain.DebridFile
import com.github.livingwithhippos.nullseek.core.utils.convertToSize
import com.github.livingwithhippos.nullseek.resources.*
import com.github.livingwithhippos.nullseek.ui.lists.selectionReport
import com.github.livingwithhippos.nullseek.ui.theme.FilledTonalButton
import com.github.livingwithhippos.nullseek.ui.theme.FilterChip
import com.github.livingwithhippos.nullseek.ui.theme.TextButton
import com.github.livingwithhippos.nullseek.ui.utils.FileTypeBadge
import com.github.livingwithhippos.nullseek.ui.utils.SelectionReportText
import com.github.livingwithhippos.nullseek.utils.FileTypeCategory
import com.github.livingwithhippos.nullseek.utils.detectFileTypeCategory
import com.github.livingwithhippos.nullseek.utils.isAudioFile
import com.github.livingwithhippos.nullseek.utils.isSubtitleFile
import com.github.livingwithhippos.nullseek.utils.isVideoFile
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private fun formatFileNameDisplay(fullName: String, shortName: String): String {
    val rawName = shortName.ifBlank { fullName.substringAfterLast('/') }
    return if (rawName.length > 90) "…${rawName.takeLast(85)}" else rawName
}

private fun formatFilePathDisplay(fullName: String, shortName: String): String {
    val normalized = fullName.replace('\\', '/').trim()
    val fileName = shortName.ifBlank { normalized.substringAfterLast('/') }
    val rawPath =
        if (fileName.isNotEmpty() && normalized.endsWith(fileName)) {
            normalized.removeSuffix(fileName).trimEnd('/')
        } else {
            normalized.substringBeforeLast('/', "")
        }
    return rawPath.ifBlank { "/" }
}

private fun DebridFile.isVideo(): Boolean = isVideoFile(name, mimetype)

private fun DebridFile.isAudio(): Boolean = isAudioFile(name, mimetype)

private fun DebridFile.isSubtitle(): Boolean = isSubtitleFile(name)

// how many file rows are drawn at a time
private const val FILE_ROWS_STEP = 100

/** The texts shown for a file, computed once. */
@Immutable
private data class FileRowData(
    val file: DebridFile,
    val displayName: String,
    val path: String,
    val sizeText: String,
    val fileType: FileTypeCategory?,
    val downloadName: String,
)

private fun DebridFile.toRowData() =
    FileRowData(
        file = this,
        displayName = formatFileNameDisplay(name, shortName),
        path = formatFilePathDisplay(name, shortName),
        sizeText = convertToSize(size),
        fileType = detectFileTypeCategory(name, mimetype),
        downloadName = shortName.ifBlank { name.substringAfterLast('/').substringAfterLast('\\') },
    )

/** A file of the list, redrawn only when its own state changes. */
@Composable
private fun DetailFileRow(
    row: FileRowData,
    inSelection: Boolean,
    checked: Boolean,
    canGetLink: Boolean,
    onToggle: (Int) -> Unit,
    onGetLink: (Int, String) -> Unit,
) {
    val file = row.file
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .alpha(if (file.selected) 1f else 0.5f)
                .then(if (inSelection) Modifier.clickable { onToggle(file.id) } else Modifier),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (inSelection) {
            Checkbox(checked = checked, onCheckedChange = null)
            Spacer(modifier = Modifier.width(8.dp))
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = row.displayName,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = row.sizeText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!file.selected) {
                    Text(
                        text = stringResource(Res.string.file_not_selected),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                row.fileType?.let { category ->
                    FileTypeBadge(category = category)
                }
            }
            Text(
                text = row.path,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (canGetLink) {
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = { onGetLink(file.id, row.downloadName) },
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_link),
                    contentDescription = stringResource(Res.string.get_link_for_file, row.downloadName),
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

/**
 * The files of a torrent, web or usenet download, with search, type filters and a button to get
 * the link of each file. With [onGetLinks] several files can be picked to get their links together.
 */
@Composable
fun DetailFilesCard(
    files: List<DebridFile>,
    // a link can be got for each file
    canGetLinks: Boolean,
    filterVideo: Boolean,
    filterAudio: Boolean,
    onFilterAudioChange: (Boolean) -> Unit,
    filterSubtitles: Boolean,
    onFilterSubtitlesChange: (Boolean) -> Unit,
    onFilterVideoChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    filterFilesFullPath: Boolean = false,
    onGetLink: (Int, String) -> Unit,
    // set when single files can get links together, enables the selection mode
    onGetLinks: ((Set<Int>) -> Unit)? = null,
    unlockProgress: Pair<Int, Int>? = null,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectionMode by rememberSaveable(files) { mutableStateOf(false) }
    var selected by rememberSaveable(files) { mutableStateOf(emptySet<Int>()) }
    val canSelect = canGetLinks && onGetLinks != null
    val isUnlocking = unlockProgress != null
    // turning on the selection mode waits a frame, so the button can show it's working
    var switchingMode by remember { mutableStateOf(false) }
    LaunchedEffect(switchingMode) {
        if (switchingMode) {
            withFrameNanos { }
            selectionMode = true
            switchingMode = false
        }
    }
    // the text of each row, computed once per file list instead of at every redraw
    val rows = remember(files) { files.map { it.toRowData() } }
    val toggleFile: (Int) -> Unit =
        remember {
            { id -> selected = if (id in selected) selected - id else selected + id }
        }
    val focusManager = LocalFocusManager.current

    val filteredFiles =
        remember(rows, searchQuery, filterFilesFullPath, filterVideo, filterAudio, filterSubtitles) {
            rows.filter { row ->
                val file = row.file
                val fileNameOnly =
                    file.shortName.ifBlank {
                        file.name.substringAfterLast('/').substringAfterLast('\\')
                    }
                val matchesSearch =
                    searchQuery.isBlank() ||
                        fileNameOnly.contains(searchQuery, ignoreCase = true) ||
                        (filterFilesFullPath && file.name.contains(searchQuery, ignoreCase = true))

                val anyFilterActive = filterVideo || filterAudio || filterSubtitles
                val matchesType =
                    !anyFilterActive ||
                        (filterVideo && file.isVideo()) ||
                        (filterAudio && file.isAudio()) ||
                        (filterSubtitles && file.isSubtitle())

                matchesSearch && matchesType
            }
        }
    // long lists are drawn in steps, drawing thousands of rows at once freezes the screen
    var shownCount by rememberSaveable(files, searchQuery, filterVideo, filterAudio, filterSubtitles) {
        mutableIntStateOf(FILE_ROWS_STEP)
    }

    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val isFiltered =
                searchQuery.isNotBlank() || filterVideo || filterAudio || filterSubtitles
            val countText =
                if (isFiltered) "${filteredFiles.size}/${files.size}" else "${files.size}"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${stringResource(Res.string.torrent_files_title)} ($countText)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    // Real-Debrid downloads only the picked files
                    val selectedCount = files.count { it.selected }
                    if (selectedCount < files.size) {
                        Text(
                            text = stringResource(Res.string.file_selection_selected_count, selectedCount, files.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (canSelect) {
                    TextButton(
                        onClick = {
                            if (selectionMode) {
                                selectionMode = false
                                selected = emptySet()
                            } else {
                                switchingMode = true
                            }
                        },
                        enabled = !isUnlocking && !switchingMode,
                    ) {
                        if (switchingMode) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(4.dp))
                        } else if (!selectionMode) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(text = stringResource(if (selectionMode) Res.string.cancel else Res.string.select_files))
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(text = stringResource(Res.string.search_files_hint)) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(Res.drawable.ic_manage_search),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_close),
                                contentDescription = stringResource(Res.string.clear_search),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                FilterChip(
                    selected = filterVideo,
                    onClick = { onFilterVideoChange(!filterVideo) },
                    label = { Text(text = stringResource(Res.string.filter_video)) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(Res.drawable.ic_movie),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )

                FilterChip(
                    selected = filterAudio,
                    onClick = { onFilterAudioChange(!filterAudio) },
                    label = { Text(text = stringResource(Res.string.filter_audio)) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(Res.drawable.ic_audiotrack),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )

                FilterChip(
                    selected = filterSubtitles,
                    onClick = { onFilterSubtitlesChange(!filterSubtitles) },
                    label = { Text(text = stringResource(Res.string.filter_subtitles)) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(Res.drawable.ic_subtitles),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )
            }

            if (canSelect && selectionMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val report =
                        remember(files, selected, filteredFiles) {
                            selectionReport(files, selected, filteredFiles.map { it.file.id }.toSet())
                        }
                    SelectionReportText(report = report, modifier = Modifier.weight(1f))
                    TextButton(
                        onClick = { selected = selected + filteredFiles.filter { it.file.selected }.map { it.file.id } },
                        enabled = !isUnlocking,
                    ) {
                        Text(text = stringResource(Res.string.select_shown))
                    }
                    TextButton(onClick = { selected = emptySet() }, enabled = selected.isNotEmpty() && !isUnlocking) {
                        Text(text = stringResource(Res.string.clear_selection))
                    }
                }
                FilledTonalButton(
                    onClick = {
                        onGetLinks?.invoke(selected)
                        selected = emptySet()
                        selectionMode = false
                    },
                    enabled = selected.isNotEmpty() && unlockProgress == null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (unlockProgress != null) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text =
                                stringResource(Res.string.unlocking_progress,
                                    unlockProgress.first,
                                    unlockProgress.second,
                                ),
                        )
                    } else {
                        Icon(
                            painter = painterResource(Res.drawable.ic_link),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(Res.string.get_links_selected, selected.size))
                    }
                }
            }

            if (filteredFiles.isEmpty()) {
                Text(
                    text = stringResource(Res.string.no_files_found),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            } else {
                filteredFiles.take(shownCount).forEachIndexed { index, row ->
                    if (index > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    val inSelection = canSelect && selectionMode && row.file.selected
                    DetailFileRow(
                        row = row,
                        inSelection = inSelection,
                        checked = inSelection && row.file.id in selected,
                        canGetLink = canGetLinks && !inSelection && row.file.selected && !isUnlocking,
                        onToggle = toggleFile,
                        onGetLink = onGetLink,
                    )
                }
                val hidden = filteredFiles.size - shownCount
                if (hidden > 0) {
                    TextButton(
                        onClick = { shownCount += FILE_ROWS_STEP },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(Res.string.show_more_files, minOf(hidden, FILE_ROWS_STEP), hidden))
                    }
                }
            }
        }
    }
}
