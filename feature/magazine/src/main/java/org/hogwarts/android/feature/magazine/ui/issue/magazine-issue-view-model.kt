package org.hogwarts.android.feature.magazine.ui.issue

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.hogwarts.android.core.common.brand.BrandConfig
import org.hogwarts.android.feature.magazine.data.repository.MagazineRepository
import org.hogwarts.android.feature.magazine.domain.model.IssueDetail
import org.hogwarts.android.feature.magazine.domain.model.MagazineResult
import org.hogwarts.android.feature.magazine.ui.MagazineFormat
import javax.inject.Inject

data class MagazineIssueUiState(
    val isLoading: Boolean = true,
    val detail: IssueDetail? = null,
    val failed: Boolean = false,
)

@HiltViewModel
class MagazineIssueViewModel @Inject constructor(
    private val repository: MagazineRepository,
    private val brand: BrandConfig,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val issueId: String = checkNotNull(savedStateHandle["issueId"])

    private val _uiState = MutableStateFlow(MagazineIssueUiState())
    val uiState: StateFlow<MagazineIssueUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.update { it.copy(isLoading = it.detail == null, failed = false) }
        viewModelScope.launch {
            when (val result = repository.issue(issueId)) {
                is MagazineResult.Ok -> _uiState.value = MagazineIssueUiState(isLoading = false, detail = result.value)
                else -> _uiState.update { it.copy(isLoading = false, failed = it.detail == null) }
            }
        }
    }

    /** The web page of the issue: `https://<school>.balqalam.com/<lang>/magazine/<issueId>`. */
    fun shareUrl(lang: String): String = MagazineFormat.webUrl(brand.school, lang, issueId)
}
