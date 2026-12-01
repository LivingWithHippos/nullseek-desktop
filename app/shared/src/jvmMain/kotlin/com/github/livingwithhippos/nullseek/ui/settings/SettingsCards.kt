package com.github.livingwithhippos.nullseek.ui.settings

import org.jetbrains.compose.resources.StringResource

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.github.livingwithhippos.nullseek.BuildConfig
import com.github.livingwithhippos.nullseek.resources.*
import com.github.livingwithhippos.nullseek.core.utils.AppLanguage
import com.github.livingwithhippos.nullseek.core.utils.PRIVACY_POLICY_URL
import com.github.livingwithhippos.nullseek.core.utils.REPOSITORY_URL
import com.github.livingwithhippos.nullseek.data.repository.DownloadZipMode
import com.github.livingwithhippos.nullseek.data.repository.PAGING_LOAD_SIZE_PRESETS
import com.github.livingwithhippos.nullseek.data.repository.SeedingOption
import com.github.livingwithhippos.nullseek.data.repository.ThemeColor
import com.github.livingwithhippos.nullseek.data.repository.ThemeMode
import com.github.livingwithhippos.nullseek.ui.newdownload.labelRes
import com.github.livingwithhippos.nullseek.ui.theme.Button
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.ButtonDefaults
import com.github.livingwithhippos.nullseek.ui.theme.FilterChip
import com.github.livingwithhippos.nullseek.ui.theme.OutlinedButton
import com.github.livingwithhippos.nullseek.ui.theme.TextButton
import com.github.livingwithhippos.nullseek.ui.theme.shouldUseDarkTheme
import com.github.livingwithhippos.nullseek.ui.theme.swatchColor

/** A clickable card that opens another screen. */
@Composable
internal fun NavigationSettingCard(
    title: StringResource,
    summary: StringResource,
    onClick: () -> Unit,
) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                painter = painterResource(Res.drawable.ic_open_in_new),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** Dark mode, theme color and standard font choices. */
@Composable
internal fun ThemeSettingsCard(
    themeMode: ThemeMode,
    onThemeModeSelected: (ThemeMode) -> Unit,
    themeColor: ThemeColor,
    onThemeColorSelected: (ThemeColor) -> Unit,
    useStandardFont: Boolean,
    onUseStandardFontChanged: (Boolean) -> Unit,
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        val resolvedDarkTheme = shouldUseDarkTheme(themeMode)
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(Res.string.theme_preference_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(Res.string.theme_preference_summary),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = stringResource(Res.string.theme_dark_mode_label),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = themeMode == mode,
                        onClick = { onThemeModeSelected(mode) },
                        label = { Text(text = stringResource(mode.labelRes())) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = stringResource(Res.string.theme_color_label),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ThemeColor.entries.forEach { colorOption ->
                    val swatch = colorOption.swatchColor(resolvedDarkTheme)
                    FilterChip(
                        selected = themeColor == colorOption,
                        onClick = { onThemeColorSelected(colorOption) },
                        leadingIcon =
                            if (swatch != null) {
                                {
                                    Box(
                                        modifier =
                                            Modifier
                                                .size(12.dp)
                                                .background(swatch)
                                                .border(
                                                    width = 1.dp,
                                                    color = MaterialTheme.colorScheme.outline,
                                                ),
                                    )
                                }
                            } else {
                                null
                            },
                        label = { Text(text = stringResource(colorOption.labelRes())) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.theme_standard_font_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(Res.string.theme_standard_font_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = useStandardFont,
                    onCheckedChange = onUseStandardFontChanged,
                )
            }
        }
    }
}

/** A card with a title, a summary and a dropdown under them. */
@Composable
private fun DropdownSettingsCard(
    title: StringResource,
    summary: StringResource,
    dropdown: @Composable () -> Unit,
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(summary),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(4.dp))

            dropdown()
        }
    }
}

@Composable
internal fun DownloadFormatSettingsCard(
    mode: DownloadZipMode,
    onModeSelected: (DownloadZipMode) -> Unit,
) {
    DropdownSettingsCard(Res.string.download_zip_preference_title, Res.string.download_zip_preference_summary) {
        DownloadZipModeDropdown(selected = mode, onSelected = onModeSelected)
    }
}

