package dev.carlostorres.media.catalog

import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes

/** What the stream exercises, shown as tags so it is clear why each sample is in the catalogue. */
enum class StreamFeature(val label: String) {
    HLS("HLS"),
    DASH("DASH"),
    MULTI_AUDIO("Multiple audio tracks"),
    SURROUND("5.1 audio"),
    SUBTITLES("Subtitles"),
    CLOSED_CAPTIONS("Closed captions"),
    WIDEVINE("Widevine DRM"),
    LIVE("Live"),
}

data class CatalogItem(
    val id: String,
    val title: String,
    val description: String,
    val uri: String,
    val mimeType: String,
    val features: List<StreamFeature>,
    val widevineLicenseUri: String? = null,
) {
    val isLive: Boolean get() = StreamFeature.LIVE in features

    fun toMediaItem(): MediaItem = MediaItem.Builder()
        .setMediaId(id)
        .setUri(uri)
        // Setting the MIME type lets Media3 pick the HLS/DASH source without sniffing the URL.
        .setMimeType(mimeType)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setDescription(description)
                .build(),
        )
        .apply {
            widevineLicenseUri?.let { license ->
                setDrmConfiguration(
                    MediaItem.DrmConfiguration.Builder(C.WIDEVINE_UUID)
                        .setLicenseUri(license)
                        .build(),
                )
            }
        }
        .build()
}

/**
 * Public test streams. They are third-party test assets, used here only to exercise
 * manifests, tracks, DRM and live playback.
 */
object SampleCatalog {

    val items: List<CatalogItem> = listOf(
        CatalogItem(
            id = "angel-one-hls",
            title = "Angel One (HLS)",
            description = "Six audio renditions in five languages, including 5.1, and four WebVTT subtitle tracks.",
            uri = "https://storage.googleapis.com/shaka-demo-assets/angel-one-hls/hls.m3u8",
            mimeType = MimeTypes.APPLICATION_M3U8,
            features = listOf(
                StreamFeature.HLS,
                StreamFeature.MULTI_AUDIO,
                StreamFeature.SURROUND,
                StreamFeature.SUBTITLES,
            ),
        ),
        CatalogItem(
            id = "angel-one-dash",
            title = "Angel One (DASH)",
            description = "The same content packaged as DASH, to compare manifest handling.",
            uri = "https://storage.googleapis.com/shaka-demo-assets/angel-one/dash.mpd",
            mimeType = MimeTypes.APPLICATION_MPD,
            features = listOf(StreamFeature.DASH, StreamFeature.MULTI_AUDIO, StreamFeature.SUBTITLES),
        ),
        CatalogItem(
            id = "bipbop-advanced",
            title = "BipBop advanced (HLS fMP4)",
            description = "Apple's reference stream with subtitles and CEA-608 closed captions.",
            uri = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8",
            mimeType = MimeTypes.APPLICATION_M3U8,
            features = listOf(StreamFeature.HLS, StreamFeature.SUBTITLES, StreamFeature.CLOSED_CAPTIONS),
        ),
        CatalogItem(
            id = "tears-widevine",
            title = "Tears of Steel (Widevine)",
            description = "CENC-encrypted DASH using Google's Widevine test licence server.",
            uri = "https://storage.googleapis.com/wvmedia/cenc/h264/tears/tears.mpd",
            mimeType = MimeTypes.APPLICATION_MPD,
            features = listOf(StreamFeature.DASH, StreamFeature.WIDEVINE),
            widevineLicenseUri = "https://proxy.uat.widevine.com/proxy?video_id=2015_tears&provider=widevine_test",
        ),
        CatalogItem(
            id = "dashif-live",
            title = "DASH-IF live simulator",
            description = "A dynamic MPD with a one-minute time-shift window, for live edge and behind-live-window handling.",
            uri = "https://livesim2.dashif.org/livesim2/testpic_2s/Manifest.mpd",
            mimeType = MimeTypes.APPLICATION_MPD,
            features = listOf(StreamFeature.DASH, StreamFeature.LIVE),
        ),
    )

    fun byId(id: String): CatalogItem? = items.firstOrNull { it.id == id }
}
