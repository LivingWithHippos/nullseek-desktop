package com.github.livingwithhippos.nullseek.ui.lists.usenet

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.github.livingwithhippos.nullseek.core.domain.DebridDownload
import com.github.livingwithhippos.nullseek.ui.lists.detail.HosterDetailScreen
import com.github.livingwithhippos.nullseek.ui.utils.NullContentType
import com.github.livingwithhippos.nullseek.ui.utils.NullNavigationType
import org.koin.compose.viewmodel.koinViewModel

/** The details of a usenet download. */
@Composable
fun UsenetDetailScreen(
    modifier: Modifier = Modifier,
    contentType: NullContentType,
    navigationType: NullNavigationType,
    item: DebridDownload,
    closeDetails: () -> Unit,
    viewModel: UsenetDetailViewModel = koinViewModel(),
) {
    HosterDetailScreen(
        item = item,
        closeDetails = closeDetails,
        viewModel = viewModel,
        modifier = modifier,
    )
}
