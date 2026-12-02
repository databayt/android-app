package org.hogwarts.android.feature.podcast.player

import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import org.hogwarts.android.feature.podcast.domain.model.Episode
import org.hogwarts.android.feature.podcast.domain.model.MediaKind

internal const val EXTRA_ACCENT = "podcast.accent"
internal const val EXTRA_VIDEO = "podcast.video"
internal const val EXTRA_SHOW_ID = "podcast.showId"

/** The player is keyed by `episode.id` (the media id); the signed URL is only the current source. */
fun Episode.toMediaItem(): MediaItem {
    val extras = Bundle().apply {
        putString(EXTRA_ACCENT, showAccentColor)
        putBoolean(EXTRA_VIDEO, mediaKind == MediaKind.VIDEO)
        putString(EXTRA_SHOW_ID, showId)
    }
    return MediaItem.Builder()
        .setMediaId(id)
        .setUri(mediaUrl)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(showTitle)
                .setArtworkUri(coverUrl?.let(Uri::parse))
                .setExtras(extras)
                .build(),
        )
        .build()
}
