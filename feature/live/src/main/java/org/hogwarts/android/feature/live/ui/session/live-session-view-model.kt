package org.hogwarts.android.feature.live.ui.session

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.hogwarts.android.feature.live.data.remote.dto.SessionPageDto
import org.hogwarts.android.feature.live.data.repository.LiveRepository
import org.hogwarts.android.feature.live.domain.model.LiveRecording
import javax.inject.Inject

sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Ready<T>(val value: T) : LoadState<T>
    data class Failed(val message: String?) : LoadState<Nothing>
}

/** `/live/[id]`, from the page's own loader. */
@HiltViewModel
class LiveSessionViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: LiveRepository,
    // Defaulted so a test (or a preview) can build the view-model with two arguments; Hilt passes the app's.
    private val schoolZone: org.hogwarts.android.core.common.time.SchoolZone =
        org.hogwarts.android.core.common.time.SchoolZone(""),
) : ViewModel() {
    /** The school's zone: the page prints its times on the school's clock, like the timetable. */
    val zone: java.time.ZoneId get() = schoolZone.id

    private val id: String = checkNotNull(savedStateHandle["id"])
    private val _state = MutableStateFlow<LoadState<SessionPageDto>>(LoadState.Loading)
    val state: StateFlow<LoadState<SessionPageDto>> = _state.asStateFlow()

    private var loadJob: Job? = null

    init { load() }

    /**
     * Read the page again (screen resumed, every 30 s). Only the first read shows the loader: a later
     * read keeps the page on screen, and a failed one leaves what is already there.
     */
    fun refreshQuietly() {
        if (loadJob?.isActive == true) return
        load()
    }

    /** The error state's button: back to the skeleton, read again. */
    fun retry() {
        _state.value = LoadState.Loading
        loadJob?.cancel()
        load()
    }

    private fun load() {
        loadJob = viewModelScope.launch {
            runCatching { repository.getSession(id) }
                .onSuccess { _state.value = LoadState.Ready(it) }
                .onFailure { error ->
                    if (error is kotlinx.coroutines.CancellationException) throw error
                    if (_state.value !is LoadState.Ready) _state.value = LoadState.Failed(error.message)
                }
        }
    }
}

/** `/live/[id]/recordings`: the list, and a signed URL minted per Play. */
@HiltViewModel
class LiveRecordingsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: LiveRepository,
) : ViewModel() {
    private val id: String = checkNotNull(savedStateHandle["id"])
    private val _state = MutableStateFlow<LoadState<List<LiveRecording>>>(LoadState.Loading)
    val state: StateFlow<LoadState<List<LiveRecording>>> = _state.asStateFlow()

    /** recording id → signed URL, or null while it loads; a failure clears it. */
    private val _urls = MutableStateFlow<Map<String, String?>>(emptyMap())
    val urls: StateFlow<Map<String, String?>> = _urls.asStateFlow()
    private val _failed = MutableStateFlow<Set<String>>(emptySet())
    val failed: StateFlow<Set<String>> = _failed.asStateFlow()

    init { load() }

    /** The error state's button: back to the skeleton, read again. */
    fun retry() {
        _state.value = LoadState.Loading
        load()
    }

    private fun load() {
        viewModelScope.launch {
            _state.value = runCatching { repository.getRecordings(id) }
                .fold({ LoadState.Ready(it) }, { error ->
                    if (error is kotlinx.coroutines.CancellationException) throw error
                    LoadState.Failed(error.message)
                })
        }
    }

    fun play(recordingId: String) {
        _failed.value = _failed.value - recordingId
        _urls.value = _urls.value + (recordingId to null)
        viewModelScope.launch {
            runCatching { repository.getRecordingUrl(recordingId) }
                .onSuccess { url -> _urls.value = _urls.value + (recordingId to url) }
                .onFailure { playbackFailed(recordingId) }
        }
    }

    /** The signature expired or the file would not load: back to the Play button, with the error. */
    fun playbackFailed(recordingId: String) {
        _urls.value = _urls.value - recordingId
        _failed.value = _failed.value + recordingId
    }
}
