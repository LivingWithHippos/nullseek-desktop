package com.github.livingwithhippos.nullseek.ui.newdownload

import com.github.livingwithhippos.nullseek.platform.showToast
import com.github.livingwithhippos.nullseek.platform.text

import com.github.livingwithhippos.nullseek.ui.utils.FileSelectionDialog
import com.github.livingwithhippos.nullseek.platform.pickFiles
import java.io.File
import com.github.livingwithhippos.nullseek.platform.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.github.livingwithhippos.nullseek.ui.utils.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.github.livingwithhippos.nullseek.resources.*
import com.github.livingwithhippos.nullseek.data.repository.SeedingOption
import com.github.livingwithhippos.nullseek.ui.theme.Button
import com.github.livingwithhippos.nullseek.ui.theme.TextButton
import com.github.livingwithhippos.nullseek.ui.utils.NullContentType
import com.github.livingwithhippos.nullseek.utils.getClipboardText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel


@Composable
fun NewDownloadScreen(
    contentType: NullContentType,
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit = {},
    initialLinks: String = "",
    initialFiles: List<File> = emptyList(),
    // called with the number of queued items when everything was added
    onQueued: (count: Int) -> Unit = {},
    viewModel: NewDownloadViewModel = koinViewModel()
) {
    var linkText by rememberSaveable(initialLinks) { mutableStateOf(initialLinks) }
    var password by rememberSaveable { mutableStateOf("") }

    var advancedExpanded by rememberSaveable { mutableStateOf(false) }

    var selectedFiles by remember(initialFiles) { mutableStateOf(initialFiles) }
    val pickerTitle = stringResource(Res.string.app_name)
    val pickerScope = rememberCoroutineScope()
    val openFilePicker = {
        pickerScope.launch {
            val files = pickFiles(pickerTitle, listOf("torrent", "nzb", "txt"))
            if (files.isNotEmpty()) {
                selectedFiles = files
            }
        }
    }

    val validLinksCount = remember(linkText) {
        if (linkText.isBlank()) 0
        else linkText.split("\\s+".toRegex()).count { isValidDownloadLink(it) }
    }
    val totalDownloads = validLinksCount + selectedFiles.size

    // starts from the "Default seeding" setting, keyed so it applies once the setting has loaded
    val defaultSeeding by viewModel.defaultSeedingOption.collectAsState()
    var selectedSeedingOption by rememberSaveable(defaultSeeding) { mutableStateOf(defaultSeeding) }

    val usenetOptions = listOf(
        Res.string.usenet_default,
        Res.string.usenet_none,
        Res.string.usenet_repair,
        Res.string.usenet_repair_unpack,
        Res.string.usenet_repair_unpack_delete
    )
    // index in usenetOptions, which is also the API value
    var selectedUsenetOption by rememberSaveable { mutableIntStateOf(0) }

    var allowZipped by rememberSaveable { mutableStateOf(true) }

    val uploadState by viewModel.uploadState.collectAsState()
    val capabilities by viewModel.capabilities.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(uploadState) {
        if (uploadState is UploadState.Finished) {
            val state = uploadState as UploadState.Finished
            if (state.awaitingSelection > 0) {
                showToast(Res.string.uploads_awaiting_selection.text(state.awaitingSelection))
            }
            if (state.failed == 0) {
                viewModel.resetState()
                onQueued(state.successful)
            } else if (state.successful == 0) {
                snackbarHostState.showSnackbar(Res.string.queued_failed.text(state.errors.firstOrNull().orEmpty()))
            } else {
                snackbarHostState.showSnackbar(Res.string.queued_partial.text(state.successful, state.failed))
            }
        }
    }

    (uploadState as? UploadState.AwaitingSelection)?.let { state ->
        FileSelectionDialog(
            name = state.selection.name,
            files = state.selection.files,
            remaining = state.remaining,
            onConfirm = viewModel::confirmSelection,
            onLater = viewModel::skipSelection,
            onSelectAllRemaining = viewModel::selectAllRemaining,
            onDelete = viewModel::deleteSelection,
        )
    }

    if (uploadState is UploadState.Finished && (uploadState as UploadState.Finished).failed > 0) {
        val state = uploadState as UploadState.Finished
        AlertDialog(
            onDismissRequest = { viewModel.resetState() },
            title = { Text(stringResource(Res.string.upload_report_title)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(stringResource(Res.string.upload_report_successful, state.successful))
                    Text(
                        stringResource(Res.string.upload_report_failed, state.failed),
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    state.errors.forEach { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.resetState() }) {
                    Text(stringResource(Res.string.ok))
                }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            Surface(
                shadowElevation = 8.dp,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onNavigateBack) {
                        Text(stringResource(Res.string.action_cancel))
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Button(
                        onClick = {
                            val validLinks =
                                linkText.split("\\s+".toRegex()).filter { isValidDownloadLink(it) }
                            val passwordValue = password.takeIf { it.isNotBlank() }
                            val seedingInt = selectedSeedingOption.apiValue
                            val usenetInt = selectedUsenetOption

                            coroutineScope.launch(Dispatchers.IO) {
                                val fileData = readPickedFiles(selectedFiles)
                                viewModel.queueDownloads(
                                    links = validLinks,
                                    files = fileData,
                                    password = passwordValue,
                                    seedingOption = seedingInt,
                                    usenetOption = usenetInt,
                                    allowZipped = allowZipped
                                )
                            }
                        },
                        enabled = totalDownloads > 0 && !uploadState.isBusy
                    ) {
                        if (uploadState.isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(stringResource(Res.string.action_add_downloads, totalDownloads))
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {

            // Layout depending on screen size
            if (contentType == NullContentType.DUAL_PANE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LinkInputSection(
                        linkText = linkText,
                        onLinkChange = { linkText = it },
                        modifier = Modifier.weight(1f)
                    )
                    FileInputSection(
                        selectedFiles = selectedFiles,
                        onClick = { openFilePicker() },
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                LinkInputSection(
                    linkText = linkText,
                    onLinkChange = { linkText = it }
                )
                FileInputSection(
                    selectedFiles = selectedFiles,
                    onClick = { openFilePicker() }
                )
            }

            // Password Section
            Column {
                val labelString = buildAnnotatedString {
                    withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(stringResource(Res.string.password_label))
                    }
                    append(" ")
                    withStyle(style = SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                        append(stringResource(Res.string.optional_label))
                    }
                }
                Text(
                    text = labelString,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    placeholder = { Text(stringResource(Res.string.password_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            if (uploadState is UploadState.ResolvingFiles) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(Res.string.file_selection_resolving))
                }
            }

            HorizontalDivider()

            // Advanced Settings Section, only for providers with options
            val hasOptions = capabilities.seedingOptions || capabilities.usenet || capabilities.allowZipOption
            if (hasOptions) Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { advancedExpanded = !advancedExpanded }
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(Res.string.advanced_settings),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        painter = painterResource(if (advancedExpanded) Res.drawable.ic_arrow_drop_up else Res.drawable.ic_arrow_drop_down),
                        contentDescription = "Expand Advanced Settings"
                    )
                }

                AnimatedVisibility(visible = advancedExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        // Seeding Settings
                        if (capabilities.seedingOptions) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(Res.string.seeding_settings),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SeedingOption.entries.forEach { option ->
                                    SelectableOptionCard(
                                        text = stringResource(option.labelRes()),
                                        selected = selectedSeedingOption == option,
                                        onClick = { selectedSeedingOption = option }
                                    )
                                }
                            }
                        }

                        // Usenet Post-Processing
                        if (capabilities.usenet) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(Res.string.usenet_post_processing),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                usenetOptions.forEachIndexed { index, optionRes ->
                                    SelectableOptionCard(
                                        text = stringResource(optionRes),
                                        selected = selectedUsenetOption == index,
                                        onClick = { selectedUsenetOption = index }
                                    )
                                }
                            }
                        }

                        // Allow Zipped Toggle
                        if (capabilities.allowZipOption) Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(Res.string.allow_zipped_downloads),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = allowZipped,
                                onCheckedChange = { allowZipped = it }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LinkInputSection(
    linkText: String,
    onLinkChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(Res.string.link_label),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = { onLinkChange(appendLinkLine(linkText, getClipboardText())) },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_paste),
                    contentDescription = stringResource(Res.string.paste_from_clipboard),
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = { onLinkChange("") },
                enabled = linkText.isNotEmpty(),
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_close),
                    contentDescription = stringResource(Res.string.clear_links),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        OutlinedTextField(
            value = linkText,
            onValueChange = onLinkChange,
            placeholder = { Text(stringResource(Res.string.link_hint)) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 160.dp),
            maxLines = 10
        )
    }
}

@Composable
fun FileInputSection(
    selectedFiles: List<File>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(Res.string.file_label),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        OutlinedCard(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_add),
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(Res.string.file_label),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(Res.string.file_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (selectedFiles.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            selectedFiles.forEach { uri ->
                val fileName = remember(uri) { getFileName(uri) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_file), // Using standard ic_file found earlier
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = fileName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun SelectableOptionCard(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        onClick = onClick,
        modifier = modifier,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            RadioButton(
                selected = selected,
                onClick = null,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
