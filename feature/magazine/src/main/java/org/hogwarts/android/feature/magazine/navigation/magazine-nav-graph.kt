package org.hogwarts.android.feature.magazine.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import org.hogwarts.android.feature.magazine.domain.pages.MagazinePages
import org.hogwarts.android.feature.magazine.ui.issue.MagazineIssueScreen
import org.hogwarts.android.feature.magazine.ui.reader.MagazineReaderScreen
import org.hogwarts.android.feature.magazine.ui.shelf.MagazineShelfScreen

/** Web `/magazine`. */
@Serializable data object MagazineShelf

/** Web `/magazine/<issueId>` (and the push `magazine_issue`). */
@Serializable data class MagazineIssue(val issueId: String)

/**
 * Web `/magazine/<issueId>/<n>`. [page] is a **0-based** index; [MagazinePages.RESUME] opens at the
 * saved `lastPage`. Convert a web `<n>` with [MagazinePages.fromWebPage].
 */
@Serializable data class MagazineReader(val issueId: String, val page: Int = MagazinePages.RESUME)

/** «المجلة»: the shelf, an issue's home and the full-screen reader. */
fun NavGraphBuilder.magazineGraph(
    onOpenIssue: (issueId: String) -> Unit,
    onOpenReader: (issueId: String, page: Int) -> Unit,
    onBack: () -> Unit,
) {
    composable<MagazineShelf> {
        MagazineShelfScreen(onBack = onBack, onOpenIssue = onOpenIssue)
    }
    composable<MagazineIssue> {
        MagazineIssueScreen(onBack = onBack, onOpenReader = onOpenReader)
    }
    composable<MagazineReader> {
        MagazineReaderScreen(onClose = onBack)
    }
}
