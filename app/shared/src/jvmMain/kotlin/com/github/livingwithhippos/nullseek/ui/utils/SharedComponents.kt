package com.github.livingwithhippos.nullseek.ui.utils

import org.jetbrains.compose.resources.DrawableResource

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.github.livingwithhippos.nullseek.resources.*
import com.github.livingwithhippos.nullseek.ui.theme.CustomTypography
import com.github.livingwithhippos.nullseek.ui.theme.FilterChip
import com.github.livingwithhippos.nullseek.ui.theme.NullSeekTheme
import com.github.livingwithhippos.nullseek.ui.theme.OutlinedIconButton
import com.github.livingwithhippos.nullseek.utils.FileTypeCategory
import com.github.livingwithhippos.nullseek.utils.setClipboardText

@Composable
fun CardStat(
    titles: List<String>,
    description: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        titles.forEach { title ->
            Text(text = title, style = MaterialTheme.typography.bodySmall)
        }
        Text(
            text = description,
            style = CustomTypography.cardBoldValue,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
fun CopyButton(
    text: String?,
    description: String,
    modifier: Modifier = Modifier,
    customIcon: DrawableResource? = null,
) {
    if (text == null) return

    OutlinedIconButton(
        onClick = {
            setClipboardText(text)
        },
        modifier = modifier,
        border = ButtonDefaults.outlinedButtonBorder(),
        colors =
            IconButtonDefaults.outlinedIconButtonVibrantColors(
                contentColor = MaterialTheme.colorScheme.primary,
            ),
    ) {
        Icon(
            painter = painterResource(customIcon ?: Res.drawable.ic_copy),
            contentDescription = description,
        )
    }
}

@Composable
fun IconText(
    text: String,
    icon: DrawableResource,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier
                .padding(end = 4.dp)
                .size(24.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun CachedTag(modifier: Modifier = Modifier) {

    Surface(
        shape = RoundedCornerShape(0.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = modifier,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_check),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = stringResource(Res.string.cached),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
fun FileTypeBadge(
    category: FileTypeCategory,
    modifier: Modifier = Modifier,
) {
    val labelRes =
        when (category) {
            FileTypeCategory.VIDEO -> Res.string.file_type_video
            FileTypeCategory.AUDIO -> Res.string.file_type_audio
            FileTypeCategory.DOCUMENT -> Res.string.file_type_document
            FileTypeCategory.BOOK -> Res.string.file_type_book
            FileTypeCategory.ARCHIVE -> Res.string.file_type_archive
            FileTypeCategory.SUBTITLE -> Res.string.file_type_subtitle
            FileTypeCategory.EXECUTABLE -> Res.string.file_type_executable
        }

    Surface(
        shape = RoundedCornerShape(0.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = modifier,
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
@Preview
fun SharedComponentsPreview() {
    NullSeekTheme {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                CardStat(titles = listOf("Seeds", "Total"), description = "123")
                CopyButton(text = "Sample Text", description = "Copy Sample Text")
                IconText(text = "Sample Text", icon = Res.drawable.ic_magnet)
                CachedTag()
                FileTypeBadge(category = FileTypeCategory.VIDEO)
            }
        }
    }
}