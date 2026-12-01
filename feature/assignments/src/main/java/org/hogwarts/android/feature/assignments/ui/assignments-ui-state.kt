package org.hogwarts.android.feature.assignments.ui

import org.hogwarts.android.feature.assignments.data.repository.PickedFile
import org.hogwarts.android.feature.assignments.data.repository.SubmitError
import org.hogwarts.android.feature.assignments.domain.model.Assignment

data class AssignmentsUiState(
    val items: List<Assignment> = emptyList(),
    /** First load with nothing to show yet: the skeleton. */
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    /** Nothing to show and the read failed: the retry state. */
    val failed: Boolean = false,
    /** The list on screen is the last saved one because the latest read failed. */
    val isStale: Boolean = false,
)

sealed interface AssignmentDetailState {
    data object Loading : AssignmentDetailState
    data class Ready(val assignment: Assignment) : AssignmentDetailState
    data object Failed : AssignmentDetailState
}

/** The hand-in form on the detail screen. */
data class SubmitFormState(
    val content: String = "",
    val files: List<PickedFile> = emptyList(),
    val phase: SubmitPhase = SubmitPhase.Idle,
    val error: SubmitError? = null,
    /** A file the picker returned but could not be read or was over the limits. */
    val rejectedFile: Boolean = false,
    /** The last hand-in succeeded in this visit. */
    val justSubmitted: Boolean = false,
) {
    val busy: Boolean get() = phase != SubmitPhase.Idle
    val canSubmit: Boolean get() = !busy && (content.isNotBlank() || files.isNotEmpty())
}

enum class SubmitPhase { Idle, Uploading, Sending }
