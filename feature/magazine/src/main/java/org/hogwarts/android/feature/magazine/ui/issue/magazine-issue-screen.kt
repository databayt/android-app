package org.hogwarts.android.feature.magazine.ui.issue

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.hogwarts.android.feature.magazine.R
import org.hogwarts.android.feature.magazine.domain.model.IssueDetail
import org.hogwarts.android.feature.magazine.domain.model.IssuePage
import org.hogwarts.android.feature.magazine.domain.model.PageKind
import org.hogwarts.android.feature.magazine.domain.pages.MagazinePages
import org.hogwarts.android.feature.magazine.ui.MagazineFormat
import org.hogwarts.android.feature.magazine.ui.MagazineTones
import org.hogwarts.android.feature.magazine.ui.components.MagazineCover
import org.hogwarts.android.feature.magazine.ui.components.MagazineErrorBlock
import org.hogwarts.android.feature.magazine.ui.components.MagazineImage
import org.hogwarts.android.feature.magazine.ui.components.MagazineLoading

@Composable
fun MagazineIssueScreen(
    onBack: () -> Unit,
    onOpenReader: (issueId: String, page: Int) -> Unit,
    viewModel: MagazineIssueViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lang = if (LocalConfiguration.current.locales[0].language == "ar") "ar" else "en"
    MagazineIssueContent(
        state = state,
        onBack = onBack,
        onOpenReader = onOpenReader,
        onShare = { title ->
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "$title - ${viewModel.shareUrl(lang)}")
            }
            context.startActivity(Intent.createChooser(send, null))
        },
        onOpenPdf = { url ->
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (_: ActivityNotFoundException) {
                // No browser or PDF viewer installed: nothing sensible to open.
            }
        },
        onRetry = viewModel::load,
    )
}

/**
 * The issue home: a hero tinted with the issue's accent, three stat tiles (pages, games, sections),
 * «استكشف العدد» page cards, the editor's letter, and share + PDF.
 */
@Composable
fun MagazineIssueContent(
    state: MagazineIssueUiState,
    onBack: () -> Unit,
    onOpenReader: (issueId: String, page: Int) -> Unit,
    onShare: (title: String) -> Unit,
    onOpenPdf: (url: String) -> Unit,
    onRetry: () -> Unit,
) {
    val detail = state.detail
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when {
            state.isLoading -> MagazineLoading()
            detail == null -> MagazineErrorBlock(onRetry, Modifier.align(Alignment.Center))
            else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp)) {
                item { IssueHero(detail, onOpenReader) }
                item { StatsRow(detail) }
                item {
                    Text(
                        stringResource(R.string.magazine_explore),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    )
                }
                items(detail.pages, key = { it.id }) { page ->
                    PageCard(detail, page) { onOpenReader(detail.issue.id, page.order) }
                }
                detail.editorLetter?.takeIf { it.isNotBlank() }?.let { letter -> item { EditorLetter(letter) } }
                item { Actions(detail, onShare, onOpenPdf) }
            }
        }
        IconButton(
            onClick = onBack,
            modifier = Modifier.statusBarsPadding().padding(8.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.25f)),
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.magazine_back), tint = Color.White)
        }
    }
}

@Composable
private fun IssueHero(detail: IssueDetail, onOpenReader: (String, Int) -> Unit) {
    val resources = LocalResources.current
    val issue = detail.issue
    Column(
        Modifier.fillMaxWidth().background(MagazineFormat.accent(issue.accentColor)).statusBarsPadding().padding(horizontal = 20.dp).padding(top = 56.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MagazineCover(issue.id, issue.coverUrl, issue.accentColor, Modifier.fillMaxWidth(0.55f).widthIn(max = 240.dp).aspectRatio(3f / 4f), corner = 14.dp)
        val meta = listOf(
            stringResource(R.string.magazine_issue_number, MagazineFormat.number(resources, issue.number)),
            MagazineFormat.relativeTime(resources, issue.publishedAt),
        ).filter { it.isNotBlank() }.joinToString(" · ")
        Text(meta, style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
        Text(
            issue.title,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        if (detail.pages.isNotEmpty()) {
            Button(
                onClick = { onOpenReader(issue.id, MagazinePages.RESUME) },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
            ) {
                Text(stringResource(if (issue.isRead) R.string.magazine_continue else R.string.magazine_read))
            }
        }
    }
}

@Composable
private fun StatsRow(detail: IssueDetail) {
    val resources = LocalResources.current
    val stats = MagazinePages.stats(detail.pages)
    Row(Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StatTile(MagazineFormat.number(resources, stats.pageCount), stringResource(R.string.magazine_stats_pages), MagazineTones.Yellow, Modifier.weight(1f))
        StatTile(MagazineFormat.number(resources, stats.gameCount), stringResource(R.string.magazine_stats_games), MagazineTones.Blue, Modifier.weight(1f))
        StatTile(MagazineFormat.number(resources, stats.sectionCount), stringResource(R.string.magazine_stats_sections), MagazineTones.Green, Modifier.weight(1f))
    }
}

@Composable
private fun StatTile(value: String, label: String, tone: Color, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(tone).padding(vertical = 18.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold), color = MagazineTones.OnTile)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MagazineTones.OnTile, textAlign = TextAlign.Center)
    }
}

@Composable
private fun PageCard(detail: IssueDetail, page: IssuePage, onOpen: () -> Unit) {
    val resources = LocalResources.current
    val accent = MagazineFormat.accent(detail.issue.accentColor)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f).background(accent).clickable(onClick = onOpen)) {
            page.imageUrl?.let { MagazineImage(page.id, it, Modifier.fillMaxSize()) }
            Row(Modifier.align(Alignment.TopStart).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                page.section?.takeIf { it.isNotBlank() }?.let { Chip(it) }
                if (page.kind == PageKind.GAME) Chip(stringResource(R.string.magazine_game))
            }
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                page.title?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.magazine_page_label, MagazineFormat.number(resources, page.order + 1)),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            page.summary?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Button(
                onClick = onOpen,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.inverseSurface, contentColor = MaterialTheme.colorScheme.inverseOnSurface),
            ) { Text(stringResource(R.string.magazine_view_page)) }
        }
    }
}

@Composable
private fun Chip(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)).padding(horizontal = 12.dp, vertical = 4.dp),
    )
}

@Composable
private fun EditorLetter(letter: String) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp).clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.inverseSurface).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(R.string.magazine_letter), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = MaterialTheme.colorScheme.inverseOnSurface)
        Text(letter, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.9f))
    }
}

@Composable
private fun Actions(detail: IssueDetail, onShare: (String) -> Unit, onOpenPdf: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = { onShare(detail.issue.title) }) {
            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text(stringResource(R.string.magazine_share))
        }
        detail.pdfUrl?.let { url ->
            OutlinedButton(onClick = { onOpenPdf(url) }) {
                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.magazine_download_pdf))
            }
        }
    }
}
