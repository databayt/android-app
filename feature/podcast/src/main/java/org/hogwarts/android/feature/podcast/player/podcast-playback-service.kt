package org.hogwarts.android.feature.podcast.player

import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.hogwarts.android.feature.podcast.R
import org.hogwarts.android.feature.podcast.data.repository.PodcastRepository
import org.hogwarts.android.feature.podcast.domain.model.PodcastResult
import org.hogwarts.android.feature.podcast.domain.progress.ProgressThrottle
import javax.inject.Inject

/**
 * Background playback for «الإذاعة»: ExoPlayer in a foreground `mediaPlayback` service, so audio
 * outlives the screen and the lock screen and shade carry the controls. The UI drives it through a
 * `MediaController` ([PodcastPlayerController]). Listening progress is saved from here — every 10 s
 * while playing, on a pause, and when the service stops — so it is saved even with the app closed.
 */
@androidx.annotation.OptIn(UnstableApi::class)
@AndroidEntryPoint
class PodcastPlaybackService : MediaSessionService() {

    @Inject lateinit var repository: PodcastRepository

    private var session: MediaSession? = null
    private lateinit var player: ExoPlayer
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val throttle = ProgressThrottle()
    private var tickJob: Job? = null
    private var refreshedFor: String? = null

    override fun onCreate() {
        super.onCreate()
        player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setSeekBackIncrementMs(SEEK_BACK_MS)
            .setSeekForwardIncrementMs(SEEK_FORWARD_MS)
            .build()
        player.addListener(PlayerEvents())
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .setChannelId(CHANNEL_ID)
                .setChannelName(R.string.podcast_channel_name)
                .build(),
        )
        session = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    /** Swiped away from recents: keep playing if it is playing, else stop. */
    override fun onTaskRemoved(rootIntent: android.content.Intent?) {
        if (!player.playWhenReady || player.mediaItemCount == 0) {
            saveProgress(force = true)
            stopSelf()
        }
    }

    override fun onDestroy() {
        tickJob?.cancel()
        saveProgress(force = true)
        session?.release()
        session = null
        player.release()
        scope.cancel()
        // The last save runs on its own scope; let it finish, then close the scope.
        ioScope.launch { delay(FINAL_SAVE_GRACE_MS) }.invokeOnCompletion { ioScope.cancel() }
        super.onDestroy()
    }

    private fun saveProgress(force: Boolean, ended: Boolean = false) {
        val id = player.currentMediaItem?.mediaId ?: return
        val now = System.currentTimeMillis()
        if (!throttle.shouldSend(id, now, force)) return
        val position = (player.currentPosition / 1000).toInt().coerceAtLeast(0)
        ioScope.launch { repository.saveProgress(id, position, completed = ended) }
    }

    private fun startTicking() {
        if (tickJob?.isActive == true) return
        tickJob = scope.launch {
            while (true) {
                delay(TICK_MS)
                saveProgress(force = false)
            }
        }
    }

    private fun stopTicking() {
        tickJob?.cancel()
        tickJob = null
    }

    /** A signed URL lasts 48 h; a 403 means it ran out. Re-fetch the episode once and resume. */
    private fun refreshExpiredUrl() {
        val item = player.currentMediaItem ?: return
        val id = item.mediaId
        if (refreshedFor == id) return
        refreshedFor = id
        val position = player.currentPosition
        scope.launch {
            val result = repository.episode(id)
            if (result is PodcastResult.Ok) {
                player.setMediaItem(result.value.toMediaItem(), position)
                player.prepare()
                player.play()
            }
        }
    }

    private inner class PlayerEvents : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                refreshedFor = null
                startTicking()
            } else {
                stopTicking()
                if (player.playbackState != Player.STATE_ENDED) saveProgress(force = true)
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) saveProgress(force = true, ended = true)
        }

        override fun onPlayerError(error: PlaybackException) {
            val cause = error.cause
            if (cause is HttpDataSource.InvalidResponseCodeException && cause.responseCode == 403) refreshExpiredUrl()
        }
    }

    companion object {
        const val CHANNEL_ID = "podcast_playback"
        const val SEEK_BACK_MS = 15_000L
        const val SEEK_FORWARD_MS = 30_000L
        private const val TICK_MS = 1_000L
        private const val FINAL_SAVE_GRACE_MS = 5_000L
    }
}