@Composable
internal fun DefaultSeedingSettingsCard(
    option: SeedingOption,
    onOptionSelected: (SeedingOption) -> Unit,
) {
    DropdownSettingsCard(Res.string.default_seeding_title, Res.string.default_seeding_summary) {
        SeedingOptionDropdown(selected = option, onSelected = onOptionSelected)
    }
}

/** A card with a title and summary on the left and a switch on the right. */
@Composable
internal fun SwitchSettingCard(
    title: StringResource,
    summary: StringResource,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
            )
        }
    }
}

/** Page size for the download lists: preset chips plus a free number field. */
@Composable
internal fun PagingLoadSizeSettingsCard(
    pagingLoadSize: Int,
    onPagingLoadSizeSelected: (Int) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var pageSizeInput by rememberSaveable { mutableStateOf(pagingLoadSize.toString()) }

    LaunchedEffect(pagingLoadSize) {
        pageSizeInput = pagingLoadSize.toString()
    }

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(Res.string.paging_load_size_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(Res.string.paging_load_size_summary),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PAGING_LOAD_SIZE_PRESETS.forEach { preset ->
                    FilterChip(
                        selected = pagingLoadSize == preset,
                        onClick = {
                            pageSizeInput = preset.toString()
                            onPagingLoadSizeSelected(preset)
                        },
                        label = { Text(text = preset.toString()) },
                    )
                }
            }

            OutlinedTextField(
                value = pageSizeInput,
                onValueChange = { newValue ->
                    val filtered = newValue.filter { it.isDigit() }
                    pageSizeInput = filtered
                    filtered.toIntOrNull()?.takeIf { it > 0 }?.let { validSize ->
                        onPagingLoadSizeSelected(validSize)
                    }
                },
                label = { Text(text = stringResource(Res.string.paging_load_size_label)) },
                singleLine = true,
                keyboardOptions =
                    KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                keyboardActions =
                    KeyboardActions(
                        onDone = {
                            val parsed = pageSizeInput.toIntOrNull()?.takeIf { it > 0 }
                            if (parsed != null) {
                                onPagingLoadSizeSelected(parsed)
                            } else {
                                pageSizeInput = pagingLoadSize.toString()
                            }
                            focusManager.clearFocus()
                        },
                    ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Create or restore a backup; the restore confirmation dialog is shown by the screen. */
@Composable
internal fun BackupSettingsCard(
    isBusy: Boolean,
    onCreateBackup: () -> Unit,
    onRestoreClick: () -> Unit,
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(Res.string.backup_preference_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(Res.string.backup_preference_summary),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onCreateBackup,
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(text = stringResource(Res.string.backup_create_button))
                }

                OutlinedButton(
                    onClick = onRestoreClick,
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(text = stringResource(Res.string.backup_restore_button))
                }
            }
        }
    }
}

/** Where the app keeps its data, and a reset of the settings. */
@Composable
internal fun DataSettingsCard(
    dataDirectory: String,
    onOpenFolder: () -> Unit,
    onResetClick: () -> Unit,
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(Res.string.data_preference_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(Res.string.data_preference_summary),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // selectable, so the path can be copied
            SelectionContainer {
                Text(text = dataDirectory, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenFolder,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(text = stringResource(Res.string.data_open_folder))
                }
                OutlinedButton(
                    onClick = onResetClick,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(text = stringResource(Res.string.data_reset_settings))
                }
            }
        }
    }
}

