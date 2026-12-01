package com.github.livingwithhippos.nullseek.ui.settings

import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import com.github.livingwithhippos.nullseek.ui.theme.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.livingwithhippos.nullseek.data.repository.DOWNLOAD_SPEED_LIMITS
import com.github.livingwithhippos.nullseek.data.repository.DownloadSettings
import com.github.livingwithhippos.nullseek.data.repository.MAX_CONCURRENT_DOWNLOADS
import com.github.livingwithhippos.nullseek.platform.pickDirectory
import com.github.livingwithhippos.nullseek.resources.*
import java.io.File
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Default folder, ask every time, simultaneous downloads, speed limit, resume on startup. */
@Composable
internal fun DownloadSettingsCard(
    settings: DownloadSettings,
    onDirectoryChanged: (String?) -> Unit,
    onAskLocationChanged: (Boolean) -> Unit,
    onMaxConcurrentSelected: (Int) -> Unit,
    onSpeedLimitSelected: (Long) -> Unit,
    onResumeOnStartChanged: (Boolean) -> Unit,
) {
    val folderTitle = stringResource(Res.string.download_choose_folder)
    val scope = rememberCoroutineScope()
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.download_settings_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(Res.string.download_settings_folder),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = settings.effectiveDirectory,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            scope.launch {
                                pickDirectory(folderTitle, File(settings.effectiveDirectory))?.let {
                                    onDirectoryChanged(it.absolutePath)
                                }
                            }
                        },
                    ) { Text(stringResource(Res.string.download_settings_folder_change)) }
                    if (settings.directory != null) {
                        TextButton(onClick = { onDirectoryChanged(null) }) {
                            Text(stringResource(Res.string.download_settings_folder_reset))
                        }
                    }
                }
            }

            SwitchRow(
                title = Res.string.download_settings_ask,
                summary = Res.string.download_settings_ask_summary,
                checked = settings.askLocation,
                onCheckedChange = onAskLocationChanged,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            ChoiceSetting(
                title = Res.string.download_settings_concurrent,
                choices = (1..MAX_CONCURRENT_DOWNLOADS).toList(),
                selected = settings.maxConcurrent,
                label = { it.toString() },
                onSelected = onMaxConcurrentSelected,
            )

            ChoiceSetting(
                title = Res.string.download_settings_speed,
                choices = DOWNLOAD_SPEED_LIMITS,
                selected = DOWNLOAD_SPEED_LIMITS.minBy { kotlin.math.abs(it - settings.speedLimit) },
                label = { speedLabel(it) },
                onSelected = onSpeedLimitSelected,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SwitchRow(
                title = Res.string.download_settings_resume,
                summary = Res.string.download_settings_resume_summary,
                checked = settings.resumeOnStart,
                onCheckedChange = onResumeOnStartChanged,
            )
        }
    }
}

@Composable
private fun speedLabel(bytesPerSecond: Long): String =
    if (bytesPerSecond <= 0) {
        stringResource(Res.string.download_settings_unlimited)
    } else {
        stringResource(Res.string.download_settings_speed_value, (bytesPerSecond / (1024 * 1024)).toInt())
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> ChoiceSetting(
    title: StringResource,
    choices: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelected: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = stringResource(title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        var expanded by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        ) {
            OutlinedTextField(
                value = label(selected),
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                choices.forEach { choice ->
                    DropdownMenuItem(
                        text = { Text(label(choice)) },
                        onClick = {
                            expanded = false
                            onSelected(choice)
                        },
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                    )
                }
            }
        }
    }
}
