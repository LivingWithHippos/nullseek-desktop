package com.github.livingwithhippos.nullseek.ui.lists.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.livingwithhippos.nullseek.data.model.ExternalService
import com.github.livingwithhippos.nullseek.platform.BackHandler
import com.github.livingwithhippos.nullseek.platform.text
import com.github.livingwithhippos.nullseek.resources.Res
import com.github.livingwithhippos.nullseek.resources.action_cancel
import com.github.livingwithhippos.nullseek.resources.action_delete
import com.github.livingwithhippos.nullseek.resources.action_open
import com.github.livingwithhippos.nullseek.resources.action_refresh
import com.github.livingwithhippos.nullseek.resources.detail_more_actions
import com.github.livingwithhippos.nullseek.resources.ic_delete
import com.github.livingwithhippos.nullseek.resources.ic_refresh
import com.github.livingwithhippos.nullseek.resources.playlist_no_app
import com.github.livingwithhippos.nullseek.ui.externalservices.PlayChoiceDialog
import com.github.livingwithhippos.nullseek.ui.theme.TextButton
import com.github.livingwithhippos.nullseek.ui.utils.AlertDialog
import com.github.livingwithhippos.nullseek.ui.utils.DeletingOverlay
import com.github.livingwithhippos.nullseek.ui.utils.DetailTopBar
import com.github.livingwithhippos.nullseek.utils.openSavedFile
import java.io.File
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The frame of a details screen: the top bar with the item [actions], the snackbars and the
 * overlay shown while the item is deleted. Back goes to the list.
 */
@Composable
fun DetailScaffold(
    title: String,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState,
    isDeleting: Boolean,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable () -> Unit,
) {
    BackHandler { onBack() }
    Scaffold(
        topBar = { DetailTopBar(title = title, onBack = onBack, actions = actions) },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        modifier = modifier,
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            content()
            DeletingOverlay(visible = isDeleting)
        }
    }
}

/** An entry of the ⋮ menu of a details screen. */
data class DetailMenuItem(
    val label: StringResource,
    val icon: DrawableResource,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val destructive: Boolean = false,
)

/**
 * The actions on the whole item, in the top bar: refresh when [onRefresh] is set, a spinner while
 * one of the menu actions is [busy], then the ⋮ menu.
 */
@Composable
fun RowScope.DetailActions(
    items: List<DetailMenuItem>,
    onRefresh: (() -> Unit)? = null,
    isRefreshing: Boolean = false,
    busy: Boolean = false,
) {
    if (busy) {
        CircularProgressIndicator(modifier = Modifier.padding(horizontal = 12.dp).size(20.dp), strokeWidth = 2.dp)
    }
    onRefresh?.let { refresh ->
        if (isRefreshing) {
            CircularProgressIndicator(modifier = Modifier.padding(horizontal = 12.dp).size(20.dp), strokeWidth = 2.dp)
        } else {
            IconButton(onClick = refresh) {
                Icon(
                    painter = painterResource(Res.drawable.ic_refresh),
                    contentDescription = stringResource(Res.string.action_refresh),
                )
            }
        }
    }
    if (items.isEmpty()) return
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = stringResource(Res.string.detail_more_actions))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            items.forEach { item ->
                val color = if (item.destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                DropdownMenuItem(
                    text = { Text(text = stringResource(item.label)) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(item.icon),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    onClick = {
                        expanded = false
                        item.onClick()
                    },
                    enabled = item.enabled,
                    colors = MenuDefaults.itemColors(textColor = color, leadingIconColor = color),
                )
            }
        }
    }
}

/** The Delete entry of the menu, it asks for a confirmation first. */
fun deleteMenuItem(
    enabled: Boolean,
    onClick: () -> Unit,
) = DetailMenuItem(
    label = Res.string.action_delete,
    icon = Res.drawable.ic_delete,
    onClick = onClick,
    enabled = enabled,
    destructive = true,
)

@Composable
fun DeleteConfirmDialog(
    title: StringResource,
    message: StringResource,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(title)) },
        text = { Text(text = stringResource(message)) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text(text = stringResource(Res.string.action_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.action_cancel))
            }
        },
    )
}

/**
 * Plays a link on the default media player, or asks which one to use when none is set.
 * Returns the function to call with the link.
 */
@Composable
fun rememberPlayLink(
    defaultPlayer: ExternalService?,
    mediaPlayers: List<ExternalService>,
    onPlayMedia: (ExternalService, String, Boolean) -> Unit,
): (String) -> Unit {
    var pendingUrl by remember { mutableStateOf<String?>(null) }
    pendingUrl?.let { url ->
        PlayChoiceDialog(
            services = mediaPlayers,
            onSelect = { selected, setAsDefault ->
                onPlayMedia(selected, url, setAsDefault)
                pendingUrl = null
            },
            onDismiss = { pendingUrl = null },
        )
    }
    return { url -> if (defaultPlayer != null) onPlayMedia(defaultPlayer, url, false) else pendingUrl = url }
}

/** Tells that a playlist was saved, with an action to open it. */
suspend fun SnackbarHostState.showPlaylistSaved(
    message: String,
    file: File?,
) {
    val result =
        showSnackbar(
            message = message,
            actionLabel = file?.let { Res.string.action_open.text() },
            withDismissAction = true,
            duration = SnackbarDuration.Long,
        )
    if (result == SnackbarResult.ActionPerformed && file != null && !openSavedFile(file)) {
        showSnackbar(Res.string.playlist_no_app.text())
    }
}
