package org.hogwarts.android.feature.magazine.ui.reader

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.hogwarts.android.feature.magazine.data.repository.MagazineRepository
import org.hogwarts.android.feature.magazine.domain.model.IssueDetail
import org.hogwarts.android.feature.magazine.domain.model.MagazineResult
import org.hogwarts.android.feature.magazine.domain.pages.MagazinePages
import org.hogwarts.android.feature.magazine.domain.progress.ReadDebounce
import javax.inject.Inject

data class MagazineReaderUiState(
    val isLoading: Boolean = true,
    val detail: IssueDetail? = null,
    /** 0-based page the pager opens on; fixed once the issue loaded. */
    val startPage: Int = 0,
    val failed: Boolean = false,
)

@HiltViewModel
class MagazineReaderViewModel @Inject constructor(
    private val repository: MagazineRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val issueId: String = checkNotNull(savedStateHandle["issueId"])
    private val requestedPage: Int = savedStateHandle["page"] ?: MagazinePages.RESUME

    private val _uiState = MutableStateFlow(MagazineReaderUiState())
    val uiState: StateFlow<MagazineReaderUiState> = _uiState.asStateFlow()

    private val debounce = ReadDebounce()
    private var debounceJob: Job? = null
    private var refetched = false

    /** Outlives [viewModelScope], so the final position still lands when the screen is popped. */
    private val exitScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        load()
    }

    fun load() {
        _uiState.update { it.copy(isLoading = it.detail == null, failed = false) }
        viewModelScope.launch {
            when (val result = repository.issue(issueId)) {
                is MagazineResult.Ok -> {
                    val detail = result.value
                    val start = MagazinePages.startPage(requestedPage, detail.issue.lastPage, detail.pages.size)
                    _uiState.value = MagazineReaderUiState(isLoading = false, detail = detail, startPage = start)
                }
                else -> _uiState.update { it.copy(isLoading = false, failed = it.detail == null) }
            }
        }
    }

    /** The pager settled on [page] (0-based): send it once the reader stays ~1.5 s. */
    fun onPageSettled(page: Int) {
        debounce.onPageChanged(page, now())
        debounceJob?.cancel()
        debounceJob = viewModelScope.launch {
            delay(ReadDebounce.DEFAULT_DEBOUNCE_MS)
            debounce.due(now())?.let { send(it, viewModelScope) }
        }
    }

    /** Leaving the reader: whatever was not sent yet goes at once. Safe to call twice. */
    fun flush() {
        debounceJob?.cancel()
        debounce.flush()?.let { send(it, exitScope) }
    }

    /**
     * An image failed, most likely a 403 on an expired signed URL: fetch the issue once more for
     * fresh URLs and carry on from the same page (the pager state is untouched; only the pages change).
     */
    fun onImageError() {
        if (refetched) return
        refetched = true
        viewModelScope.launch {
            val result = repository.issue(issueId)
            if (result is MagazineResult.Ok) {
                _uiState.update { it.copy(detail = result.value) }
            }
        }
    }

    private fun send(page: Int, scope: CoroutineScope) {
        scope.launch {
            val result = repository.saveRead(issueId, page)
            if (result is MagazineResult.Failed) debounce.markFailed(page)
        }
    }

    private fun now(): Long = System.nanoTime() / 1_000_000

    override fun onCleared() {
        flush()
        super.onCleared()
    }
}
