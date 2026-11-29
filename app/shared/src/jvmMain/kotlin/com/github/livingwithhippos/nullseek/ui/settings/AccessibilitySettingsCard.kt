package com.github.livingwithhippos.nullseek.ui.settings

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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.livingwithhippos.nullseek.data.repository.AccessibilitySettings
import com.github.livingwithhippos.nullseek.data.repository.TEXT_SCALE_STEPS
import com.github.livingwithhippos.nullseek.data.repository.UI_ZOOM_STEPS
import com.github.livingwithhippos.nullseek.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/** Text size, interface zoom, high contrast and reduce motion. */
@Composable
internal fun AccessibilitySettingsCard(
    settings: AccessibilitySettings,
    onTextScaleSelected: (Float) -> Unit,
    onUiZoomSelected: (Float) -> Unit,
    onHighContrastChanged: (Boolean) -> Unit,
    onReduceMotionChanged: (Boolean) -> Unit,
) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(Res.string.accessibility_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(Res.string.accessibility_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            ScaleSetting(
                title = Res.string.text_size_title,
                summary = Res.string.text_size_summary,
                steps = TEXT_SCALE_STEPS,
                selected = settings.textScale,
                onSelected = onTextScaleSelected,
            )
            Text(
                text = stringResource(Res.string.accessibility_preview_text),
                style = MaterialTheme.typography.bodyLarge,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            ScaleSetting(
                title = Res.string.ui_zoom_title,
                summary = Res.string.ui_zoom_summary,
                steps = UI_ZOOM_STEPS,
                selected = settings.uiZoom,
                onSelected = onUiZoomSelected,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SwitchRow(
                title = Res.string.high_contrast_title,
                summary = Res.string.high_contrast_summary,
                checked = settings.highContrast,
                onCheckedChange = onHighContrastChanged,
            )
            SwitchRow(
                title = Res.string.reduce_motion_title,
                summary = Res.string.reduce_motion_summary,
                checked = settings.reduceMotion,
                onCheckedChange = onReduceMotionChanged,
            )
        }
    }
}

@Composable
private fun percentLabel(value: Float): String = stringResource(Res.string.percent_value, (value * 100).roundToInt().toString())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScaleSetting(
    title: StringResource,
    summary: StringResource,
    steps: List<Float>,
    selected: Float,
    onSelected: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = stringResource(title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
            text = stringResource(summary),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        var expanded by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        ) {
            OutlinedTextField(
                value = percentLabel(selected),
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
                steps.forEach { step ->
                    DropdownMenuItem(
                        text = { Text(text = percentLabel(step)) },
                        onClick = {
                            expanded = false
                            onSelected(step)
                        },
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                    )
                }
            }
        }
    }
}

@Composable
internal fun SwitchRow(
    title: StringResource,
    summary: StringResource,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = stringResource(title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                text = stringResource(summary),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
