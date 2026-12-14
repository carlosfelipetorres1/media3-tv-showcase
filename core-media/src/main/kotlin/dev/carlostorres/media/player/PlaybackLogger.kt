package dev.carlostorres.media.player

import android.util.Log
import androidx.media3.common.Format
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.source.LoadEventInfo
import androidx.media3.exoplayer.source.MediaLoadData
import java.io.IOException

/**
 * Structured playback events. In production this would forward to Crashlytics/Sentry
 * breadcrumbs or an analytics pipeline; here it writes key=value lines to Logcat.
 */
fun interface PlaybackLogger {
    fun log(event: String, fields: Map<String, Any?>)
}

class LogcatPlaybackLogger(private val tag: String = "Playback") : PlaybackLogger {
    override fun log(event: String, fields: Map<String, Any?>) {
        val line = fields.entries.joinToString(" ") { (k, v) -> "$k=$v" }
        Log.i(tag, "event=$event $line")
    }
}

/** Turns the Media3 analytics callbacks we care about into structured events. */
@UnstableApi
class StructuredAnalyticsListener(private val logger: PlaybackLogger) : AnalyticsListener {

    override fun onPlayerError(eventTime: AnalyticsListener.EventTime, error: PlaybackException) {
        logger.log(
            "player_error",
            mapOf(
                "code" to error.errorCodeName,
                "position_ms" to eventTime.currentPlaybackPositionMs,
                "message" to error.message,
            ),
        )
    }

    override fun onVideoInputFormatChanged(
        eventTime: AnalyticsListener.EventTime,
        format: Format,
        decoderReuseEvaluation: androidx.media3.exoplayer.DecoderReuseEvaluation?,
    ) {
        logger.log(
            "video_format",
            mapOf("height" to format.height, "bitrate" to format.bitrate, "codecs" to format.codecs),
        )
    }

    override fun onAudioInputFormatChanged(
        eventTime: AnalyticsListener.EventTime,
        format: Format,
        decoderReuseEvaluation: androidx.media3.exoplayer.DecoderReuseEvaluation?,
    ) {
        logger.log(
            "audio_format",
            mapOf("language" to format.language, "channels" to format.channelCount, "codecs" to format.codecs),
        )
    }

    override fun onDroppedVideoFrames(eventTime: AnalyticsListener.EventTime, droppedFrames: Int, elapsedMs: Long) {
        logger.log("dropped_frames", mapOf("count" to droppedFrames, "elapsed_ms" to elapsedMs))
    }

    override fun onLoadError(
        eventTime: AnalyticsListener.EventTime,
        loadEventInfo: LoadEventInfo,
        mediaLoadData: MediaLoadData,
        error: IOException,
        wasCanceled: Boolean,
    ) {
        logger.log(
            "load_error",
            mapOf("uri" to loadEventInfo.uri, "data_type" to mediaLoadData.dataType, "error" to error.javaClass.simpleName),
        )
    }
}
