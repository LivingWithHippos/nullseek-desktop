package com.github.livingwithhippos.nullseek.ui.utils

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextOverflow
import com.github.livingwithhippos.nullseek.resources.Res
import com.github.livingwithhippos.nullseek.resources.back
import org.jetbrains.compose.resources.stringResource

/**
 * The top bar of a details screen: a back arrow, the item name and the actions on the item.
 * Escape and the mouse back button do the same as the arrow.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailTopBar(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        title = { Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
            val description = stringResource(Res.string.back)
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = description)
            }
        },
        actions = actions,
    )
}
