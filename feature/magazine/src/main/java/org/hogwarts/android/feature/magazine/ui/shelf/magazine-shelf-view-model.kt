package org.hogwarts.android.feature.magazine.ui.shelf

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.hogwarts.android.feature.magazine.data.repository.MagazineRepository
import org.hogwarts.android.feature.magazine.domain.model.IssueSummary
import org.hogwarts.android.feature.magazine.domain.model.MagazineResult
import javax.inject.Inject

data class MagazineShelfUiState(
    val isLoading: Boolean = true,
    val issues: List<IssueSummary> = emptyList(),
    val failed: Boolean = false,
) {
    /** The first item is the latest issue; the rest is the archive. */
    val latest: IssueSummary? get() = issues.firstOrNull()
    val archive: List<IssueSummary> get() = issues.drop(1)
}

@HiltViewModel
class MagazineShelfViewModel @Inject constructor(
    private val repository: MagazineRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MagazineShelfUiState())
    val uiState: StateFlow<MagazineShelfUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.update { it.copy(isLoading = it.issues.isEmpty(), failed = false) }
        viewModelScope.launch {
            when (val result = repository.issues()) {
                is MagazineResult.Ok -> _uiState.value = MagazineShelfUiState(isLoading = false, issues = result.value)
                else -> _uiState.update { it.copy(isLoading = false, failed = it.issues.isEmpty()) }
            }
        }
    }
}
