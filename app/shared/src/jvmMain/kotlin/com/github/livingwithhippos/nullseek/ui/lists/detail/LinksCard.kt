package com.github.livingwithhippos.nullseek.ui.lists.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.livingwithhippos.nullseek.core.utils.convertToSize
import com.github.livingwithhippos.nullseek.data.model.ExternalService
import com.github.livingwithhippos.nullseek.platform.AnimatedVisibility
import com.github.livingwithhippos.nullseek.resources.*
import com.github.livingwithhippos.nullseek.ui.lists.UnlockedFile
import com.github.livingwithhippos.nullseek.ui.lists.playlistEntries
import com.github.livingwithhippos.nullseek.ui.theme.OutlinedButton
import com.github.livingwithhippos.nullseek.ui.theme.TextButton
import com.github.livingwithhippos.nullseek.ui.utils.DownloadAllButtons
import com.github.livingwithhippos.nullseek.ui.utils.DownloadLinkActions
import com.github.livingwithhippos.nullseek.ui.utils.DownloadLinkTypeRow
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

// small lists don't need a search field
private const val LINKS_SEARCH_MIN = 5

// how many link rows are drawn at a time
private const val LINK_ROWS_STEP = 100

/**
 * Every link got for an item, the whole download and single files alike, each with the actions
 * to play, download, open or copy it. A new link ([focusedLink]) is opened and scrolled to.
 */
@Composable
fun LinksCard(
    links: List<UnlockedFile>,
    defaultPlayer: ExternalService?,
    onPlay: (String) -> Unit,
    onCopyAll: () -> Unit,
    onSavePlaylist: () -> Unit,
    onClear: () -> Unit,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier,
    focusedLink: String? = null,
    onFocusedLinkShown: () -> Unit = {},
    // links are being got one by one, the list can't be changed meanwhile
    isUnlocking: Boolean = false,
    // TorBox links include the API token
    showTokenWarning: Boolean = false,
) {
    var query by rememberSaveable { mutableStateOf("") }
    // only one link shows its actions, so long lists stay short
    var expandedKey by rememberSaveable { mutableStateOf<String?>(null) }
    var shownCount by rememberSaveable(query) { mutableIntStateOf(LINK_ROWS_STEP) }
    val shown =
        remember(links, query) {
            val clean = query.trim()
            if (clean.isEmpty()) links else links.filter { it.name.contains(clean, ignoreCase = true) }
        }

    // the row of a new link, opened and scrolled to
    val focusRequester = remember { BringIntoViewRequester() }
    var scrollTarget by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(focusedLink) {
        val key = focusedLink ?: return@LaunchedEffect
        query = ""
        val index = links.indexOfFirst { it.key == key }
        if (index >= shownCount) shownCount = index + 1
        expandedKey = key
        scrollTarget = key
        withFrameNanos { }
        focusRequester.bringIntoView()
        // again once the actions finished opening
        delay(350)
        focusRequester.bringIntoView()
        // last: clearing the key restarts this effect
        onFocusedLinkShown()
    }
    // the first links of a batch arrive: show the card, the user may be far from it
    val cardRequester = remember { BringIntoViewRequester() }
    val hasLinks = links.isNotEmpty()
    LaunchedEffect(isUnlocking, hasLinks) {
        if (isUnlocking && hasLinks) {
            withFrameNanos { }
            cardRequester.bringIntoView()
        }
    }

    OutlinedCard(modifier = modifier.fillMaxWidth().bringIntoViewRequester(cardRequester)) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_link),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.links_title, links.count { !it.failed }),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    val failedCount = links.count { it.failed }
                    if (failedCount > 0) {
                        Text(
                            text = stringResource(Res.string.unlock_failed_count, failedCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                if (links.any { !it.failed }) {
                    IconButton(onClick = onCopyAll) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_copy),
                            contentDescription = stringResource(Res.string.copy_all_links),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                if (links.isNotEmpty()) {
                    IconButton(onClick = onClear, enabled = !isUnlocking) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_delete),
                            contentDescription = stringResource(Res.string.links_clear),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            if (links.isEmpty()) {
                Text(
                    text = stringResource(Res.string.links_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                return@Column
            }

            if (showTokenWarning) TokenWarning()

            DownloadAllButtons(files = links.filter { !it.failed })

            if (links.playlistEntries().isNotEmpty()) {
                OutlinedButton(
                    onClick = onSavePlaylist,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_download),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(Res.string.save_playlist))
                }
            }

            if (links.size > LINKS_SEARCH_MIN) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(Res.string.search_files_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon =
                        if (query.isNotEmpty()) {
                            {
                                IconButton(onClick = { query = "" }) {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_close),
                                        contentDescription = stringResource(Res.string.clear_search),
                                    )
                                }
                            }
                        } else {
                            null
                        },
                )
            }

            val toggleExpanded: (String) -> Unit =
                remember { { key -> expandedKey = if (expandedKey == key) null else key } }
            shown.take(shownCount).forEachIndexed { index, link ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LinkRow(
                    link = link,
                    expanded = expandedKey == link.key,
                    onToggleExpand = toggleExpanded,
                    onRemove = onRemove,
                    canRemove = !isUnlocking,
                    defaultPlayer = defaultPlayer,
                    onPlay = onPlay,
                    modifier =
                        if (link.key == scrollTarget) Modifier.bringIntoViewRequester(focusRequester) else Modifier,
                )
            }
            val hidden = shown.size - shownCount
            if (hidden > 0) {
                TextButton(
                    onClick = { shownCount += LINK_ROWS_STEP },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(Res.string.show_more_files, minOf(hidden, LINK_ROWS_STEP), hidden))
                }
            }
        }
    }
}

