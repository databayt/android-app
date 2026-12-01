package org.hogwarts.android.feature.live.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.hogwarts.android.core.designsystem.component.SkeletonScreen
import org.hogwarts.android.core.designsystem.kit.PillButton
import org.hogwarts.android.core.designsystem.kit.PillVariant
import org.hogwarts.android.core.designsystem.theme.HogwartsTheme
import org.hogwarts.android.feature.live.R

/** The live screens' first load: the shimmer skeleton, not a spinner. */
@Composable
internal fun LiveSkeleton(modifier: Modifier = Modifier) {
    SkeletonScreen(modifier = modifier, itemCount = 5, showHeader = true, showAvatars = false)
}

/** The live screens' failure: one honest line and a retry, like the notifications screen. */
@Composable
internal fun LiveLoadFailed(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            stringResource(R.string.live_load_failed),
            style = HogwartsTheme.type.body,
            color = HogwartsTheme.colors.mutedForeground,
            textAlign = TextAlign.Center,
        )
        PillButton(label = stringResource(R.string.live_retry), onClick = onRetry, variant = PillVariant.Outline)
    }
}
