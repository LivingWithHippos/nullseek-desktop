package com.github.livingwithhippos.nullseek.ui.lists.web

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.github.livingwithhippos.nullseek.core.domain.DebridDownload
import com.github.livingwithhippos.nullseek.ui.lists.detail.HosterDetailScreen
import com.github.livingwithhippos.nullseek.ui.utils.NullContentType
import com.github.livingwithhippos.nullseek.ui.utils.NullNavigationType
import org.koin.compose.viewmodel.koinViewModel

/** The details of a web (hoster) download. */
@Composable
fun WebDownloadDetailScreen(
    modifier: Modifier = Modifier,
    contentType: NullContentType,
    navigationType: NullNavigationType,
    webDownload: DebridDownload,
    closeDetails: () -> Unit,
    viewModel: WebDownloadDetailViewModel = koinViewModel(),
) {
    HosterDetailScreen(
        item = webDownload,
        closeDetails = closeDetails,
        viewModel = viewModel,
        modifier = modifier,
    )
}
