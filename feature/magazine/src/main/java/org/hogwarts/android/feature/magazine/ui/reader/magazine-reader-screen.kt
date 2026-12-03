package org.hogwarts.android.feature.magazine.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.hogwarts.android.feature.magazine.R
import org.hogwarts.android.feature.magazine.domain.model.IssueDetail
import org.hogwarts.android.feature.magazine.ui.MagazineFormat
import org.hogwarts.android.feature.magazine.ui.components.MagazineErrorBlock
import org.hogwarts.android.feature.magazine.ui.components.MagazineImage
import org.hogwarts.android.feature.magazine.ui.components.MagazineLoading

@Composable
fun MagazineReaderScreen(
    onClose: () -> Unit,
    viewModel: MagazineReaderViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Leaving the screen by any road (close, system back, app to background) sends the position at once.
    DisposableEffect(viewModel) { onDispose { viewModel.flush() } }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.flush() }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        val detail = state.detail
        when {
            state.isLoading -> MagazineLoading()
            detail == null || detail.pages.isEmpty() -> MagazineErrorBlock(viewModel::load, Modifier.align(Alignment.Center))
            else -> ReaderPager(detail, state.startPage, viewModel::onPageSettled, viewModel::onImageError)
        }
        IconButton(
            onClick = { viewModel.flush(); onClose() },
            modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(8.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.5f)),
        ) {
            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.magazine_close), tint = Color.White)
        }
    }
}

/**
 * Full-screen pages. The pager follows the layout direction: in RTL page 1 sits on the start
 * (right) side and "next" is a swipe to the left, like a printed Arabic magazine.
 */
@Composable
private fun BoxScope.ReaderPager(
    detail: IssueDetail,
    startPage: Int,
    onPageSettled: (Int) -> Unit,
    onImageError: () -> Unit,
) {
    val pages = detail.pages
    val pagerState = rememberPagerState(initialPage = startPage) { pages.size }
    var zoomed by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect(onPageSettled)
    }

    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        userScrollEnabled = !zoomed,
        beyondViewportPageCount = 1,
        key = { pages[it].id },
    ) { index ->
        val page = pages[index]
        ZoomablePage(
            isCurrent = pagerState.currentPage == index,
            onZoomed = { zoomed = it },
            modifier = Modifier.fillMaxSize(),
        ) {
            val url = page.imageUrl
            var failed by remember(url) { mutableStateOf(false) }
            when {
                url == null -> PageMessage(R.string.magazine_no_image)
                failed -> PageMessage(R.string.magazine_image_failed)
                else -> MagazineImage(
                    id = page.id,
                    url = url,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.Center,
                    onError = { failed = true; onImageError() },
                )
            }
        }
    }
    PageCounter(pagerState.currentPage, pages.size, Modifier.align(Alignment.TopCenter))
}

@Composable
private fun PageCounter(page: Int, total: Int, modifier: Modifier) {
    val resources = LocalResources.current
    Text(
        stringResource(R.string.magazine_page_of, MagazineFormat.number(resources, page + 1), MagazineFormat.number(resources, total)),
        style = MaterialTheme.typography.labelLarge,
        color = Color.White,
        modifier = modifier.statusBarsPadding().padding(top = 14.dp).clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.5f)).padding(horizontal = 14.dp, vertical = 6.dp),
    )
}

@Composable
private fun PageMessage(res: Int) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(stringResource(res), color = Color.White.copy(alpha = 0.7f))
    }
}
