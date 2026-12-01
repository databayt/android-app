package org.hogwarts.android.feature.assignments.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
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
import org.hogwarts.android.core.designsystem.kit.SectionHeader
import org.hogwarts.android.core.designsystem.locale.currentLocale
import org.hogwarts.android.core.designsystem.theme.HogwartsTheme
import org.hogwarts.android.feature.assignments.R
import org.hogwarts.android.feature.assignments.data.repository.PickedFile
import org.hogwarts.android.feature.assignments.domain.model.Assignment
import org.hogwarts.android.feature.assignments.domain.model.Attachment
import java.time.ZoneId
import java.util.Locale

/** `/assignments/<id>`, read-only: the brief, its files, and — for a student — their hand-in and grade. */
@Composable
fun AssignmentDetailScreen(viewModel: AssignmentDetailViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = HogwartsTheme.colors
    when (val s = state) {
        AssignmentDetailState.Loading -> SkeletonScreen(showHeader = true, showAvatars = false)
        AssignmentDetailState.Failed -> Column(
            Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            Text(stringResource(R.string.assignments_load_failed), style = HogwartsTheme.type.body, color = colors.mutedForeground, textAlign = TextAlign.Center)
            PillButton(stringResource(R.string.assignments_retry), onClick = viewModel::retry, variant = PillVariant.Outline)
        }
        is AssignmentDetailState.Ready -> {
            val form by viewModel.form.collectAsStateWithLifecycle()
            AssignmentDetailContent(
                assignment = s.assignment,
                zone = viewModel.zone,
                locale = currentLocale(),
                form = form,
                onContent = viewModel::setContent,
                onFiles = viewModel::addFiles,
                onRemove = viewModel::removeFile,
                onSubmit = viewModel::submit,
            )
        }
    }
}

@Composable
internal fun AssignmentDetailContent(
    assignment: Assignment,
    zone: ZoneId,
    locale: Locale,
    form: SubmitFormState = SubmitFormState(),
    onContent: (String) -> Unit = {},
    onFiles: (List<String>) -> Unit = {},
    onRemove: (PickedFile) -> Unit = {},
    onSubmit: () -> Unit = {},
) {
    val colors = HogwartsTheme.colors
    val type = HogwartsTheme.type
    val uriHandler = LocalUriHandler.current
    val submission = assignment.submission
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(assignment.title, style = type.section, color = colors.foreground)
            val subtitle = listOfNotNull(assignment.subjectName, assignment.className).joinToString(" · ")
            if (subtitle.isNotEmpty()) Text(subtitle, style = type.body, color = colors.mutedForeground)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                assignment.dueDate?.let {
                    Text(stringResource(R.string.assignments_due, formatDateTime(it, zone, locale)), style = type.body, color = colors.foreground)
                }
                Text(
                    stringResource(R.string.assignments_points, formatPoints(assignment.totalPoints)),
                    style = type.caption,
                    color = colors.mutedForeground,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LabelBadge(typeLabel(assignment.type), variant = BadgeVariant.Outline)
                if (assignment.isStaffRow) {
                    StateBadge(assignment.status)
                } else if (assignment.isOverdue && submission?.isHandedIn != true) {
                    LabelBadge(stringResource(R.string.assignments_overdue), variant = BadgeVariant.Destructive)
                } else {
                    SubmissionBadge(submission?.status)
                }
            }
        }

        assignment.description?.let { TextSection(stringResource(R.string.assignments_description), it) }
        assignment.instructions?.let { TextSection(stringResource(R.string.assignments_instructions), it) }
        FilesSection(stringResource(R.string.assignments_attachments), assignment.attachments) { uriHandler.openUri(it) }

        if (!assignment.isStaffRow) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(stringResource(R.string.assignments_your_submission))
                if (submission == null || !submission.isHandedIn) {
                    Text(stringResource(R.string.assignments_not_submitted_yet), style = type.body, color = colors.mutedForeground)
                } else {
                    submission.submittedAt?.let {
                        Text(
                            stringResource(R.string.assignments_submitted_at, formatDateTime(it, zone, locale)),
                            style = type.caption,
                            color = colors.mutedForeground,
                        )
                    }
                    submission.content?.let { Text(it, style = type.body, color = colors.foreground) }
                    FilesSection(null, submission.attachments) { uriHandler.openUri(it) }
                    submission.score?.let { score ->
                        Text(
                            ltr(stringResource(R.string.assignments_score, formatPoints(score), formatPoints(assignment.totalPoints))),
                            style = type.bodyMedium,
                            color = colors.foreground,
                        )
                    }
                    submission.feedback?.let {
                        Text(stringResource(R.string.assignments_feedback), style = type.caption, color = colors.mutedForeground)
                        Text(it, style = type.body, color = colors.foreground)
                    }
                }
            }
            // Open until graded: the server takes a hand-in (late ones are marked late) and a
            // replacement, and refuses once the work is graded or returned.
            val closed = submission?.status == "GRADED" || submission?.status == "RETURNED" || assignment.status == "GRADED"
            if (!closed) {
                SubmitSection(
                    form = form,
                    resubmitting = submission?.isHandedIn == true,
                    isOverdue = assignment.isOverdue && submission?.isHandedIn != true,
                    onContent = onContent,
                    onFiles = onFiles,
                    onRemove = onRemove,
                    onSubmit = onSubmit,
                )
            }
        }
    }
}

@Composable
private fun TextSection(title: String, body: String) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(title)
        Text(body, style = HogwartsTheme.type.body, color = HogwartsTheme.colors.foreground)
    }
}

@Composable
private fun FilesSection(title: String?, files: List<Attachment>, onOpen: (String) -> Unit) {
    if (files.isEmpty()) return
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (title != null) SectionHeader(title)
        files.forEach { file ->
            ListRow(title = file.name, onClick = file.url?.let { url -> { onOpen(url) } })
        }
    }
}
