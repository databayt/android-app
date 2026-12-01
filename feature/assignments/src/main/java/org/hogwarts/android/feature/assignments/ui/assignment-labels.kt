package org.hogwarts.android.feature.assignments.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.hogwarts.android.core.designsystem.kit.BadgeVariant
import org.hogwarts.android.core.designsystem.kit.LabelBadge
import org.hogwarts.android.core.designsystem.theme.BrandColors
import org.hogwarts.android.feature.assignments.R
import org.hogwarts.android.feature.assignments.domain.model.Assignment

/** `AssessmentType` in words; an unknown value shows as the server sent it. */
@Composable
internal fun typeLabel(type: String): String = when (type) {
    "HOMEWORK" -> stringResource(R.string.assignments_type_homework)
    "QUIZ" -> stringResource(R.string.assignments_type_quiz)
    "TEST" -> stringResource(R.string.assignments_type_test)
    "MIDTERM" -> stringResource(R.string.assignments_type_midterm)
    "FINAL_EXAM" -> stringResource(R.string.assignments_type_final_exam)
    "PROJECT" -> stringResource(R.string.assignments_type_project)
    "LAB_REPORT" -> stringResource(R.string.assignments_type_lab_report)
    "ESSAY" -> stringResource(R.string.assignments_type_essay)
    "PRESENTATION" -> stringResource(R.string.assignments_type_presentation)
    else -> type
}

/** The student's own state, from their submission (no submission = not submitted). */
@Composable
internal fun SubmissionBadge(status: String?) {
    when (status) {
        "SUBMITTED" -> LabelBadge(stringResource(R.string.assignments_status_submitted), tint = BrandColors.Live)
        "LATE_SUBMITTED" -> LabelBadge(stringResource(R.string.assignments_status_late), tint = BrandColors.Upcoming)
        "GRADED" -> LabelBadge(stringResource(R.string.assignments_status_graded), tint = BrandColors.Live)
        "RETURNED" -> LabelBadge(stringResource(R.string.assignments_status_returned), variant = BadgeVariant.Secondary)
        "DRAFT" -> LabelBadge(stringResource(R.string.assignments_status_draft), variant = BadgeVariant.Secondary)
        else -> LabelBadge(stringResource(R.string.assignments_status_not_submitted), variant = BadgeVariant.Outline)
    }
}

/** A staff row's own state: the assignment's publication status. */
@Composable
internal fun StateBadge(status: String) {
    when (status) {
        "DRAFT" -> LabelBadge(stringResource(R.string.assignments_status_draft), variant = BadgeVariant.Secondary)
        "PUBLISHED" -> LabelBadge(stringResource(R.string.assignments_state_published), tint = BrandColors.Live)
        "IN_PROGRESS" -> LabelBadge(stringResource(R.string.assignments_state_in_progress), tint = BrandColors.Upcoming)
        "COMPLETED" -> LabelBadge(stringResource(R.string.assignments_state_completed), variant = BadgeVariant.Secondary)
        "GRADED" -> LabelBadge(stringResource(R.string.assignments_status_graded), tint = BrandColors.Live)
        else -> LabelBadge(status, variant = BadgeVariant.Outline)
    }
}

/** A student row carries `submission`'s state; a staff row has `submissionsCount` and no own submission. */
internal val Assignment.isStaffRow: Boolean get() = submissionsCount != null
