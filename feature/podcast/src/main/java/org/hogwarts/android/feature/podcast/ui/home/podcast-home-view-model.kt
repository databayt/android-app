package org.hogwarts.android.feature.podcast.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.hogwarts.android.core.common.brand.BrandConfig
import org.hogwarts.android.feature.podcast.data.repository.PodcastRepository
import org.hogwarts.android.feature.podcast.domain.model.Episode
import org.hogwarts.android.feature.podcast.domain.model.PodcastHome
import org.hogwarts.android.feature.podcast.domain.model.PodcastResult
import org.hogwarts.android.feature.podcast.player.PodcastPlayerController
import org.hogwarts.android.feature.podcast.ui.PodcastFormat
import javax.inject.Inject

data class PodcastHomeUiState(
    val isLoading: Boolean = true,
    val home: PodcastHome? = null,
    val failed: Boolean = false,
)

@HiltViewModel
class PodcastHomeViewModel @Inject constructor(
    private val repository: PodcastRepository,
    private val player: PodcastPlayerController,
    private val brand: BrandConfig,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PodcastHomeUiState())
    val uiState: StateFlow<PodcastHomeUiState> = _uiState.asStateFlow()

    init {
        player.connect()
        load()
    }

    fun load() {
        _uiState.update { it.copy(isLoading = it.home == null, failed = false) }
        viewModelScope.launch {
            when (val result = repository.home()) {
                is PodcastResult.Ok -> _uiState.value = PodcastHomeUiState(isLoading = false, home = result.value)
                else -> _uiState.update { it.copy(isLoading = false, failed = it.home == null) }
            }
        }
    }

    fun play(episode: Episode) = player.load(episode, play = true)

    /** The web page of an episode: `https://<school>.balqalam.com/<lang>/podcast/episode/<id>`. */
    fun episodeUrl(lang: String, episodeId: String): String = PodcastFormat.webUrl(brand.school, lang, "episode/$episodeId")
}
