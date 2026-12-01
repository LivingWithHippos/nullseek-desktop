package com.github.livingwithhippos.nullseek.ui.utils

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.github.livingwithhippos.nullseek.core.data.download.DownloadManager
import com.github.livingwithhippos.nullseek.core.data.download.nameFromUrl
import com.github.livingwithhippos.nullseek.core.data.download.sanitizeFileName
import com.github.livingwithhippos.nullseek.data.repository.DownloadSettings
import com.github.livingwithhippos.nullseek.data.repository.PreferencesRepository
import com.github.livingwithhippos.nullseek.platform.pickDirectory
import com.github.livingwithhippos.nullseek.platform.pickSaveFile
import com.github.livingwithhippos.nullseek.platform.showToast
import com.github.livingwithhippos.nullseek.resources.*
import com.github.livingwithhippos.nullseek.ui.lists.UnlockedFile
import java.io.File
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * Split button: "Download" queues [url] in the default folder (or asks, if the setting says so),
 * the arrow offers "Download to…" to pick the folder and name for this link only.
 * [fileName] null lets the server's Content-Disposition decide, e.g. for zips.
 */
@Composable
fun DownloadButton(
    url: String,
    fileName: String?,
    modifier: Modifier = Modifier,
    size: Long? = null,
    primary: Boolean = true,
) {
    val manager = koinInject<DownloadManager>()
    val preferences = koinInject<PreferencesRepository>()
    val settings by preferences.downloadSettings.collectAsState(DownloadSettings())
    val scope = rememberCoroutineScope()
    val saveTitle = stringResource(Res.string.download_save_as)
    var menuOpen by remember { mutableStateOf(false) }

    fun downloadTo() {
        val suggested = sanitizeFileName(fileName?.takeIf { it.isNotBlank() } ?: nameFromUrl(url))
        scope.launch {
            val target = pickSaveFile(saveTitle, suggested) ?: return@launch
            manager.enqueue(url, fileName = target.name, size = size, directory = target.parent)
            showToast(Res.string.download_added)
        }
    }

    fun download() {
        if (settings.askLocation) {
            downloadTo()
            return
        }
        scope.launch {
            manager.enqueue(url, fileName = fileName, size = size)
            showToast(Res.string.download_added)
        }
    }

    val mainShape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 4.dp, bottomEnd = 4.dp)
    val arrowShape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 20.dp, bottomEnd = 20.dp)

    Row(modifier = modifier.fillMaxWidth()) {
        SplitPart(primary, ::download, mainShape, Modifier.weight(1f)) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(Res.string.download))
        }
        Spacer(Modifier.width(2.dp))
        Box {
            SplitPart(primary, { menuOpen = true }, arrowShape, contentPadding = PaddingValues(horizontal = 10.dp)) {
                Icon(Icons.Default.ArrowDropDown, contentDescription = stringResource(Res.string.download_more_options))
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.download_to)) },
                    leadingIcon = { Icon(Icons.Default.DriveFileMove, contentDescription = null) },
                    onClick = {
                        menuOpen = false
                        downloadTo()
                    },
                )
            }
        }
    }
}

@Composable
private fun SplitPart(
    primary: Boolean,
    onClick: () -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues? = null,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    if (primary) {
        if (contentPadding != null) {
            Button(onClick = onClick, shape = shape, modifier = modifier, contentPadding = contentPadding, content = content)
        } else {
            Button(onClick = onClick, shape = shape, modifier = modifier, content = content)
        }
    } else if (contentPadding != null) {
        FilledTonalButton(onClick = onClick, shape = shape, modifier = modifier, contentPadding = contentPadding, content = content)
    } else {
        FilledTonalButton(onClick = onClick, shape = shape, modifier = modifier, content = content)
    }
}

/** "Download all" and "Download all to…" for the unlocked files of a download. */
@Composable
fun DownloadAllButtons(
    files: List<UnlockedFile>,
    modifier: Modifier = Modifier,
) {
    val manager = koinInject<DownloadManager>()
    val scope = rememberCoroutineScope()
    val folderTitle = stringResource(Res.string.download_choose_folder)
    val downloadable = files.filter { it.url.isNotBlank() }
    if (downloadable.size < 2) return

    fun queueAll(directory: File?) {
        scope.launch {
            downloadable.forEach { manager.enqueue(it.url, fileName = it.name, size = it.size, directory = directory?.path) }
            showToast(Res.string.downloads_added, downloadable.size)
        }
    }

    Row(modifier = modifier.fillMaxWidth()) {
        FilledTonalButton(onClick = { queueAll(null) }, modifier = Modifier.weight(1f)) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(Res.string.download_all))
        }
        Spacer(Modifier.width(8.dp))
        FilledTonalButton(
            onClick = { scope.launch { pickDirectory(folderTitle)?.let { queueAll(it) } } },
            modifier = Modifier.weight(1f),
        ) {
            Icon(Icons.Default.DriveFileMove, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(Res.string.download_all_to))
        }
    }
}
