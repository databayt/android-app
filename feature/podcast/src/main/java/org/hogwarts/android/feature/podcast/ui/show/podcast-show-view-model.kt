package org.hogwarts.android.feature.podcast.ui.show

import android.content.Context
import androidx.core.content.edit
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.hogwarts.android.core.common.brand.BrandConfig
import org.hogwarts.android.feature.podcast.data.repository.PodcastRepository
import org.hogwarts.android.feature.podcast.domain.model.Episode
import org.hogwarts.android.feature.podcast.domain.model.PodcastResult
import org.hogwarts.android.feature.podcast.domain.model.ShowDetail
import org.hogwarts.android.feature.podcast.player.PodcastPlayerController
import org.hogwarts.android.feature.podcast.ui.PodcastFormat
import javax.inject.Inject

data class PodcastShowUiState(
    val isLoading: Boolean = true,
    val detail: ShowDetail? = null,
    val failed: Boolean = false,
    /** The first follow asks about notifications once. */
    val showNotifySheet: Boolean = false,
)

@HiltViewModel
class PodcastShowViewModel @Inject constructor(
    private val repository: PodcastRepository,
    private val player: PodcastPlayerController,
    private val brand: BrandConfig,
    @ApplicationContext context: Context,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val showId: String = checkNotNull(savedStateHandle["showId"])
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(PodcastShowUiState())
    val uiState: StateFlow<PodcastShowUiState> = _uiState.asStateFlow()

    init {
        player.connect()
        load()
    }

    fun load() {
        viewModelScope.launch {
            when (val result = repository.show(showId)) {
                is PodcastResult.Ok -> _uiState.update { it.copy(isLoading = false, detail = result.value, failed = false) }
                else -> _uiState.update { it.copy(isLoading = false, failed = it.detail == null) }
            }
        }
    }

    /** Optimistic; rolled back when the server refuses. */
    fun toggleFollow() {
        val detail = _uiState.value.detail ?: return
        val target = !detail.isFollowing
        _uiState.update { it.copy(detail = detail.copy(isFollowing = target)) }
        viewModelScope.launch {
            when (val result = repository.follow(showId, target)) {
                is PodcastResult.Ok -> {
                    _uiState.update { s -> s.copy(detail = s.detail?.copy(isFollowing = result.value)) }
                    if (target && !prefs.getBoolean(KEY_NOTIFY_ASKED, false)) {
                        prefs.edit { putBoolean(KEY_NOTIFY_ASKED, true) }
                        _uiState.update { it.copy(showNotifySheet = true) }
                    }
                }
                else -> _uiState.update { s -> s.copy(detail = s.detail?.copy(isFollowing = !target)) }
            }
        }
    }

    fun dismissNotifySheet() = _uiState.update { it.copy(showNotifySheet = false) }

    fun play(episode: Episode) = player.load(episode, play = true)

    /** The web page of the show: `https://<school>.balqalam.com/<lang>/podcast/<id>`. */
    fun shareUrl(lang: String): String = PodcastFormat.webUrl(brand.school, lang, showId)

    /** The web page of an episode: `https://<school>.balqalam.com/<lang>/podcast/episode/<id>`. */
    fun episodeUrl(lang: String, episodeId: String): String = PodcastFormat.webUrl(brand.school, lang, "episode/$episodeId")

    fun playLatest() = _uiState.value.detail?.episodes?.firstOrNull()?.let(::play)

    private companion object {
        const val PREFS = "podcast"
        const val KEY_NOTIFY_ASKED = "notify_asked"
    }
}
