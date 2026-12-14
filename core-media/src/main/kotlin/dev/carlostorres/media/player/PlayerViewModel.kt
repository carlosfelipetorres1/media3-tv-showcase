package dev.carlostorres.media.player

import android.app.Application
import androidx.annotation.OptIn
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import dev.carlostorres.media.catalog.CatalogItem
import dev.carlostorres.media.tracks.TrackId
import dev.carlostorres.media.tracks.TrackKind
import dev.carlostorres.media.tracks.TracksMapper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * One player per screen, shared by the phone and TV apps. Owns the ExoPlayer and a
 * MediaSession (so TV remotes, headsets and Google Assistant can control playback),
 * and exposes everything the UI needs as a single [StateFlow].
 */
@OptIn(UnstableApi::class)
class PlayerViewModel @JvmOverloads constructor(
    application: Application,
    private val logger: PlaybackLogger = LogcatPlaybackLogger(),
) : AndroidViewModel(application) {

    private val codecSelector = FallbackMediaCodecSelector()

    val player: ExoPlayer = PlayerFactory.create(application, codecSelector).apply {
        addAnalyticsListener(StructuredAnalyticsListener(logger))
    }
    private val session: MediaSession = MediaSession.Builder(application, player).build()

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private var progressJob: Job? = null

    private val listener = object : Player.Listener {
        override fun onTracksChanged(tracks: Tracks) = publishTracks(tracks)

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startProgressUpdates() else progressJob?.cancel()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.update {
                it.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    durationMs = player.duration.coerceAtLeast(0),
                    isLive = player.isCurrentMediaItemLive,
                )
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            // Falling behind the live window is recoverable: jump to the live edge and carry on.
            if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                player.seekToDefaultPosition()
                player.prepare()
                return
            }
            // A decoder that breaks mid-stream: block it and resume on the next one.
            codecSelector.blockFailingDecoder(error)?.let { decoder ->
                logger.log("decoder_blocked", mapOf("decoder" to decoder, "position_ms" to player.currentPosition))
                player.prepare()
                return
            }
            _state.update { it.copy(error = error.toUiError()) }
        }
    }

    init {
        player.addListener(listener)
    }

    fun play(item: CatalogItem) {
        _state.value = PlayerUiState(item = item, isLive = item.isLive)
        codecSelector.reset()
        player.setMediaItem(item.toMediaItem())
        player.prepare()
        player.playWhenReady = true
    }

    fun stop() {
        player.stop()
        player.clearMediaItems()
        _state.value = PlayerUiState()
    }

    fun togglePlayPause() {
        if (player.isPlaying) player.pause() else player.play()
    }

    fun seekBy(deltaMs: Long) {
        if (!player.isCurrentMediaItemSeekable) return
        player.seekTo((player.currentPosition + deltaMs).coerceAtLeast(0))
        publishProgress()
    }

    fun retry() {
        _state.update { it.copy(error = null) }
        player.prepare()
        player.playWhenReady = true
    }

    fun selectTrack(id: TrackId) {
        player.trackSelectionParameters =
            TracksMapper.select(player.trackSelectionParameters, player.currentTracks, id)
    }

    fun disableSubtitles() {
        player.trackSelectionParameters = TracksMapper.disableText(player.trackSelectionParameters)
    }

    private fun publishTracks(tracks: Tracks) {
        _state.update {
            it.copy(
                audioTracks = TracksMapper.options(tracks, TrackKind.AUDIO),
                textTracks = TracksMapper.options(tracks, TrackKind.TEXT),
            )
        }
    }

    private fun startProgressUpdates() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (isActive) {
                publishProgress()
                delay(PROGRESS_INTERVAL_MS)
            }
        }
    }

    private fun publishProgress() {
        _state.update {
            it.copy(
                positionMs = player.currentPosition,
                durationMs = player.duration.takeIf { d -> d != C.TIME_UNSET } ?: 0,
            )
        }
    }

    override fun onCleared() {
        progressJob?.cancel()
        player.removeListener(listener)
        session.release()
        player.release()
    }

    private companion object {
        const val PROGRESS_INTERVAL_MS = 500L
    }
}

internal fun PlaybackException.toUiError(): PlaybackError {
    val message = when (errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
        -> "No connection. Check your network and try again."
        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
        -> "This programme is not available right now."
        PlaybackException.ERROR_CODE_DRM_LICENSE_ACQUISITION_FAILED,
        PlaybackException.ERROR_CODE_DRM_PROVISIONING_FAILED,
        PlaybackException.ERROR_CODE_DRM_SCHEME_UNSUPPORTED,
        PlaybackException.ERROR_CODE_DRM_DISALLOWED_OPERATION,
        PlaybackException.ERROR_CODE_DRM_SYSTEM_ERROR,
        PlaybackException.ERROR_CODE_DRM_DEVICE_REVOKED,
        -> "This device can't play protected content."
        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
        -> "This device can't play this format."
        else -> "Something went wrong during playback."
    }
    return PlaybackError(codeName = errorCodeName, message = message)
}
