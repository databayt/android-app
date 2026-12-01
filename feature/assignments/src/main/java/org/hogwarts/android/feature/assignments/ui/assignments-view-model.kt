package org.hogwarts.android.feature.assignments.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.hogwarts.android.core.common.time.SchoolZone
import org.hogwarts.android.feature.assignments.data.repository.AssignmentsRepository
import org.hogwarts.android.feature.assignments.data.repository.MAX_ATTACHMENTS
import org.hogwarts.android.feature.assignments.data.repository.MAX_ATTACHMENT_BYTES
import org.hogwarts.android.feature.assignments.data.repository.MAX_CONTENT_CHARS
import org.hogwarts.android.feature.assignments.data.repository.PickedFile
import org.hogwarts.android.feature.assignments.data.repository.submitErrorFor
import timber.log.Timber
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class AssignmentsViewModel @Inject constructor(
    private val repository: AssignmentsRepository,
    private val schoolZone: SchoolZone,
) : ViewModel() {

    /** Due dates print on the school's clock, like the timetable. */
    val zone: ZoneId get() = schoolZone.id

    private val _uiState = MutableStateFlow(AssignmentsUiState())
    val uiState: StateFlow<AssignmentsUiState> = _uiState.asStateFlow()

    private var page = 1
    private var loadJob: Job? = null

    init {
        loadJob = viewModelScope.launch {
            // The last saved list shows at once; the read below replaces it.
            repository.cachedFirstPage()?.let { cached ->
                _uiState.update { it.copy(items = cached.items, hasMore = cached.hasMore, isLoading = false) }
            }
            load(refreshing = false)
        }
    }

    fun refresh() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch { load(refreshing = true) }
    }

    fun retry() {
        _uiState.update { it.copy(isLoading = true, failed = false) }
        loadJob?.cancel()
        loadJob = viewModelScope.launch { load(refreshing = false) }
    }

    fun loadMore() {
        val state = _uiState.value
        if (!state.hasMore || state.isLoadingMore || state.isRefreshing || state.isStale) return
        _uiState.update { it.copy(isLoadingMore = true) }
        viewModelScope.launch {
            try {
                val next = repository.list(page + 1)
                page = next.page
                _uiState.update { it.copy(items = it.items + next.items, hasMore = next.hasMore, isLoadingMore = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "Assignments next page failed")
                _uiState.update { it.copy(isLoadingMore = false, hasMore = false) }
            }
        }
    }

    private suspend fun load(refreshing: Boolean) {
        _uiState.update { it.copy(isRefreshing = refreshing) }
        try {
            val first = repository.list(1)
            page = 1
            _uiState.update {
                it.copy(
                    items = first.items, hasMore = first.hasMore, isLoading = false, isRefreshing = false,
                    failed = false, isStale = false,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "Assignments failed to load")
            _uiState.update {
                // With a saved list on screen the failure is a quiet note; with nothing, a retry.
                it.copy(
                    isLoading = false, isRefreshing = false,
                    failed = it.items.isEmpty(), isStale = it.items.isNotEmpty(),
                )
            }
        }
    }
}

@HiltViewModel
class AssignmentDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: AssignmentsRepository,
    private val schoolZone: SchoolZone,
) : ViewModel() {

    val zone: ZoneId get() = schoolZone.id

    private val id: String = checkNotNull(savedStateHandle["id"])
    private val _state = MutableStateFlow<AssignmentDetailState>(AssignmentDetailState.Loading)
    val state: StateFlow<AssignmentDetailState> = _state.asStateFlow()

    private val _form = MutableStateFlow(SubmitFormState())
    val form: StateFlow<SubmitFormState> = _form.asStateFlow()

    init { load() }

    fun retry() {
        _state.value = AssignmentDetailState.Loading
        load()
    }

    fun setContent(text: String) {
        if (text.length <= MAX_CONTENT_CHARS) _form.update { it.copy(content = text, error = null, justSubmitted = false) }
    }

    /** Files the pickers returned: read their name and size, refuse the unreadable, the huge, and the 11th. */
    fun addFiles(uris: List<String>) {
        viewModelScope.launch {
            var rejected = false
            for (uri in uris) {
                if (_form.value.files.size >= MAX_ATTACHMENTS) { rejected = true; break }
                val file = repository.describe(uri)
                if (file == null || file.size > MAX_ATTACHMENT_BYTES) { rejected = true; continue }
                _form.update { it.copy(files = it.files + file, error = null, justSubmitted = false) }
            }
            _form.update { it.copy(rejectedFile = rejected) }
        }
    }

    fun removeFile(file: PickedFile) {
        _form.update { it.copy(files = it.files - file, rejectedFile = false) }
    }

    /** Upload what is not uploaded yet (a retry skips the files already in storage), then hand in. */
    fun submit() {
        val form = _form.value
        if (!form.canSubmit) return
        viewModelScope.launch {
            _form.update { it.copy(phase = SubmitPhase.Uploading, error = null, rejectedFile = false, justSubmitted = false) }
            try {
                val uploaded = mutableListOf<PickedFile>()
                for (file in form.files) {
                    val url = repository.upload(file)
                    val done = file.copy(uploadedUrl = url)
                    uploaded += done
                    // Keep the progress: a failure later in the list must not re-upload this one.
                    _form.update { f -> f.copy(files = f.files.map { if (it.uri == file.uri) done else it }) }
                }
                _form.update { it.copy(phase = SubmitPhase.Sending) }
                val submission = repository.submit(id, form.content, uploaded.mapNotNull { it.uploadedUrl })
                (_state.value as? AssignmentDetailState.Ready)?.let {
                    _state.value = AssignmentDetailState.Ready(it.assignment.copy(submission = submission))
                }
                _form.value = SubmitFormState(justSubmitted = true)
                load(quiet = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "Hand-in failed")
                _form.update { it.copy(phase = SubmitPhase.Idle, error = submitErrorFor(e)) }
            }
        }
    }

    /** [quiet]: a re-read after a hand-in — a failure leaves the page as it is. */
    private fun load(quiet: Boolean = false) {
        viewModelScope.launch {
            try {
                _state.value = AssignmentDetailState.Ready(repository.get(id))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "Assignment failed to load")
                if (!quiet) _state.value = AssignmentDetailState.Failed
            }
        }
    }
}
