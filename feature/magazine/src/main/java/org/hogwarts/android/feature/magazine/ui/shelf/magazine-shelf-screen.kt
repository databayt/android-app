package org.hogwarts.android.feature.magazine.ui.shelf

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.hogwarts.android.feature.magazine.R
import org.hogwarts.android.feature.magazine.domain.model.IssueSummary
import org.hogwarts.android.feature.magazine.ui.MagazineFormat
import org.hogwarts.android.feature.magazine.ui.components.MagazineCover
import org.hogwarts.android.feature.magazine.ui.components.MagazineErrorBlock
import org.hogwarts.android.feature.magazine.ui.components.MagazineLoading

@Composable
fun MagazineShelfScreen(
    onBack: () -> Unit,
    onOpenIssue: (issueId: String) -> Unit,
    viewModel: MagazineShelfViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    MagazineShelfContent(state, onBack, onOpenIssue, viewModel::load)
}

/** The shelf: a large «المجلة», the latest issue as a hero card, then a 2-column grid of older covers. */
@Composable
fun MagazineShelfContent(
    state: MagazineShelfUiState,
    onBack: () -> Unit,
    onOpenIssue: (issueId: String) -> Unit,
    onRetry: () -> Unit,
) {
    val latest = state.latest
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when {
            state.isLoading -> MagazineLoading()
            state.failed -> MagazineErrorBlock(onRetry, Modifier.align(Alignment.Center))
            latest == null -> Text(
                stringResource(R.string.magazine_empty),
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 72.dp, bottom = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        stringResource(R.string.magazine_title),
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                    )
                }
                item(span = { GridItemSpan(maxLineSpan) }) { LatestHero(latest, onOpenIssue) }
                if (state.archive.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            stringResource(R.string.magazine_archive),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    items(state.archive, key = { it.id }) { issue -> ArchiveCard(issue, onOpenIssue) }
                }
            }
        }
        IconButton(
            onClick = onBack,
            modifier = Modifier.statusBarsPadding().padding(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.magazine_back))
        }
    }
}

@Composable
private fun LatestHero(issue: IssueSummary, onOpen: (String) -> Unit) {
    val resources = LocalResources.current
    val accent = MagazineFormat.accent(issue.accentColor)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).clickable { onOpen(issue.id) },
    ) {
        MagazineCover(issue.id, issue.coverUrl, issue.accentColor, Modifier.fillMaxWidth().aspectRatio(4f / 3f), corner = 0.dp)
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val meta = listOf(
                stringResource(R.string.magazine_issue_number, MagazineFormat.number(resources, issue.number)),
                MagazineFormat.relativeTime(resources, issue.publishedAt),
            ).filter { it.isNotBlank() }.joinToString(" · ")
            Text(meta, style = MaterialTheme.typography.labelLarge, color = accent)
            Text(issue.title, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.size(6.dp))
            Button(
                onClick = { onOpen(issue.id) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.inverseSurface, contentColor = MaterialTheme.colorScheme.inverseOnSurface),
            ) {
                Text(stringResource(if (issue.isRead) R.string.magazine_continue else R.string.magazine_read))
            }
        }
    }
}

@Composable
private fun ArchiveCard(issue: IssueSummary, onOpen: (String) -> Unit) {
    val resources = LocalResources.current
    Column(Modifier.clickable { onOpen(issue.id) }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box {
            MagazineCover(issue.id, issue.coverUrl, issue.accentColor, Modifier.fillMaxWidth().aspectRatio(3f / 4f), corner = 16.dp)
            if (!issue.isRead) {
                Box(
                    Modifier.align(Alignment.TopStart).padding(10.dp).size(12.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                )
            }
        }
        Text(
            stringResource(R.string.magazine_issue_number, MagazineFormat.number(resources, issue.number)),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        )
        Text(
            MagazineFormat.relativeTime(resources, issue.publishedAt),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
