package org.hogwarts.android.feature.assignments.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import org.hogwarts.android.feature.assignments.ui.AssignmentDetailScreen
import org.hogwarts.android.feature.assignments.ui.AssignmentsScreen

/** Web `/assignments`: the reader's assignments, read-only. */
@Serializable data object AssignmentsList

/** Web `/assignments/<id>`. */
@Serializable data class AssignmentDetail(val id: String)

/**
 * The list and its detail. Hand-in stays on the web for now: the detail screen is read-only, so
 * nothing here writes.
 */
fun NavGraphBuilder.assignmentsGraph(onOpenAssignment: (id: String) -> Unit) {
    composable<AssignmentsList> {
        AssignmentsScreen(onOpen = onOpenAssignment)
    }
    composable<AssignmentDetail> {
        AssignmentDetailScreen()
    }
}
