package org.hogwarts.android.feature.podcast.player

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import dagger.hilt.android.qualifiers.ApplicationContext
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
import org.hogwarts.android.feature.podcast.domain.model.Episode
import javax.inject.Inject
import javax.inject.Singleton

/** What the mini-player and the full player draw. Read from the session, so it survives a recreated UI. */
data class PlayerState(
    val episodeId: String? = null,
    val title: String = "",
    val showTitle: String = "",
    val artworkUrl: String? = null,
    val accentColor: String = "",
    val isVideo: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val hasError: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val speed: Float = 1f,
)

/** The UI's handle on [PodcastPlaybackService], through a `MediaController`. */
@Singleton
class PodcastPlayerController @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private var connecting = false
    private var pending: (MediaController) -> Unit = {}
    private var tick: Job? = null

    /** Binds to the session (starting the service if needed). Safe to call again. */
    fun connect() {
        if (controller != null || connecting) return
        connecting = true
        val token = SessionToken(context, ComponentName(context, PodcastPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            connecting = false
            val connected = runCatching { future.get() }.getOrNull() ?: return@addListener
            controller = connected
            connected.addListener(Events())
            publish(connected)
            startTick()
            pending(connected)
            pending = {}
        }, ContextCompat.getMainExecutor(context))
    }

    /** The surface a video episode draws into: set it as `PlayerView.player`. */
    fun player(): Player? = controller

    /** Sets [episode] as the current item, once per episode id, and optionally starts it. */
    fun load(episode: Episode, play: Boolean) {
        withController { c ->
            if (c.currentMediaItem?.mediaId != episode.id) {
                c.setMediaItem(episode.toMediaItem(), episode.resumeSec * 1000L)
                c.prepare()
            }
            if (play) c.play()
            publish(c)
        }
    }

    fun togglePlay() = withController { if (it.isPlaying) it.pause() else it.play() }

    fun seekBy(deltaMs: Long) = withController { c ->
        val target = (c.currentPosition + deltaMs).coerceAtLeast(0)
        c.seekTo(if (c.duration > 0) target.coerceAtMost(c.duration) else target)
        publish(c)
    }

    fun seekTo(positionMs: Long) = withController { it.seekTo(positionMs.coerceAtLeast(0)); publish(it) }

    fun setSpeed(speed: Float) = withController { it.setPlaybackSpeed(speed); publish(it) }

    private fun withController(block: (MediaController) -> Unit) {
        val c = controller
        if (c != null) block(c) else {
            val previous = pending
            pending = { previous(it); block(it) }
            connect()
        }
    }

    private fun publish(c: MediaController) {
        val item = c.currentMediaItem
        val meta = item?.mediaMetadata
        val extras = meta?.extras
        _state.value = PlayerState(
            episodeId = item?.mediaId?.takeIf { it.isNotEmpty() },
            title = meta?.title?.toString().orEmpty(),
            showTitle = meta?.artist?.toString().orEmpty(),
            artworkUrl = meta?.artworkUri?.toString(),
            accentColor = extras?.getString(EXTRA_ACCENT).orEmpty(),
            isVideo = extras?.getBoolean(EXTRA_VIDEO) == true,
            isPlaying = c.isPlaying,
            isBuffering = c.playbackState == Player.STATE_BUFFERING,
            hasError = c.playerError != null,
            positionMs = c.currentPosition.coerceAtLeast(0),
            durationMs = c.duration.takeIf { it > 0 } ?: 0,
            speed = c.playbackParameters.speed,
        )
    }

    private fun startTick() {
        tick?.cancel()
        tick = scope.launch {
            while (true) {
                val c = controller
                if (c != null && (c.isPlaying || _state.value.isBuffering)) publish(c)
                delay(if (c?.isPlaying == true) 500 else 1000)
            }
        }
    }

    private inner class Events : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            controller?.let(::publish)
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update { it.copy(hasError = true) }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            controller?.let(::publish)
        }
    }
}
