package dev.carlostorres.media.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import java.util.Locale

object PlayerFactory {

    @OptIn(UnstableApi::class)
    fun create(context: Context, codecSelector: FallbackMediaCodecSelector): ExoPlayer {
        val renderers = DefaultRenderersFactory(context)
            // Fall back to a software or lower-capability decoder instead of failing on
            // fragmented device fleets (common on cheaper Android TV boxes).
            .setEnableDecoderFallback(true)
            .setMediaCodecSelector(codecSelector)

        return ExoPlayer.Builder(context, renderers)
            // Pause on headphone unplug and handle audio focus for calls and other apps.
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setSeekBackIncrementMs(SEEK_INCREMENT_MS)
            .setSeekForwardIncrementMs(SEEK_INCREMENT_MS)
            .build()
            .apply {
                // Start in the user's language, and follow system caption settings
                // (Settings > Accessibility > Captions) for subtitles.
                trackSelectionParameters = trackSelectionParameters.buildUpon()
                    .setPreferredAudioLanguage(Locale.getDefault().language)
                    .setPreferredTextLanguageAndRoleFlagsToCaptioningManagerSettings()
                    .build()
            }
    }

    const val SEEK_INCREMENT_MS = 10_000L
}
