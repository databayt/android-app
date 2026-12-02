package org.hogwarts.android.feature.podcast.ui.player

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.hogwarts.android.feature.podcast.data.repository.PodcastRepository
import org.hogwarts.android.feature.podcast.domain.model.PodcastResult
import org.hogwarts.android.feature.podcast.player.PlayerState
import org.hogwarts.android.feature.podcast.player.PodcastPlayerController
import javax.inject.Inject

/** Drives the mini-player and the full player; both read the same session. */
@HiltViewModel
class PodcastPlayerViewModel @Inject constructor(
    private val controller: PodcastPlayerController,
    private val repository: PodcastRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val state: StateFlow<PlayerState> = controller.state

    init {
        controller.connect()
        // The full player route carries an episode id (a tap on a push, or on the mini-player).
        savedStateHandle.get<String>("episodeId")?.let { id ->
            val autoplay = savedStateHandle.get<Boolean>("autoplay") == true
            viewModelScope.launch {
                if (controller.state.value.episodeId != id) {
                    val result = repository.episode(id)
                    if (result is PodcastResult.Ok) controller.load(result.value, play = autoplay)
                }
            }
        }
    }

    fun player() = controller.player()
    fun togglePlay() = controller.togglePlay()
    fun back15() = controller.seekBy(-15_000)
    fun forward30() = controller.seekBy(30_000)
    fun seekTo(ms: Long) = controller.seekTo(ms)
    fun setSpeed(speed: Float) = controller.setSpeed(speed)
}