/** App version, an invitation to contribute and the privacy policy link. */
@Composable
internal fun AboutSettingsCard() {
    val uriHandler = LocalUriHandler.current
    // openUri throws when no app can handle the link
    val openLink: (String) -> Unit = { url -> runCatching { uriHandler.openUri(url) } }

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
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
                    text = stringResource(Res.string.about_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = stringResource(Res.string.about_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(Res.string.about_contribute),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(4.dp))

            OutlinedButton(
                onClick = { openLink(REPOSITORY_URL) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(Res.string.about_open_repository))
                Spacer(modifier = Modifier.size(8.dp))
                Icon(
                    painter = painterResource(Res.drawable.ic_open_in_new),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
            TextButton(
                onClick = { openLink(PRIVACY_POLICY_URL) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(Res.string.about_privacy_policy))
            }
        }
    }
}

@Composable
internal fun DonationSettingsCard() {
    val uriHandler = LocalUriHandler.current
    // openUri throws when no app can handle the link
    val openLink: (String) -> Unit = { url -> runCatching { uriHandler.openUri(url) } }

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_favorite),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(Res.string.donate_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = stringResource(Res.string.donate_summary),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(Res.string.donate_github_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { openLink(BuildConfig.DONATE_KOFI_URL) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(text = stringResource(Res.string.donate_kofi_button))
                    Spacer(modifier = Modifier.size(8.dp))
                    Icon(
                        painter = painterResource(Res.drawable.ic_open_in_new),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }

                OutlinedButton(
                    onClick = { openLink(BuildConfig.DONATE_GITHUB_URL) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(text = stringResource(Res.string.donate_github_button))
                    Spacer(modifier = Modifier.size(8.dp))
                    Icon(
                        painter = painterResource(Res.drawable.ic_open_in_new),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}


@Composable
private fun DownloadZipModeDropdown(
    selected: DownloadZipMode,
    onSelected: (DownloadZipMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = stringResource(selected.labelRes()),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DOWNLOAD_ZIP_MODE_ORDER.forEach { mode ->
                DropdownMenuItem(
                    text = { Text(text = stringResource(mode.labelRes())) },
                    onClick = {
                        expanded = false
                        onSelected(mode)
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

/** Follow system, English or Italian; choosing one recreates the screen in that language. */
@Composable
internal fun LanguageSettingsCard() {
    var language by remember { mutableStateOf(AppLanguage.current()) }
    var expanded by remember { mutableStateOf(false) }
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(Res.string.language_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(Res.string.language_summary),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = it },
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = stringResource(language.labelRes),
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                ) {
                    AppLanguage.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(text = stringResource(option.labelRes)) },
                            onClick = {
                                expanded = false
                                if (option != language) {
                                    language = option
                                    option.apply()
                                }
                            },
                            contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SeedingOptionDropdown(
    selected: SeedingOption,
    onSelected: (SeedingOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = stringResource(selected.labelRes()),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            SeedingOption.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(text = stringResource(option.labelRes())) },
                    onClick = {
                        expanded = false
                        onSelected(option)
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

private val DOWNLOAD_ZIP_MODE_ORDER =
    listOf(
        DownloadZipMode.ASK,
        DownloadZipMode.ZIP,
        DownloadZipMode.ZIP_NON_MEDIA,
        DownloadZipMode.UNCOMPRESSED,
    )

private fun DownloadZipMode.labelRes(): StringResource =
    when (this) {
        DownloadZipMode.ASK -> Res.string.download_zip_preference_ask
        DownloadZipMode.ZIP -> Res.string.download_zip_preference_zip
        DownloadZipMode.ZIP_NON_MEDIA -> Res.string.download_zip_preference_zip_non_media
        DownloadZipMode.UNCOMPRESSED -> Res.string.download_zip_preference_uncompressed
    }

private fun ThemeMode.labelRes(): StringResource =
    when (this) {
        ThemeMode.SYSTEM -> Res.string.theme_mode_system
        ThemeMode.LIGHT -> Res.string.theme_mode_light
        ThemeMode.DARK -> Res.string.theme_mode_dark
        ThemeMode.AMOLED -> Res.string.theme_mode_amoled
    }

private fun ThemeColor.labelRes(): StringResource =
    when (this) {
        ThemeColor.SYSTEM -> Res.string.theme_color_system
        ThemeColor.PURPLE -> Res.string.theme_color_purple
        ThemeColor.BLUE -> Res.string.theme_color_blue
        ThemeColor.TEAL -> Res.string.theme_color_teal
        ThemeColor.GREEN -> Res.string.theme_color_green
        ThemeColor.ORANGE -> Res.string.theme_color_orange
        ThemeColor.RED -> Res.string.theme_color_red
        ThemeColor.TORBOX -> Res.string.theme_color_torbox
    }

