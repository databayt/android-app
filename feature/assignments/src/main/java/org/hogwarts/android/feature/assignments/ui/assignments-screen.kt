package org.hogwarts.android.feature.assignments.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.hogwarts.android.core.designsystem.component.SkeletonScreen
import org.hogwarts.android.core.designsystem.kit.BadgeVariant
import org.hogwarts.android.core.designsystem.kit.LabelBadge
import org.hogwarts.android.core.designsystem.kit.ListRow
import org.hogwarts.android.core.designsystem.kit.PillButton
import org.hogwarts.android.core.designsystem.kit.PillVariant
import org.hogwarts.android.core.designsystem.locale.currentLocale
import org.hogwarts.android.core.designsystem.theme.HogwartsTheme
import org.hogwarts.android.feature.assignments.R
import org.hogwarts.android.feature.assignments.domain.model.Assignment
import java.time.ZoneId
import java.util.Locale

/**
 * `/assignments`, read-only: a student's own assignments with where each stands, a teacher's or
 * admin's list with how many have been handed in. The shell supplies the header; hand-in stays
 * on the web.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignmentsScreen(
    onOpen: (id: String) -> Unit,
    viewModel: AssignmentsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AssignmentsContent(
        state = state,
        zone = viewModel.zone,
        locale = currentLocale(),
        onOpen = onOpen,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry,
        onLoadMore = viewModel::loadMore,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AssignmentsContent(
    state: AssignmentsUiState,
    zone: ZoneId,
    locale: Locale,
    onOpen: (id: String) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) {
    val colors = HogwartsTheme.colors
    val type = HogwartsTheme.type
    PullToRefreshBox(isRefreshing = state.isRefreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
        when {
            state.isLoading && state.items.isEmpty() -> SkeletonScreen(showHeader = false)
            state.failed -> CenteredMessage {
                Text(stringResource(R.string.assignments_load_failed), style = type.body, color = colors.mutedForeground, textAlign = TextAlign.Center)
                PillButton(stringResource(R.string.assignments_retry), onClick = onRetry, variant = PillVariant.Outline)
            }
            state.items.isEmpty() -> CenteredMessage {
                Text(stringResource(R.string.assignments_empty_title), style = type.section, color = colors.foreground, textAlign = TextAlign.Center)
                Text(stringResource(R.string.assignments_empty_description), style = type.body, color = colors.mutedForeground, textAlign = TextAlign.Center)
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (state.isStale) {
                    item(key = "stale") {
                        Text(
                            stringResource(R.string.assignments_stale),
                            style = type.caption,
                            color = colors.mutedForeground,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                }
                items(state.items, key = { it.id }) { assignment ->
                    AssignmentRow(assignment, zone, locale, onClick = { onOpen(assignment.id) })
                }
                if (state.hasMore) {
                    item(key = "more") {
                        LaunchedEffect(state.items.size) { onLoadMore() }
                        SkeletonScreen(modifier = Modifier.padding(top = 8.dp), itemCount = 2, showHeader = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun AssignmentRow(assignment: Assignment, zone: ZoneId, locale: Locale, onClick: () -> Unit) {
    val due = assignment.dueDate?.let { stringResource(R.string.assignments_due, formatDateTime(it, zone, locale)) }
    val pending = assignment.submission?.isHandedIn != true
    val overdue = assignment.isOverdue && pending && !assignment.isStaffRow
    val subtitle = listOfNotNull(assignment.subjectName, assignment.className).joinToString(" · ").ifEmpty { null }
    ListRow(
        title = assignment.title,
        description = subtitle,
        meta = listOfNotNull(due, if (assignment.isStaffRow) stringResource(R.string.assignments_submissions, assignment.submissionsCount ?: 0) else null)
            .joinToString(" · ").ifEmpty { null },
        badge = {
            when {
                assignment.isStaffRow -> StateBadge(assignment.status)
                overdue -> LabelBadge(stringResource(R.string.assignments_overdue), variant = BadgeVariant.Destructive)
                else -> SubmissionBadge(assignment.submission?.status)
            }
        },
        onClick = onClick,
    )
}

@Composable
private fun CenteredMessage(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) { content() }
}
