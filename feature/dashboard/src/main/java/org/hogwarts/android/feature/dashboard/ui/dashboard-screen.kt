package org.hogwarts.android.feature.dashboard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.hogwarts.android.core.designsystem.component.SkeletonScreen
import org.hogwarts.android.core.designsystem.kit.PillButton
import org.hogwarts.android.core.designsystem.kit.PillVariant
import org.hogwarts.android.core.designsystem.theme.HogwartsTheme
import org.hogwarts.android.core.data.tenant.UserRole
import org.hogwarts.android.feature.dashboard.R
import org.hogwarts.android.feature.dashboard.data.remote.NextActionDto
import org.hogwarts.android.feature.dashboard.ui.components.HomeBlock
import org.hogwarts.android.feature.dashboard.ui.components.NextActionBanner
import org.hogwarts.android.feature.dashboard.ui.components.NotificationOffBanner
import org.hogwarts.android.feature.dashboard.ui.components.NotificationPromptSheet
import org.hogwarts.android.feature.dashboard.ui.components.rememberNotificationPermissionRequest
import org.hogwarts.android.feature.dashboard.ui.components.QuickActions
import org.hogwarts.android.feature.dashboard.ui.components.AnalysisEntry
import org.hogwarts.android.feature.dashboard.ui.components.ReadinessEntry
import org.hogwarts.android.feature.dashboard.ui.components.RoleSections
import org.hogwarts.android.feature.dashboard.ui.components.TodayTimetable

/**
 * The phone dashboard — mirrors hogwarts `dashboard/content.tsx` below `md`:
 * home block, next action, today's classes, quick actions, then the role's
 * own dashboard, 24dp apart on a 16dp gutter. The platform header and Menu
 * come from the app shell.
 *
 * The role's own dashboard sits under the quick actions: resource usage, then
 * invoice history, both from the `sections` fetch. The web's chart section is
 * deliberately NOT ported: it draws invented placeholder figures
 * (`chart-section.tsx`: "TODO: Replace with real data") and the mobile API
 * returns no chart data, so the app never shows a number it cannot back.
 */
@Composable
fun DashboardScreen(
    onOpenHref: (href: String) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Back in the foreground (app switch, screen on): look for fresh data.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }

    // Notifications: re-read the system state on every resume; ask once, with a reason.
    val notifications = hiltViewModel<NotificationPermissionViewModel>()
    val notifState by notifications.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { notifications.onResume() }
    val requestPermission = rememberNotificationPermissionRequest(notifications::onPermissionResult)
    if (notifState.showPrompt) {
        NotificationPromptSheet(
            onAllow = {
                notifications.onAllowTapped()
                requestPermission()
            },
            onLater = notifications::onLater,
        )
    }

    // The "off" strip scrolls away with the page instead of pinning the top of every scroll position.
    DashboardContent(
        state = state,
        onOpenHref = onOpenHref,
        onAcknowledge = viewModel::acknowledge,
        onRefresh = viewModel::refresh,
        modifier = Modifier.fillMaxSize(),
        header = {
            if (notifState.showBanner) {
                NotificationOffBanner(
                    status = notifState.status,
                    onOpenSettings = notifications::openSettings,
                )
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardContent(
    state: DashboardUiState,
    onOpenHref: (href: String) -> Unit,
    onAcknowledge: (NextActionDto) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit = {},
) {
    val colors = HogwartsTheme.colors
    val type = HogwartsTheme.type
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            header()
            // Only over content that is on screen: with no data the error block below speaks for itself.
            if (state.data != null) {
                when (state.notice) {
                    RefreshNotice.Offline ->
                        Text(stringResource(R.string.dash_offline), style = type.caption, color = colors.mutedForeground)
                    RefreshNotice.CouldNotRefresh ->
                        Text(stringResource(R.string.dash_refresh_failed), style = type.caption, color = colors.mutedForeground)
                    RefreshNotice.None -> Unit
                }
            }

            HomeBlock(eventsToday = state.data?.eventsToday, onOpen = onOpenHref)

            val data = state.data
            if (data == null) {
                if (state.isLoading) {
                    SkeletonScreen(
                        modifier = Modifier.height(420.dp),
                        itemCount = 4,
                        showHeader = false,
                    )
                } else if (state.error != null) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.dash_error), style = type.body, color = colors.mutedForeground)
                        Box(Modifier.padding(top = 12.dp)) {
                            PillButton(stringResource(R.string.dash_retry), onClick = onRefresh, variant = PillVariant.Muted)
                        }
                    }
                }
                return@Column
            }

            NextActionBanner(actions = state.nextActions, onOpen = onOpenHref, onAcknowledge = onAcknowledge)
            TodayTimetable(
                timetable = data.todayTimetable,
                role = state.role,
                weekday = state.weekday,
                onOpenTimetable = { onOpenHref("/timetable") },
            )
            QuickActions(actions = data.quickActions, onOpen = onOpenHref)
            if (data.canViewReadiness || state.role == UserRole.ADMIN || state.role == UserRole.DEVELOPER) {
                ReadinessEntry(onClick = { onOpenHref("/readiness") })
            }
            if (data.canViewAnalysis || state.role == UserRole.ADMIN || state.role == UserRole.DEVELOPER) {
                AnalysisEntry(onClick = { onOpenHref("/school/analysis") })
            }
            state.sections?.let { sections ->
                RoleSections(role = state.role, resources = sections.resourceUsage, invoices = sections.invoices)
            }
        }
    }
}
