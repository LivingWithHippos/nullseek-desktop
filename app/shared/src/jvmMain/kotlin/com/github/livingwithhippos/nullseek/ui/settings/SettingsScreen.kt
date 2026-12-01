package com.github.livingwithhippos.nullseek.ui.settings

import com.github.livingwithhippos.nullseek.core.data.network.DohSettings
import org.jetbrains.compose.resources.StringResource
import com.github.livingwithhippos.nullseek.data.repository.DownloadSettings
import com.github.livingwithhippos.nullseek.ui.utils.ResponsiveCardColumns
import com.github.livingwithhippos.nullseek.data.repository.AccessibilitySettings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.github.livingwithhippos.nullseek.ui.utils.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import com.github.livingwithhippos.nullseek.platform.text

import com.github.livingwithhippos.nullseek.platform.pickFiles
import com.github.livingwithhippos.nullseek.platform.pickSaveFile
import org.jetbrains.compose.resources.stringResource
import com.github.livingwithhippos.nullseek.BuildConfig
import com.github.livingwithhippos.nullseek.resources.*
import com.github.livingwithhippos.nullseek.data.repository.DEFAULT_PAGING_LOAD_SIZE
import com.github.livingwithhippos.nullseek.data.repository.DownloadZipMode
import com.github.livingwithhippos.nullseek.data.repository.SeedingOption
import com.github.livingwithhippos.nullseek.data.repository.ThemeColor
import com.github.livingwithhippos.nullseek.data.repository.ThemeMode
import com.github.livingwithhippos.nullseek.ui.theme.Button
import com.github.livingwithhippos.nullseek.ui.theme.NullSeekTheme
import com.github.livingwithhippos.nullseek.ui.theme.TextButton
import com.github.livingwithhippos.nullseek.ui.utils.NullContentType
import com.github.livingwithhippos.nullseek.ui.utils.NullNavigationType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.viewmodel.koinViewModel

private fun defaultBackupFileName(): String {
    val formatter = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
    return "nullseek_backup_${formatter.format(Date())}.json"
}

