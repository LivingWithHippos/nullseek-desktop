package com.github.livingwithhippos.nullseek.ui.utils

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.github.livingwithhippos.nullseek.resources.*
import com.github.livingwithhippos.nullseek.ui.lists.SelectionReport
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** "5 selected · 2 hidden by filters" and, under it, "3 videos, 1 audio, 1 other". */
@Composable
fun SelectionReportText(
    report: SelectionReport,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        val count =
            buildString {
                append(stringResource(Res.string.selection_count, report.selected))
                if (report.hidden > 0) append(" · ").append(stringResource(Res.string.selection_hidden, report.hidden))
            }
        Text(text = count, style = MaterialTheme.typography.labelMedium)
        val parts =
            listOf(
                categoryText(report.videos, Res.string.selection_video_one, Res.string.selection_video_many),
                categoryText(report.audio, Res.string.selection_audio_one, Res.string.selection_audio_many),
                categoryText(report.subtitles, Res.string.selection_subtitle_one, Res.string.selection_subtitle_many),
                categoryText(report.others, Res.string.selection_other_one, Res.string.selection_other_many),
            ).filterNotNull()
        if (parts.isNotEmpty()) {
            Text(
                text = parts.joinToString(", "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun categoryText(
    count: Int,
    one: StringResource,
    many: StringResource,
): String? =
    when (count) {
        0 -> null
        1 -> stringResource(one)
        else -> stringResource(many, count)
    }
