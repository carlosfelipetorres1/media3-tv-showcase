package dev.carlostorres.media.player

import dev.carlostorres.media.catalog.CatalogItem
import dev.carlostorres.media.tracks.TrackOption

data class PlayerUiState(
    val item: CatalogItem? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val isLive: Boolean = false,
    val audioTracks: List<TrackOption> = emptyList(),
    val textTracks: List<TrackOption> = emptyList(),
    val error: PlaybackError? = null,
) {
    val subtitlesOff: Boolean get() = textTracks.none { it.isSelected }
}

/** A user-facing error: the Media3 code name is kept for logs and support, the message is for people. */
data class PlaybackError(val codeName: String, val message: String)