@Composable
fun SettingsScreen(
    contentType: NullContentType,
    navigationType: NullNavigationType,
    modifier: Modifier = Modifier,
    onNavigateToExternalServices: () -> Unit = {},
    onNavigateToProviders: () -> Unit = {},
    onProvidersChanged: () -> Unit = {},
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val currentOnProvidersChanged by rememberUpdatedState(onProvidersChanged)

    val downloadZipMode by viewModel.downloadZipMode.collectAsStateWithLifecycle()
    val defaultSeedingOption by viewModel.defaultSeedingOption.collectAsStateWithLifecycle()
    val pagingLoadSize by viewModel.pagingLoadSize.collectAsStateWithLifecycle()
    val searchAutoAddDownload by viewModel.searchAutoAddDownload.collectAsStateWithLifecycle()
    val searchCheckCache by viewModel.searchCheckCache.collectAsStateWithLifecycle()
    val playlistSortByName by viewModel.playlistSortByName.collectAsStateWithLifecycle()
    val playlistSubtitles by viewModel.playlistSubtitles.collectAsStateWithLifecycle()
    val dohSettings by viewModel.dohSettings.collectAsStateWithLifecycle()
    val imdbDetailsExpanded by viewModel.imdbDetailsExpanded.collectAsStateWithLifecycle()
    val filterFilesFullPath by viewModel.filterFilesFullPath.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val themeColor by viewModel.themeColor.collectAsStateWithLifecycle()
    val useStandardFont by viewModel.useStandardFont.collectAsStateWithLifecycle()
    val accessibility by viewModel.accessibility.collectAsStateWithLifecycle()
    val downloadSettings by viewModel.downloadSettings.collectAsStateWithLifecycle()
    val externalDisclaimerAccepted by viewModel.externalDisclaimerAccepted.collectAsStateWithLifecycle()
    val isBackupBusy by viewModel.isBackupBusy.collectAsStateWithLifecycle()

    val backupDialogTitle = stringResource(Res.string.app_name)

    fun writeBackup(json: String) {
        coroutineScope.launch {
            val target = pickSaveFile(backupDialogTitle, defaultBackupFileName()) ?: return@launch
            val success =
                withContext(Dispatchers.IO) {
                    runCatching { target.writeText(json, Charsets.UTF_8) }.isSuccess
                }
            viewModel.onBackupWriteCompleted(success)
        }
    }

    fun restoreBackup() {
        coroutineScope.launch {
            val source = pickFiles(backupDialogTitle, listOf("json"), multiple = false).firstOrNull() ?: return@launch
            val rawJson =
                withContext(Dispatchers.IO) {
                    runCatching { source.readText(Charsets.UTF_8) }.getOrNull()
                }
            if (rawJson != null) {
                viewModel.importBackup(rawJson)
            } else {
                viewModel.onBackupReadFailed()
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is SettingsEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.resId.text())
                }

                is SettingsEvent.WriteBackupFile -> {
                    writeBackup(event.json)
                }

                SettingsEvent.BackupRestored -> {
                    currentOnProvidersChanged()
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        modifier = modifier.fillMaxSize(),
    ) { innerPadding ->
        SettingsScreen(
            downloadZipMode = downloadZipMode,
            onDownloadZipModeSelected = { viewModel.setDownloadZipMode(it) },
            defaultSeedingOption = defaultSeedingOption,
            onDefaultSeedingOptionSelected = { viewModel.setDefaultSeedingOption(it) },
            pagingLoadSize = pagingLoadSize,
            onPagingLoadSizeSelected = { viewModel.setPagingLoadSize(it) },
            searchAutoAddDownload = searchAutoAddDownload,
            onSearchAutoAddDownloadChanged = { viewModel.setSearchAutoAddDownload(it) },
            searchCheckCache = searchCheckCache,
            onSearchCheckCacheChanged = { viewModel.setSearchCheckCache(it) },
            playlistSortByName = playlistSortByName,
            onPlaylistSortByNameChanged = { viewModel.setPlaylistSortByName(it) },
            dohSettings = dohSettings,
            onDohSettingsChanged = { viewModel.setDohSettings(it) },
            playlistSubtitles = playlistSubtitles,
            onPlaylistSubtitlesChanged = { viewModel.setPlaylistSubtitles(it) },
            imdbDetailsExpanded = imdbDetailsExpanded,
            onImdbDetailsExpandedChanged = { viewModel.setImdbDetailsExpanded(it) },
            filterFilesFullPath = filterFilesFullPath,
            onFilterFilesFullPathChanged = { viewModel.setFilterFilesFullPath(it) },
            themeMode = themeMode,
            onThemeModeSelected = { viewModel.setThemeMode(it) },
            themeColor = themeColor,
            onThemeColorSelected = { viewModel.setThemeColor(it) },
            useStandardFont = useStandardFont,
            onUseStandardFontChanged = { viewModel.setUseStandardFont(it) },
            accessibility = accessibility,
            onTextScaleSelected = { viewModel.setTextScale(it) },
            onUiZoomSelected = { viewModel.setUiZoom(it) },
            onHighContrastChanged = { viewModel.setHighContrast(it) },
            onReduceMotionChanged = { viewModel.setReduceMotion(it) },
            downloadSettings = downloadSettings,
            onDownloadDirectoryChanged = { viewModel.setDownloadDirectory(it) },
            onAskDownloadLocationChanged = { viewModel.setAskDownloadLocation(it) },
            onMaxConcurrentDownloadsSelected = { viewModel.setMaxConcurrentDownloads(it) },
            onDownloadSpeedLimitSelected = { viewModel.setDownloadSpeedLimit(it) },
            onResumeDownloadsOnStartChanged = { viewModel.setResumeDownloadsOnStart(it) },
            externalDisclaimerAccepted = externalDisclaimerAccepted,
            onAcceptExternalDisclaimer = { viewModel.acceptExternalDisclaimer() },
            isBackupBusy = isBackupBusy,
            onCreateBackup = { viewModel.exportBackup() },
            onRestoreBackup = {
                restoreBackup()
            },
            dataDirectory = viewModel.dataDirectory,
            onOpenDataFolder = { viewModel.openDataFolder() },
            onResetSettings = { viewModel.resetSettings() },
            onNavigateToExternalServices = onNavigateToExternalServices,
            onNavigateToProviders = onNavigateToProviders,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

@Composable
fun SettingsScreen(
    downloadZipMode: DownloadZipMode,
    onDownloadZipModeSelected: (DownloadZipMode) -> Unit,
    modifier: Modifier = Modifier,
    defaultSeedingOption: SeedingOption = SeedingOption.AUTO,
    onDefaultSeedingOptionSelected: (SeedingOption) -> Unit = {},
    pagingLoadSize: Int = DEFAULT_PAGING_LOAD_SIZE,
    onPagingLoadSizeSelected: (Int) -> Unit = {},
    searchAutoAddDownload: Boolean = false,
    onSearchAutoAddDownloadChanged: (Boolean) -> Unit = {},
    searchCheckCache: Boolean = true,
    onSearchCheckCacheChanged: (Boolean) -> Unit = {},
    playlistSortByName: Boolean = false,
    onPlaylistSortByNameChanged: (Boolean) -> Unit = {},
    dohSettings: DohSettings = DohSettings(),
    onDohSettingsChanged: (DohSettings) -> Unit = {},
    playlistSubtitles: Boolean = false,
    onPlaylistSubtitlesChanged: (Boolean) -> Unit = {},
    imdbDetailsExpanded: Boolean = false,
    onImdbDetailsExpandedChanged: (Boolean) -> Unit = {},
    filterFilesFullPath: Boolean = false,
    onFilterFilesFullPathChanged: (Boolean) -> Unit = {},
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeSelected: (ThemeMode) -> Unit = {},
    themeColor: ThemeColor = ThemeColor.SYSTEM,
    onThemeColorSelected: (ThemeColor) -> Unit = {},
    useStandardFont: Boolean = false,
    onUseStandardFontChanged: (Boolean) -> Unit = {},
    accessibility: AccessibilitySettings = AccessibilitySettings(),
    onTextScaleSelected: (Float) -> Unit = {},
    onUiZoomSelected: (Float) -> Unit = {},
    onHighContrastChanged: (Boolean) -> Unit = {},
    onReduceMotionChanged: (Boolean) -> Unit = {},
    downloadSettings: DownloadSettings = DownloadSettings(),
    onDownloadDirectoryChanged: (String?) -> Unit = {},
    onAskDownloadLocationChanged: (Boolean) -> Unit = {},
    onMaxConcurrentDownloadsSelected: (Int) -> Unit = {},
    onDownloadSpeedLimitSelected: (Long) -> Unit = {},
    onResumeDownloadsOnStartChanged: (Boolean) -> Unit = {},
    showDonations: Boolean = BuildConfig.DONATE_KOFI_URL.isNotEmpty(),
    externalDisclaimerAccepted: Boolean = false,
    onAcceptExternalDisclaimer: () -> Unit = {},
    isBackupBusy: Boolean = false,
    onCreateBackup: () -> Unit = {},
    onRestoreBackup: () -> Unit = {},
    dataDirectory: String = "",
    onOpenDataFolder: () -> Unit = {},
    onResetSettings: () -> Unit = {},
    onNavigateToExternalServices: () -> Unit = {},
    onNavigateToProviders: () -> Unit = {},
) {
    var showExternalDisclaimerDialog by rememberSaveable { mutableStateOf(false) }
    var showRestoreConfirmDialog by rememberSaveable { mutableStateOf(false) }
    var showResetConfirmDialog by rememberSaveable { mutableStateOf(false) }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text(text = stringResource(Res.string.data_reset_confirm_title)) },
            text = { Text(text = stringResource(Res.string.data_reset_confirm_message)) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirmDialog = false
                        onResetSettings()
                    },
                ) {
                    Text(text = stringResource(Res.string.data_reset_confirm_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text(text = stringResource(Res.string.cancel))
                }
            },
        )
    }

    if (showExternalDisclaimerDialog) {
        AlertDialog(
            onDismissRequest = { showExternalDisclaimerDialog = false },
            title = { Text(text = stringResource(Res.string.external_content_disclaimer_title)) },
            text = { Text(text = stringResource(Res.string.external_content_disclaimer_message)) },
            confirmButton = {
                Button(
                    onClick = {
                        onAcceptExternalDisclaimer()
                        showExternalDisclaimerDialog = false
                        onNavigateToExternalServices()
                    },
                ) {
                    Text(text = stringResource(Res.string.external_content_disclaimer_accept))
                }
            },
            dismissButton = {
                TextButton(onClick = { showExternalDisclaimerDialog = false }) {
                    Text(text = stringResource(Res.string.cancel))
                }
            },
        )
    }

    if (showRestoreConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirmDialog = false },
            title = { Text(text = stringResource(Res.string.backup_restore_confirm_title)) },
            text = { Text(text = stringResource(Res.string.backup_restore_confirm_message)) },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreConfirmDialog = false
                        onRestoreBackup()
                    },
                ) {
                    Text(text = stringResource(Res.string.backup_restore_confirm_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirmDialog = false }) {
                    Text(text = stringResource(Res.string.cancel))
                }
            },
        )
    }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ResponsiveCardColumns {
            fullWidth { SettingsSectionHeader(Res.string.settings_category_accounts, first = true) }
            item {
                NavigationSettingCard(
                    title = Res.string.providers_title,
                    summary = Res.string.providers_summary,
                    onClick = onNavigateToProviders,
                )
            }
            item {
                NavigationSettingCard(
                    title = Res.string.external_services_title,
                    summary = Res.string.external_services_summary,
                    onClick = {
                        if (externalDisclaimerAccepted) {
                            onNavigateToExternalServices()
                        } else {
                            showExternalDisclaimerDialog = true
                        }
                    },
                )
            }
            fullWidth { SettingsSectionHeader(Res.string.settings_category_network) }
            item { DnsSettingsCard(settings = dohSettings, onSettingsChanged = onDohSettingsChanged) }
            fullWidth { SettingsSectionHeader(Res.string.settings_category_appearance) }
            item {
                ThemeSettingsCard(
                    themeMode = themeMode,
                    onThemeModeSelected = onThemeModeSelected,
                    themeColor = themeColor,
                    onThemeColorSelected = onThemeColorSelected,
                    useStandardFont = useStandardFont,
                    onUseStandardFontChanged = onUseStandardFontChanged,
                )
            }
            item {
                AccessibilitySettingsCard(
                    settings = accessibility,
                    onTextScaleSelected = onTextScaleSelected,
                    onUiZoomSelected = onUiZoomSelected,
                    onHighContrastChanged = onHighContrastChanged,
                    onReduceMotionChanged = onReduceMotionChanged,
                )
            }
            fullWidth { SettingsSectionHeader(Res.string.settings_category_downloads) }
            item {
                DownloadSettingsCard(
                    settings = downloadSettings,
                    onDirectoryChanged = onDownloadDirectoryChanged,
                    onAskLocationChanged = onAskDownloadLocationChanged,
                    onMaxConcurrentSelected = onMaxConcurrentDownloadsSelected,
                    onSpeedLimitSelected = onDownloadSpeedLimitSelected,
                    onResumeOnStartChanged = onResumeDownloadsOnStartChanged,
                )
            }
            item { DownloadFormatSettingsCard(mode = downloadZipMode, onModeSelected = onDownloadZipModeSelected) }
            item { DefaultSeedingSettingsCard(option = defaultSeedingOption, onOptionSelected = onDefaultSeedingOptionSelected) }
            item {
                SwitchSettingCard(
                    title = Res.string.playlist_sort_title,
                    summary = Res.string.playlist_sort_summary,
                    checked = playlistSortByName,
                    onCheckedChange = onPlaylistSortByNameChanged,
                )
            }
            item {
                SwitchSettingCard(
                    title = Res.string.playlist_subtitles_title,
                    summary = Res.string.playlist_subtitles_summary,
                    checked = playlistSubtitles,
                    onCheckedChange = onPlaylistSubtitlesChanged,
                )
            }
            fullWidth { SettingsSectionHeader(Res.string.settings_category_search) }
            item {
                SwitchSettingCard(
                    title = Res.string.search_auto_add_download_title,
                    summary = Res.string.search_auto_add_download_summary,
                    checked = searchAutoAddDownload,
                    onCheckedChange = onSearchAutoAddDownloadChanged,
                )
            }
            item {
                SwitchSettingCard(
                    title = Res.string.search_check_cache_title,
                    summary = Res.string.search_check_cache_summary,
                    checked = searchCheckCache,
                    onCheckedChange = onSearchCheckCacheChanged,
                )
            }
            item {
                SwitchSettingCard(
                    title = Res.string.imdb_details_expanded_title,
                    summary = Res.string.imdb_details_expanded_summary,
                    checked = imdbDetailsExpanded,
                    onCheckedChange = onImdbDetailsExpandedChanged,
                )
            }
            fullWidth { SettingsSectionHeader(Res.string.settings_category_lists) }
            item {
                SwitchSettingCard(
                    title = Res.string.filter_files_full_path_title,
                    summary = Res.string.filter_files_full_path_summary,
                    checked = filterFilesFullPath,
                    onCheckedChange = onFilterFilesFullPathChanged,
                )
            }
            item { PagingLoadSizeSettingsCard(pagingLoadSize = pagingLoadSize, onPagingLoadSizeSelected = onPagingLoadSizeSelected) }
            fullWidth { SettingsSectionHeader(Res.string.settings_category_backup) }
            item {
                BackupSettingsCard(
                    isBusy = isBackupBusy,
                    onCreateBackup = onCreateBackup,
                    onRestoreClick = { showRestoreConfirmDialog = true },
                )
            }
            item {
                DataSettingsCard(
                    dataDirectory = dataDirectory,
                    onOpenFolder = onOpenDataFolder,
                    onResetClick = { showResetConfirmDialog = true },
                )
            }
            if (showDonations) {
                fullWidth { DonationSettingsCard() }
            }
            fullWidth { AboutSettingsCard() }
        }
    }
}

/** Title of a group of settings; the first one skips the gap above it. */
@Composable
private fun SettingsSectionHeader(
    title: StringResource,
    first: Boolean = false,
) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().padding(top = if (first) 0.dp else 16.dp, start = 4.dp),
    )
}

@Preview
@Composable
fun SettingsScreenPreview() {
    NullSeekTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
        ) {
            SettingsScreen(
                downloadZipMode = DownloadZipMode.ASK,
                onDownloadZipModeSelected = {},
                pagingLoadSize = DEFAULT_PAGING_LOAD_SIZE,
                onPagingLoadSizeSelected = {},
            )
        }
    }
}