package org.hogwarts.android.feature.assignments.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import org.hogwarts.android.core.designsystem.kit.ListRow
import org.hogwarts.android.core.designsystem.kit.PillButton
import org.hogwarts.android.core.designsystem.kit.PillVariant
import org.hogwarts.android.core.designsystem.kit.SectionHeader
import org.hogwarts.android.core.designsystem.theme.HogwartsTheme
import org.hogwarts.android.feature.assignments.R
import org.hogwarts.android.feature.assignments.data.repository.MAX_ATTACHMENTS
import org.hogwarts.android.feature.assignments.data.repository.PickedFile
import org.hogwarts.android.feature.assignments.data.repository.SubmitError
import java.io.File

/**
 * «تسليم الواجب»: a text answer and up to ten photos or files, handed in together. The files go to
 * the school's storage first (one at a time, kept on a retry), then the answer is sent.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SubmitSection(
    form: SubmitFormState,
    resubmitting: Boolean,
    isOverdue: Boolean,
    onContent: (String) -> Unit,
    onFiles: (List<String>) -> Unit,
    onRemove: (PickedFile) -> Unit,
    onSubmit: () -> Unit,
) {
    val colors = HogwartsTheme.colors
    val type = HogwartsTheme.type
    val context = LocalContext.current

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(MAX_ATTACHMENTS)) { uris ->
        onFiles(uris.map(Uri::toString))
    }
    val documents = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        onFiles(uris.map(Uri::toString))
    }
    var pendingPhoto by remember { mutableStateOf<Uri?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        pendingPhoto?.let { if (taken) onFiles(listOf(it.toString())) }
        pendingPhoto = null
    }
    fun launchCamera() {
        val dir = File(context.cacheDir, "assignments").apply { mkdirs() }
        val uri = FileProvider.getUriForFile(
            context, "${context.packageName}.assignments", File.createTempFile("photo-", ".jpg", dir),
        )
        pendingPhoto = uri
        camera.launch(uri)
    }
    // The app declares CAMERA, so the camera app only opens for us once it is granted.
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCamera()
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(stringResource(if (resubmitting) R.string.assignments_resubmit_title else R.string.assignments_submit_title))
        if (form.justSubmitted) {
            Text(stringResource(R.string.assignments_submit_success), style = type.bodyMedium, color = colors.foreground)
        }
        if (isOverdue) {
            Text(stringResource(R.string.assignments_submit_late_note), style = type.caption, color = colors.mutedForeground)
        }
        OutlinedTextField(
            value = form.content,
            onValueChange = onContent,
            enabled = !form.busy,
            minLines = 4,
            label = { Text(stringResource(R.string.assignments_answer_label)) },
            modifier = Modifier.fillMaxWidth(),
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val canAdd = !form.busy && form.files.size < MAX_ATTACHMENTS
            PillButton(
                stringResource(R.string.assignments_add_photo),
                onClick = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                        launchCamera()
                    } else {
                        cameraPermission.launch(Manifest.permission.CAMERA)
                    }
                },
                variant = PillVariant.Outline,
                enabled = canAdd,
            )
            PillButton(
                stringResource(R.string.assignments_add_gallery),
                onClick = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                variant = PillVariant.Outline,
                enabled = canAdd,
            )
            PillButton(
                stringResource(R.string.assignments_add_file),
                onClick = { documents.launch(arrayOf("*/*")) },
                variant = PillVariant.Outline,
                enabled = canAdd,
            )
        }

        form.files.forEach { file ->
            ListRow(
                title = file.name,
                meta = formatSize(file.size),
                trailing = {
                    TextButton(onClick = { onRemove(file) }, enabled = !form.busy) {
                        Text(stringResource(R.string.assignments_remove), color = colors.destructive)
                    }
                },
            )
        }
        if (form.rejectedFile) {
            Text(stringResource(R.string.assignments_file_rejected), style = type.caption, color = colors.destructive)
        }

        form.error?.let { Text(stringResource(errorText(it)), style = type.body, color = colors.destructive) }

        if (form.busy) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator()
                Text(
                    stringResource(if (form.phase == SubmitPhase.Uploading) R.string.assignments_uploading else R.string.assignments_sending),
                    style = type.caption,
                    color = colors.mutedForeground,
                )
            }
        } else {
            PillButton(
                stringResource(
                    when {
                        form.error != null -> R.string.assignments_submit_retry
                        resubmitting -> R.string.assignments_resubmit_action
                        else -> R.string.assignments_submit_action
                    },
                ),
                onClick = onSubmit,
                enabled = form.canSubmit,
            )
        }
    }
}

private fun errorText(error: SubmitError): Int = when (error) {
    SubmitError.Offline -> R.string.assignments_err_offline
    SubmitError.NotOpen -> R.string.assignments_err_not_open
    SubmitError.AlreadyGraded -> R.string.assignments_err_graded
    SubmitError.Stale -> R.string.assignments_err_stale
    SubmitError.NotInClass -> R.string.assignments_err_not_in_class
    SubmitError.TooLarge -> R.string.assignments_err_too_large
    SubmitError.Unsupported -> R.string.assignments_err_unsupported
    SubmitError.Invalid, SubmitError.Server -> R.string.assignments_err_server
}

/** "1.4 MB" / "320 KB", with Latin digits (it is a file size). */
internal fun formatSize(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> String.format(java.util.Locale.US, "%.1f MB", bytes / 1048576.0)
    else -> String.format(java.util.Locale.US, "%d KB", maxOf(1L, bytes / 1024))
}