@Composable
private fun TokenWarning() {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_warning),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = stringResource(Res.string.download_link_api_key_warning),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

/** A link of the list, redrawn only when its own state changes. */
@Composable
private fun LinkRow(
    link: UnlockedFile,
    expanded: Boolean,
    onToggleExpand: (String) -> Unit,
    onRemove: (String) -> Unit,
    canRemove: Boolean,
    defaultPlayer: ExternalService?,
    onPlay: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val error = link.error
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .then(if (error == null) Modifier.clickable { onToggleExpand(link.key) } else Modifier),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = link.name.substringAfterLast('/').substringAfterLast('\\'),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (error != null) {
                    // the provider refused this file, show why
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_warning),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                } else {
                    // what the link is: the whole download or a file, a zip or a direct link
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (link.wholeItem) {
                            Text(
                                text = stringResource(Res.string.link_whole_download),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        DownloadLinkTypeRow(isZipped = link.isZipped, fileType = link.fileType, showZipHint = false)
                        link.size?.let { size ->
                            Text(
                                text = convertToSize(size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            if (error == null) {
                Icon(
                    painter =
                        painterResource(if (expanded) Res.drawable.ic_arrow_drop_up else Res.drawable.ic_arrow_drop_down),
                    contentDescription = null,
                )
            }
            IconButton(onClick = { onRemove(link.key) }, enabled = canRemove) {
                Icon(
                    painter = painterResource(Res.drawable.ic_close),
                    contentDescription = stringResource(Res.string.link_remove),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        if (error == null) {
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (link.isZipped) {
                        Text(
                            text = stringResource(Res.string.download_link_zipped_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    DownloadLinkActions(
                        url = link.url,
                        title = link.name,
                        size = link.size,
                        streamingPageUrl = link.streamingPageUrl,
                        defaultPlayer = defaultPlayer,
                        onPlay = { onPlay(link.url) },
                        // zips are named by the server
                        downloadFileName = link.name.takeUnless { link.isZipped },
                        origin = link.origin,
                    )
                }
            }
        }
    }
}
