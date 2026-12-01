package com.github.livingwithhippos.nullseek

import com.github.livingwithhippos.nullseek.resources.*
import org.jetbrains.compose.resources.stringResource
import com.github.livingwithhippos.nullseek.ui.utils.AlertDialog
import com.github.livingwithhippos.nullseek.ui.theme.TextButton
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.github.livingwithhippos.nullseek.ui.navigation.LocalActiveDownloads
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.github.livingwithhippos.nullseek.platform.LocalReduceMotion
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.livingwithhippos.nullseek.platform.Toaster
import com.github.livingwithhippos.nullseek.ui.theme.NullSeekTheme
import com.github.livingwithhippos.nullseek.data.repository.ThemeMode
import com.github.livingwithhippos.nullseek.ui.theme.shouldUseDarkTheme
import org.koin.compose.viewmodel.koinViewModel

/** Desktop counterpart of the Android MainActivity content. */
@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun NullSeekDesktopApp(
    closeRequested: Boolean = false,
    onCloseCancelled: () -> Unit = {},
    onExit: () -> Unit = {},
    viewModel: NullRootViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val themeColor by viewModel.themeColor.collectAsStateWithLifecycle()
    val useStandardFont by viewModel.useStandardFont.collectAsStateWithLifecycle()
    val darkTheme = shouldUseDarkTheme(themeMode)
    val accessibility by viewModel.accessibility.collectAsStateWithLifecycle()
    val activeDownloads by viewModel.activeDownloads.collectAsStateWithLifecycle()
    val toastHostState = remember { SnackbarHostState() }
    val baseDensity = LocalDensity.current
    val density =
        remember(baseDensity, accessibility.uiZoom, accessibility.textScale) {
            Density(
                density = baseDensity.density * accessibility.uiZoom,
                fontScale = baseDensity.fontScale * accessibility.textScale,
            )
        }

    LaunchedEffect(Unit) {
        Toaster.messages.collect { message -> toastHostState.showSnackbar(message) }
    }

    CompositionLocalProvider(
        LocalDensity provides density,
        LocalReduceMotion provides accessibility.reduceMotion,
        LocalActiveDownloads provides activeDownloads,
    ) {
        NullSeekTheme(
            darkTheme = darkTheme,
            themeColor = themeColor,
            pureBlack = themeMode == ThemeMode.AMOLED,
            standardFont = useStandardFont,
            highContrast = accessibility.highContrast,
        ) {
            Surface(
                modifier =
                    Modifier
                        .fillMaxSize()
                        // Ctrl + / - / 0 change the interface zoom
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown || !(event.isCtrlPressed || event.isMetaPressed)) {
                                return@onPreviewKeyEvent false
                            }
                            when (event.key) {
                                Key.Equals, Key.Plus, Key.NumPadAdd -> viewModel.zoomIn()
                                Key.Minus, Key.NumPadSubtract -> viewModel.zoomOut()
                                Key.Zero, Key.NumPad0 -> viewModel.resetZoom()
                                else -> return@onPreviewKeyEvent false
                            }
                            true
                        },
            ) {
                // inside the density provider, so the zoom changes the size class too
                val windowSize = calculateWindowSizeClass()
                Box(Modifier.fillMaxSize()) {
                    NullSeekApp(
                        windowSize = windowSize,
                        rootUiState = uiState,
                        reloadProviders = { viewModel.loadActiveToken() },
                        checkValidToken = { provider, token -> viewModel.checkValidToken(provider, token) },
                        loadTorrentDetails = { torrent -> viewModel.loadTorrentDetails(torrent, false) },
                        loadWebDetails = { webDownload -> viewModel.loadWebDetails(webDownload, false) },
                        loadUsenetDetails = { usenetDownload -> viewModel.loadUsenetDetails(usenetDownload, false) },
                        closeDetails = { viewModel.closeDetails() },
                        openOrigin = { origin, onOpened -> viewModel.openOrigin(origin, onOpened) },
                        consumeListTab = { viewModel.consumeListTab() },
                    )
                    QuitConfirmation(
                        closeRequested = closeRequested,
                        activeDownloads = activeDownloads,
                        onCancel = onCloseCancelled,
                        onQuit = {
                            viewModel.stopDownloads()
                            onExit()
                        },
                    )
                    SnackbarHost(
                        hostState = toastHostState,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp),
                    )
                }
            }
        }
    }
}

/** Asks before quitting while downloads are queued or running; quits right away otherwise. */
@Composable
private fun QuitConfirmation(
    closeRequested: Boolean,
    activeDownloads: Int,
    onCancel: () -> Unit,
    onQuit: () -> Unit,
) {
    if (!closeRequested) return
    if (activeDownloads == 0) {
        LaunchedEffect(Unit) { onQuit() }
        return
    }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(Res.string.downloads_quit_title)) },
        text = { Text(stringResource(Res.string.downloads_quit_message, activeDownloads)) },
        confirmButton = { TextButton(onClick = onQuit) { Text(stringResource(Res.string.downloads_quit_confirm)) } },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(Res.string.cancel)) } },
    )
}
