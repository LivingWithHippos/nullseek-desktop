package com.github.livingwithhippos.nullseek.ui.lists.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.livingwithhippos.nullseek.core.domain.DebridCapabilities
import com.github.livingwithhippos.nullseek.core.domain.DebridFile
import com.github.livingwithhippos.nullseek.core.utils.convertToSize
import com.github.livingwithhippos.nullseek.data.repository.DownloadZipMode
import com.github.livingwithhippos.nullseek.resources.*
import com.github.livingwithhippos.nullseek.ui.lists.mediaFiles
import com.github.livingwithhippos.nullseek.ui.theme.FilledTonalButton
import com.github.livingwithhippos.nullseek.ui.utils.MultipleVideosNotice
import com.github.livingwithhippos.nullseek.ui.utils.SingleVideoShortcut
import com.github.livingwithhippos.nullseek.utils.MultiFileVideos
import com.github.livingwithhippos.nullseek.utils.multiFileVideos
import com.github.livingwithhippos.nullseek.utils.wholeDownloadIsZipped
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The ways to ask the provider for links to an item: the whole download, every media file, or
 * only its video. The links land in the Links card.
 */
@Composable
fun GetLinksCard(
    // the files that can get a link, the picked ones on Real-Debrid
    files: List<DebridFile>,
    size: Long,
    cached: Boolean,
    capabilities: DebridCapabilities,
    downloadZipMode: DownloadZipMode,
    isGettingLink: Boolean,
    unlockProgress: Pair<Int, Int>?,
    onGetWholeLink: () -> Unit,
    onGetAllMedia: () -> Unit,
    onGetDirectLink: (Int, String) -> Unit,
    // several videos: turn on the Video filter and scroll to the file list
    onShowVideos: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    // shown while the item is not ready
    notCachedText: StringResource? = null,
    // Real-Debrid without a single link for the whole item: each file gets its own
    wholeAsLinks: Boolean = false,
    onGetAllFiles: () -> Unit = {},
) {
    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.get_links_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )

            if (wholeAsLinks) {
                GetLinkButton(
                    text =
                        unlockProgress?.let { stringResource(Res.string.unlocking_progress, it.first, it.second) }
                            ?: stringResource(Res.string.get_links_all_files),
                    working = unlockProgress != null,
                    enabled = enabled && cached && unlockProgress == null,
                    onClick = onGetAllFiles,
                )
            } else {
                val isZip =
                    capabilities.zipDownloads &&
                        wholeDownloadIsZipped(downloadZipMode, files, { it.name }, { it.mimetype })
                GetLinkButton(
                    text =
                        if (isZip) {
                            stringResource(Res.string.get_link_whole_zip, convertToSize(size))
                        } else {
                            stringResource(Res.string.get_link_whole)
                        },
                    working = isGettingLink,
                    enabled = enabled && cached && !isGettingLink,
                    onClick = onGetWholeLink,
                )
            }

            // a direct link for each media file instead of a zip
            val mediaCount = remember(files) { files.mediaFiles().size }
            if (capabilities.perFileLinks && cached && mediaCount >= 2) {
                GetLinkButton(
                    text =
                        unlockProgress?.let { stringResource(Res.string.unlocking_progress, it.first, it.second) }
                            ?: stringResource(Res.string.get_links_all_media, mediaCount),
                    working = unlockProgress != null,
                    enabled = enabled && unlockProgress == null,
                    onClick = onGetAllMedia,
                    icon = Res.drawable.ic_play_arrow,
                )
            }

            // the whole download is a zip: offer the only video directly, or point to the file list
            val videos =
                remember(files, cached, capabilities.perFileLinks) {
                    if (cached && capabilities.perFileLinks) multiFileVideos(files, { it.name }, { it.mimetype }) else null
                }
            when (videos) {
                is MultiFileVideos.Single -> {
                    val video = videos.file
                    SingleVideoShortcut(
                        fileName = video.name,
                        sizeText = convertToSize(video.size),
                        enabled = enabled && !isGettingLink,
                        onClick = { onGetDirectLink(video.id, video.name) },
                    )
                }

                is MultiFileVideos.Many -> {
                    MultipleVideosNotice(
                        count = videos.count,
                        enabled = enabled,
                        onShowVideos = onShowVideos,
                    )
                }

                null -> {}
            }

            if (!cached && notCachedText != null) {
                Text(
                    text = stringResource(notCachedText),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun GetLinkButton(
    text: String,
    working: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    icon: org.jetbrains.compose.resources.DrawableResource = Res.drawable.ic_link,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
    ) {
        if (working) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        } else {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = text)
    }
}
