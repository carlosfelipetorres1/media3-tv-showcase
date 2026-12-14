package dev.carlostorres.media.player

import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.mediacodec.MediaCodecDecoderException
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import java.util.concurrent.ConcurrentHashMap

/**
 * Device fragmentation guard. Some decoders initialise fine and then fail mid-stream
 * (seen on budget TV boxes, and on the emulator's goldfish H.264 decoder).
 * Media3's built-in decoder fallback only covers initialisation, so when a decoder
 * fails while decoding we block it and let playback retry on the
 * next candidate, usually the software decoder. The block list is scoped to the
 * current media item.
 */
@UnstableApi
class FallbackMediaCodecSelector(
    private val delegate: MediaCodecSelector = MediaCodecSelector.DEFAULT,
) : MediaCodecSelector {

    private val blocked = ConcurrentHashMap.newKeySet<String>()

    override fun getDecoderInfos(
        mimeType: String,
        requiresSecureDecoder: Boolean,
        requiresTunnelingDecoder: Boolean,
    ): List<MediaCodecInfo> {
        val all = delegate.getDecoderInfos(mimeType, requiresSecureDecoder, requiresTunnelingDecoder)
        // Never filter down to nothing: a failing decoder is better than none at all.
        return all.filterNot { it.name in blocked }.ifEmpty { all }
    }

    /** Called per media item, so one stream's failure (for example DRM) doesn't narrow the next one. */
    fun reset() = blocked.clear()

    /**
     * Blocks the decoder that caused [error], if it was a decoder failure.
     * Returns the blocked decoder's name, or null if a retry would not help.
     */
    fun blockFailingDecoder(error: PlaybackException): String? {
        if (error.errorCode != PlaybackException.ERROR_CODE_DECODING_FAILED) return null
        val name = generateSequence<Throwable>(error) { it.cause }
            .filterIsInstance<MediaCodecDecoderException>()
            .firstNotNullOfOrNull { it.codecInfo?.name }
            ?: return null
        return name.takeIf { blocked.add(it) }
    }
}
