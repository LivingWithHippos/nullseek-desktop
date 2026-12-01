package com.github.livingwithhippos.nullseek.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.livingwithhippos.nullseek.core.data.network.DohProvider
import com.github.livingwithhippos.nullseek.core.data.network.DohSettings
import com.github.livingwithhippos.nullseek.core.data.network.isValidDohUrl
import com.github.livingwithhippos.nullseek.resources.*
import org.jetbrains.compose.resources.stringResource

/** DNS over HTTPS: off, a known server or one typed by the user. */
@Composable
internal fun DnsSettingsCard(
    settings: DohSettings,
    onSettingsChanged: (DohSettings) -> Unit,
) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.doh_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(Res.string.doh_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ChoiceSetting(
                title = Res.string.doh_server,
                choices = DohProvider.entries,
                selected = settings.provider,
                label = { providerLabel(it) },
                onSelected = { onSettingsChanged(settings.copy(provider = it)) },
            )
            if (settings.provider == DohProvider.CUSTOM) {
                var text by remember(settings.customUrl) { mutableStateOf(settings.customUrl) }
                val valid = isValidDohUrl(text)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text(stringResource(Res.string.doh_custom_url)) },
                    placeholder = { Text("https://dns.example.com/dns-query") },
                    isError = text.isNotBlank() && !valid,
                    supportingText = {
                        if (text.isNotBlank() && !valid) {
                            Text(stringResource(Res.string.doh_custom_url_invalid))
                        } else if (!isValidDohUrl(settings.customUrl)) {
                            Text(stringResource(Res.string.doh_custom_url_unset))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(
                        onClick = { onSettingsChanged(settings.copy(customUrl = text.trim())) },
                        enabled = valid && text.trim() != settings.customUrl,
                    ) { Text(stringResource(Res.string.save)) }
                }
            }
            Text(
                text = stringResource(Res.string.doh_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun providerLabel(provider: DohProvider): String =
    stringResource(
        when (provider) {
            DohProvider.OFF -> Res.string.doh_off
            DohProvider.CLOUDFLARE -> Res.string.doh_cloudflare
            DohProvider.GOOGLE -> Res.string.doh_google
            DohProvider.QUAD9 -> Res.string.doh_quad9
            DohProvider.CUSTOM -> Res.string.doh_custom
        },
    )
